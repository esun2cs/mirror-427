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

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;

/**
 * Authentication screen that handles user sign-in and sign-up with
 * LLM-driven UI theme generation. This is the launcher activity — the
 * first screen users see when opening the app. It uses the Android
 * {@link AccountManager} to store and verify user credentials, and calls
 * the Gemini API to generate a personalized color theme from a natural
 * language description provided by the user.
 */
public class LogInAuthActivity extends AppCompatActivity {

    /** Log tag for debug and error messages. */
    private static final String TAG = "LogInAuthActivity";

    /** Account type identifier registered with the Android AccountManager. */
    private static final String ACCOUNT_TYPE = "edu.uiuc.cs427app";

    /** SharedPreferences file name for storing per-user theme data. */
    private static final String PREFS_NAME = "user_themes";

    /** Input field for the username. */
    private EditText usernameInput;

    /** Input field for the password. */
    private EditText passwordInput;

    /** Input field for the natural language theme description. */
    private EditText themeInput;

    /** System AccountManager used to store and verify user accounts. */
    private AccountManager accountManager;

    /**
     * Initializes the login screen. Wires up the username, password,
     * and theme description input fields, and sets click listeners on
     * the login and signup buttons.
     *
     * @param savedInstanceState the saved instance state bundle, or null
     */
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

    /**
     * Authenticates an existing user. Retrieves all accounts of this app's
     * type from the {@link AccountManager}, checks if the entered username
     * and password match a stored account, and navigates to
     * {@link MainActivity} on success. Shows a toast on failure.
     */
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

    /**
     * Registers a new user. Creates an {@link Account} with the entered
     * username and password via {@link AccountManager#addAccountExplicitly}.
     * On success, shows a confirmation toast and navigates to
     * {@link MainActivity}. On failure (e.g., duplicate username), shows
     * an error toast.
     */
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
            ThemeHelper.Theme cached = loadThemeColorsForUser(username);
            if (cached != null) {
                goToMain(username, cached);
            } else {
                generateAndApplyTheme(themeDescription, username);
            }
        } else {
            Toast.makeText(this, "User already exists", Toast.LENGTH_SHORT).show();
        }
    }

    /**
     * Calls the Gemini API to generate a UI color theme from the user's
     * natural language description. Runs on a background thread to avoid
     * blocking the UI. On success, parses the response into a
     * {@link ThemeHelper.Theme} and navigates to {@link MainActivity}.
     * Falls back to the default theme if the API call fails.
     *
     * @param themeDescription the user's natural language theme description
     * @param username         the authenticated username
     */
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

    /**
     * Saves the user's theme description to SharedPreferences so it can
     * be reloaded on subsequent logins.
     *
     * @param username    the user whose description to save
     * @param description the natural language theme description
     */
    private void saveThemeDescriptionForUser(String username, String description) {
        SharedPreferences prefs = getSharedPreferences(PREFS_NAME, MODE_PRIVATE);
        prefs.edit().putString(username.toLowerCase() + "_description", description).apply();
    }

    /**
     * Loads the saved theme description for a given user from SharedPreferences.
     * Returns "clean and minimal" as the default if no description was saved.
     *
     * @param username the user whose description to load
     * @return the saved theme description, or "clean and minimal" as default
     */
    private String loadThemeDescriptionForUser(String username) {
        SharedPreferences prefs = getSharedPreferences(PREFS_NAME, MODE_PRIVATE);
        return prefs.getString(username.toLowerCase() + "_description", "clean and minimal");
    }

    /**
     * Saves the generated theme color values for a user to SharedPreferences.
     *
     * @param username the user whose theme to save
     * @param theme    the generated {@link ThemeHelper.Theme} containing color values
     */
    private void saveThemeColorsForUser(String username, ThemeHelper.Theme theme) {
        SharedPreferences prefs = getSharedPreferences(PREFS_NAME, MODE_PRIVATE);
        prefs.edit()
                .putInt(username.toLowerCase() + "_bg", theme.backgroundColor)
                .putInt(username.toLowerCase() + "_text", theme.textColor)
                .putInt(username.toLowerCase() + "_accent", theme.accentColor)
                .putBoolean(username.toLowerCase() + "_cached", true)
                .apply();
    }

    /**
     * Loads cached theme colors for a user from SharedPreferences.
     * Returns {@code null} if no cached theme exists, signalling that
     * a fresh Gemini API call is needed.
     *
     * @param username the user whose cached theme to load
     * @return the cached {@link ThemeHelper.Theme}, or null if not cached
     */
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

    /**
     * Navigates to {@link MainActivity}, passing the authenticated username
     * and theme colors as Intent extras. Finishes this activity so the user
     * cannot navigate back to the login screen with the back button.
     *
     * @param username the authenticated user's name
     * @param theme    the generated {@link ThemeHelper.Theme} to apply
     */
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
