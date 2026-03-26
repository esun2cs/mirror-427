package edu.uiuc.cs427app;

import android.accounts.Account;
import android.accounts.AccountManager;
import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.util.Log;
import android.widget.Button;
import android.widget.EditText;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import org.json.JSONObject;
import java.io.OutputStream;
import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;


//activity for user login and signup with llm driven ui theme generation

public class LogInAuthActivity extends AppCompatActivity {

    private static final String TAG = "LogInAuthActivity";
    private static final String ACCOUNT_TYPE = "edu.uiuc.cs427app";
    private static final String PREFS_NAME = "user_themes";

    private EditText usernameInput, passwordInput, themeInput;
    private AccountManager accountManager;


    //initializes activity and sets up ui components and click listeners
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_log_in_authentication);

        usernameInput = findViewById(R.id.editUsername);
        passwordInput = findViewById(R.id.editPassword);
        themeInput = findViewById(R.id.editThemeDescription);

        accountManager = AccountManager.get(this);

        Button loginBtn = findViewById(R.id.buttonLogin);
        Button signupBtn = findViewById(R.id.buttonSignup);

        loginBtn.setOnClickListener(v -> login());
        signupBtn.setOnClickListener(v -> signup());
    }

    // Existing user login
    private void login() {
        String username = usernameInput.getText().toString().trim();
        String password = passwordInput.getText().toString().trim();

        if (username.isEmpty() || password.isEmpty()) {
            Toast.makeText(this, "Enter username and password", Toast.LENGTH_SHORT).show();
            return;
        }

        Account[] accounts = accountManager.getAccountsByType(ACCOUNT_TYPE);
        for (Account acc : accounts) {
            if (acc.name.equals(username)) {
                String storedPassword = accountManager.getPassword(acc);
                if (storedPassword != null && storedPassword.equals(password)) {
                    // Try cached colors first to avoid redundant API calls
                    ThemeHelper.Theme cached = loadThemeColorsForUser(username);
                    if (cached != null) {
                        goToMain(username, cached);
                    } else {
                        String savedTheme = loadThemeDescriptionForUser(username);
                        generateAndApplyTheme(savedTheme, username);
                    }
                    return;
                }
            }
        }
        Toast.makeText(this, "Invalid credentials", Toast.LENGTH_SHORT).show();
    }

    // New user registration
    private void signup() {
        String username = usernameInput.getText().toString().trim();
        String password = passwordInput.getText().toString().trim();
        String themeDescription = themeInput.getText().toString().trim();

        if (username.isEmpty() || password.isEmpty()) {
            Toast.makeText(this, "Username and password cannot be empty", Toast.LENGTH_SHORT).show();
            return;
        }

        if (themeDescription.isEmpty()) {
            themeDescription = "clean and minimal";
        }

        Account account = new Account(username, ACCOUNT_TYPE);
        boolean success = accountManager.addAccountExplicitly(account, password, null);

        if (success) {
            Toast.makeText(this, "Account created!", Toast.LENGTH_SHORT).show();
            saveThemeDescriptionForUser(username, themeDescription);
            generateAndApplyTheme(themeDescription, username);
        } else {
            Toast.makeText(this, "User already exists", Toast.LENGTH_SHORT).show();
        }
    }


    //calls gemini api directly using HttpURLConnection
    //runs on a background thread to avoid blocking the UI
    //falls ack to default theme if api call fails
    private void generateAndApplyTheme(String themeDescription, String username) {
        String apiKey = BuildConfig.GEMINI_API_KEY;
        String prompt = ThemeHelper.buildPrompt(themeDescription);

        Toast.makeText(this, "Generating your theme...", Toast.LENGTH_SHORT).show();

        new Thread(() -> {
            try {
                // Build the REST API URL
                String urlStr = "https://generativelanguage.googleapis.com/v1beta/models/gemini-2.5-flash:generateContent?key=" + apiKey;
                URL url = new URL(urlStr);
                HttpURLConnection conn = (HttpURLConnection) url.openConnection();
                conn.setConnectTimeout(15000);
                conn.setReadTimeout(15000);
                conn.setRequestMethod("POST");
                conn.setRequestProperty("Content-Type", "application/json");
                conn.setDoOutput(true);

                // Build the JSON request body
                String requestBody = "{\"contents\":[{\"parts\":[{\"text\":\""
                        + prompt.replace("\"", "\\\"").replace("\n", "\\n")
                        + "\"}]}]}";

                // Send the request
                OutputStream os = conn.getOutputStream();
                os.write(requestBody.getBytes("UTF-8"));
                os.close();

                // Read the response (or error stream on failure)
                int responseCode = conn.getResponseCode();
                BufferedReader br = new BufferedReader(
                        new InputStreamReader(
                                responseCode >= 400 ? conn.getErrorStream() : conn.getInputStream(),
                                "UTF-8"));
                StringBuilder response = new StringBuilder();
                String line;
                while ((line = br.readLine()) != null) {
                    response.append(line);
                }
                br.close();

                if (responseCode >= 400) {
                    throw new RuntimeException("API returned HTTP " + responseCode + ": " + response);
                }

                // Parse the response JSON to get the text
                JSONObject json = new JSONObject(response.toString());
                String resultText = json
                        .getJSONArray("candidates")
                        .getJSONObject(0)
                        .getJSONObject("content")
                        .getJSONArray("parts")
                        .getJSONObject(0)
                        .getString("text");

                Log.d(TAG, "Gemini response: " + resultText);

                ThemeHelper.Theme theme = ThemeHelper.parseTheme(resultText);
                saveThemeColorsForUser(username, theme);
                runOnUiThread(() -> goToMain(username, theme));

            } catch (Exception e) {
                Log.e(TAG, "Gemini API call failed: " + e.getMessage(), e);
                ThemeHelper.Theme defaultTheme = ThemeHelper.getDefaultTheme();
                runOnUiThread(() -> goToMain(username, defaultTheme));
            }
        }).start();
    }


    //saves user's theme description to SharedPreferences
    private void saveThemeDescriptionForUser(String username, String description) {
        SharedPreferences prefs = getSharedPreferences(PREFS_NAME, MODE_PRIVATE);
        prefs.edit().putString(username.toLowerCase() + "_description", description).apply();
    }


    //loads saved theme description for a given user
    private String loadThemeDescriptionForUser(String username) {
        SharedPreferences prefs = getSharedPreferences(PREFS_NAME, MODE_PRIVATE);
        return prefs.getString(username.toLowerCase() + "_description", "clean and minimal");
    }


    //saves the generated theme colors for a user to SharedPreferences
    private void saveThemeColorsForUser(String username, ThemeHelper.Theme theme) {
        SharedPreferences prefs = getSharedPreferences(PREFS_NAME, MODE_PRIVATE);
        prefs.edit()
                .putInt(username.toLowerCase() + "_bg", theme.backgroundColor)
                .putInt(username.toLowerCase() + "_text", theme.textColor)
                .putInt(username.toLowerCase() + "_accent", theme.accentColor)
                .putBoolean(username.toLowerCase() + "_cached", true)
                .apply();
    }

    //loads cached theme colors for a user, returns null if not cached
    private ThemeHelper.Theme loadThemeColorsForUser(String username) {
        SharedPreferences prefs = getSharedPreferences(PREFS_NAME, MODE_PRIVATE);
        if (!prefs.getBoolean(username.toLowerCase() + "_cached", false)) {
            return null;
        }
        int bg = prefs.getInt(username.toLowerCase() + "_bg", 0xFFFFFFFF);
        int text = prefs.getInt(username.toLowerCase() + "_text", 0xFF000000);
        int accent = prefs.getInt(username.toLowerCase() + "_accent", 0xFF6200EE);
        return new ThemeHelper.Theme(bg, text, accent);
    }


    //navigates to MainActivity with username and theme colors
    private void goToMain(String username, ThemeHelper.Theme theme) {
        Intent intent = new Intent(this, MainActivity.class);
        intent.putExtra("username", username);
        intent.putExtra("bgColor", theme.backgroundColor);
        intent.putExtra("textColor", theme.textColor);
        intent.putExtra("accentColor", theme.accentColor);
        startActivity(intent);
        finish();
    }
}