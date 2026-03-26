package edu.uiuc.cs427app;

import android.app.AlertDialog;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.res.ColorStateList;
import android.os.Bundle;
import android.text.InputType;
import android.util.TypedValue;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;

import android.view.View;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;

import android.widget.Button;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.Locale;
import java.util.Set;

/**
 * Main screen of the app, displayed after successful authentication.
 * Shows a dynamic, per-user list of city locations with buttons to view
 * weather details or remove each city. Cities are validated against the
 * Nominatim geocoding API before being added. The title bar displays the
 * authenticated username, and LLM-generated theme colors are applied to
 * all UI elements.
 */
public class MainActivity extends AppCompatActivity {

    private LinearLayout locationsContainer;
    private TextView emptyLocationsText;
    private String username;
    private int themeAccentColor;
    private int themeTextColor;
    private final ArrayList<String> cities = new ArrayList<>();

    /**
     * Initializes the main screen. Sets up click listeners for city buttons,
     * the add-location button, and the logout button. Retrieves the username
     * from the launching Intent and displays it in the title bar.
     *
     * @param savedInstanceState the saved instance state bundle, or null
     */
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        // Get theme colors passed from LogInAuthActivity
        themeAccentColor = getIntent().getIntExtra("accentColor", 0xFF6200EE);
        themeTextColor = getIntent().getIntExtra("textColor", 0xFF000000);
        int bgColor = getIntent().getIntExtra("bgColor", 0xFFFFFFFF);

        // Apply background color to the main layout
        View mainLayout = findViewById(R.id.mainLayout);
        mainLayout.setBackgroundColor(bgColor);

        // Apply text color to static TextViews
        TextView tvTitle = findViewById(R.id.textView3);
        TextView tvLocations = findViewById(R.id.textView4);
        tvTitle.setTextColor(themeTextColor);
        tvLocations.setTextColor(themeTextColor);

        // Initialize dynamic city list UI
        locationsContainer = findViewById(R.id.locationsContainer);
        emptyLocationsText = findViewById(R.id.textEmptyLocations);
        emptyLocationsText.setTextColor(themeTextColor);

        Button buttonNew = findViewById(R.id.buttonAddLocation);
        Button logoutBtn = findViewById(R.id.buttonLogout);

        // Apply accent color to static buttons
        buttonNew.setBackgroundColor(themeAccentColor);
        logoutBtn.setBackgroundColor(themeAccentColor);

        buttonNew.setOnClickListener(v -> showAddLocationDialog());

        // Show username in title bar
        username = getIntent().getStringExtra("username");
        if (username != null) {
            setTitle("Team 418 - " + username);
        }

        loadCitiesForUser();
        renderCities();

        // Logout: clear back stack and return to login screen
        logoutBtn.setOnClickListener(v -> {
            Intent intent = new Intent(this, LogInAuthActivity.class);
            intent.setFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP);
            startActivity(intent);
            finish();
        });
    }

    /**
     * Shows an input dialog prompting the user to enter a city name.
     * On confirmation, passes the input to {@link #attemptAddCity(String)}
     * for validation and addition.
     */
    private void showAddLocationDialog() {
        final EditText input = new EditText(this);
        input.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_CAP_WORDS);
        input.setHint("City name (e.g., Champaign)");

        new AlertDialog.Builder(this)
                .setTitle("Add a location")
                .setView(input)
                .setPositiveButton("Add", (dialog, which) -> {
                    String city = input.getText().toString().trim();
                    attemptAddCity(city);
                })
                .setNegativeButton("Cancel", (dialog, which) -> dialog.dismiss())
                .show();
    }

    /**
     * Validates basic input rules before calling the external geocoding service.
     * Rejects empty values and duplicate entries already in the user's list.
     */
    private void attemptAddCity(String city) {
        if (city == null || city.trim().isEmpty()) {
            Toast.makeText(this, "Please enter a city name.", Toast.LENGTH_SHORT).show();
            return;
        }

        if (containsCityIgnoreCase(city)) {
            Toast.makeText(this, "That city is already in your list.", Toast.LENGTH_SHORT).show();
            return;
        }

        validateCityWithNominatim(city);
    }

    /**
     * Adds a city only if it does not already exist in the list (case-insensitive).
     *
     * @return true if the city was added, false if it was already present
     */
    private boolean addCityIfMissing(String city) {
        for (String existing : cities) {
            if (existing.equalsIgnoreCase(city)) {
                return false;
            }
        }
        cities.add(city);
        return true;
    }

    /**
     * Checks whether a given city name already exists in the list.
     */
    private boolean containsCityIgnoreCase(String city) {
        for (String existing : cities) {
            if (existing.equalsIgnoreCase(city)) return true;
        }
        return false;
    }

    /**
     * Calls Nominatim on a background thread to verify that a city is real.
     * If validation succeeds, the city is added and persisted for the current user.
     */
    private void validateCityWithNominatim(String city) {
        AlertDialog progress = new AlertDialog.Builder(this)
                .setTitle("Checking location")
                .setMessage("Validating '" + city + "'...")
                .setCancelable(false)
                .create();
        progress.show();

        new Thread(() -> {
            ValidationResult result;
            try {
                result = nominatimLookup(city);
            } catch (Exception e) {
                result = ValidationResult.error("Couldn't validate right now. Check your connection and try again.");
            }

            ValidationResult finalResult = result;
            runOnUiThread(() -> {
                if (progress.isShowing()) progress.dismiss();

                if (!finalResult.ok) {
                    Toast.makeText(this, finalResult.message, Toast.LENGTH_LONG).show();
                    return;
                }

                if (containsCityIgnoreCase(city)) {
                    Toast.makeText(this, "That city is already in your list.", Toast.LENGTH_SHORT).show();
                    return;
                }

                cities.add(finalResult.canonicalName != null ? finalResult.canonicalName : city);
                saveCitiesForUser();
                renderCities();
                Toast.makeText(this, "Added '" + (finalResult.canonicalName != null ? finalResult.canonicalName : city) + "'.", Toast.LENGTH_SHORT).show();
            });
        }).start();
    }

    /**
     * Performs a single Nominatim lookup and maps the response to a canonical city name.
     * Returns an error result for no-match responses, HTTP failures, or weak fuzzy matches.
     */
    private ValidationResult nominatimLookup(String city) throws IOException, JSONException {
        String cityParam = URLEncoder.encode(city, StandardCharsets.UTF_8.name());
        String urlStr = "https://nominatim.openstreetmap.org/search?city=" + cityParam
                + "&format=json&limit=1&addressdetails=0&namedetails=1&accept-language=en";
        URL url = new URL(urlStr);

        HttpURLConnection conn = (HttpURLConnection) url.openConnection();
        conn.setRequestMethod("GET");
        conn.setConnectTimeout(10000);
        conn.setReadTimeout(10000);
        conn.setRequestProperty("Accept", "application/json");
        conn.setRequestProperty("Accept-Language", "en");
        conn.setRequestProperty("User-Agent", "CS427App/1.0 (edu.uiuc.cs427app)");

        int code = conn.getResponseCode();
        InputStream is = (code >= 200 && code < 300) ? conn.getInputStream() : conn.getErrorStream();
        String body = readAll(is);
        conn.disconnect();

        if (code < 200 || code >= 300) {
            return ValidationResult.error("Validation service error (" + code + "). Try again.");
        }

        JSONArray arr = new JSONArray(body);
        if (arr.length() == 0) {
            return ValidationResult.error("No matching location found for '" + city + "'.");
        }

        JSONObject first = arr.getJSONObject(0);
        String canonical = null;

        // Prefer English name from namedetails if present.
        JSONObject nameDetails = first.optJSONObject("namedetails");
        if (nameDetails != null) {
            String en = nameDetails.optString("name:en", "").trim();
            if (!en.isEmpty()) canonical = en;
            if (canonical == null) {
                String name = nameDetails.optString("name", "").trim();
                if (!name.isEmpty()) canonical = name;
            }
        }

        // Fall back to display_name (should be English due to accept-language=en).
        if (canonical == null) {
            String displayName = first.optString("display_name", "").trim();
            if (!displayName.isEmpty()) {
                canonical = displayName.split(",")[0].trim();
            }
        }

        // Last resort: keep exactly what the user typed.
        if (canonical == null || canonical.isEmpty()) canonical = city.trim();

        // Guard against fuzzy false positives (e.g., input "Fake City" returning unrelated "Fake").
        if (!isStrongNameMatch(city, canonical)) {
            return ValidationResult.error("No matching location found for '" + city + "'.");
        }

        return ValidationResult.ok(canonical);
    }

    /**
     * Ensures the resolved name from geocoding is close enough to user input
     * to avoid unrelated fuzzy matches.
     */
    private boolean isStrongNameMatch(String userInput, String resolvedName) {
        String in = normalizeName(userInput);
        String out = normalizeName(resolvedName);
        if (in.isEmpty() || out.isEmpty()) return false;
        if (in.equals(out)) return true;
        if (out.contains(in) || in.contains(out)) return true;

        Set<String> inTokens = tokens(in);
        Set<String> outTokens = tokens(out);
        if (inTokens.isEmpty() || outTokens.isEmpty()) return false;

        int overlap = 0;
        for (String t : inTokens) {
            if (outTokens.contains(t)) overlap++;
        }

        double coverage = (double) overlap / (double) inTokens.size();
        return coverage >= 0.8;
    }

    /**
     * Normalizes a place name for comparison by lowercasing, stripping punctuation,
     * and removing generic location words.
     */
    private String normalizeName(String s) {
        if (s == null) return "";
        String n = s.toLowerCase(Locale.US)
                .replaceAll("[^a-z0-9 ]", " ")
                .replaceAll("\\b(city|town|village|municipality)\\b", " ")
                .replaceAll("\\s+", " ")
                .trim();
        return n;
    }

    /**
     * Splits a normalized string into unique tokens for overlap-based matching.
     */
    private Set<String> tokens(String s) {
        Set<String> set = new HashSet<>();
        if (s == null || s.isEmpty()) return set;
        for (String part : s.split(" ")) {
            String t = part.trim();
            if (!t.isEmpty()) set.add(t);
        }
        return set;
    }

    /**
     * Reads the full contents of an input stream as UTF-8 text.
     */
    private String readAll(InputStream is) throws IOException {
        if (is == null) return "";
        BufferedReader br = new BufferedReader(new InputStreamReader(is, StandardCharsets.UTF_8));
        StringBuilder sb = new StringBuilder();
        String line;
        while ((line = br.readLine()) != null) {
            sb.append(line);
        }
        br.close();
        return sb.toString();
    }

    /**
     * Removes a city by list index, persists the change, and refreshes the UI.
     */
    private void removeCityAt(int index) {
        if (index < 0 || index >= cities.size()) return;
        cities.remove(index);
        saveCitiesForUser();
        renderCities();
    }

    /**
     * Rebuilds the location rows based on the in-memory city list.
     * Each row includes Show Details and Remove City actions.
     */
    private void renderCities() {
        if (locationsContainer == null) return;

        locationsContainer.removeAllViews();

        if (cities.isEmpty()) {
            if (emptyLocationsText != null) emptyLocationsText.setVisibility(View.VISIBLE);
            return;
        }

        if (emptyLocationsText != null) emptyLocationsText.setVisibility(View.GONE);

        for (int i = 0; i < cities.size(); i++) {
            final int idx = i;
            final String city = cities.get(i);

            LinearLayout row = new LinearLayout(this);
            row.setOrientation(LinearLayout.HORIZONTAL);
            row.setLayoutParams(new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
            ));

            TextView cityLabel = new TextView(this);
            LinearLayout.LayoutParams labelParams = new LinearLayout.LayoutParams(
                    0,
                    LinearLayout.LayoutParams.WRAP_CONTENT,
                    1f
            );
            cityLabel.setLayoutParams(labelParams);
            cityLabel.setText(city);
            cityLabel.setTextColor(themeTextColor);

            Button detailsButton = new Button(this);
            detailsButton.setText("Show Details");
            detailsButton.setBackgroundColor(themeAccentColor);
            detailsButton.setOnClickListener(v -> {
                Intent intent = new Intent(this, DetailsActivity.class);
                intent.putExtra("city", city);
                startActivity(intent);
            });

            Button deleteButton = new Button(this);
            deleteButton.setText("Remove City");
            deleteButton.setOnClickListener(v -> confirmRemoveCity(idx, city));

            row.addView(cityLabel);
            row.addView(detailsButton);
            row.addView(deleteButton);

            locationsContainer.addView(row);
        }
    }

    /**
     * Resolves a color attribute from the active theme, with a purple fallback.
     */
    private int getThemeColor(int attrResId) {
        TypedValue tv = new TypedValue();
        boolean found = getTheme().resolveAttribute(attrResId, tv, true);
        if (!found) {
            return ContextCompat.getColor(this, R.color.purple_500);
        }
        return tv.data;
    }

    /**
     * Asks the user to confirm deletion before removing a city.
     */
    private void confirmRemoveCity(int index, String city) {
        new AlertDialog.Builder(this)
                .setTitle("Remove city?")
                .setMessage("Remove '" + city + "' from your locations?")
                .setPositiveButton("Yes, remove", (dialog, which) -> removeCityAt(index))
                .setNegativeButton("No, keep it", (dialog, which) -> dialog.dismiss())
                .show();
    }

    /**
     * Provides app-local storage for per-user location lists.
     */
    private SharedPreferences prefs() {
        return getSharedPreferences("user_locations", Context.MODE_PRIVATE);
    }

    /**
     * Builds the storage key for the currently logged-in user.
     */
    private String citiesKey() {
        String u = (username == null) ? "" : username.toLowerCase(Locale.US).trim();
        return "cities_json_" + u;
    }

    /**
     * Loads the current user's saved city list from SharedPreferences.
     */
    private void loadCitiesForUser() {
        cities.clear();
        String raw = prefs().getString(citiesKey(), null);
        if (raw == null || raw.trim().isEmpty()) return;

        try {
            JSONArray arr = new JSONArray(raw);
            for (int i = 0; i < arr.length(); i++) {
                String c = arr.optString(i, "").trim();
                if (!c.isEmpty()) {
                    addCityIfMissing(c);
                }
            }
        } catch (JSONException ignored) {
            // If parsing fails, treat as empty for now.
        }
    }

    /**
     * Persists the current user's city list as a JSON array string.
     */
    private void saveCitiesForUser() {
        JSONArray arr = new JSONArray();
        for (String c : cities) {
            arr.put(c);
        }
        prefs().edit().putString(citiesKey(), arr.toString()).apply();
    }

    /**
     * Immutable value object representing the outcome of a Nominatim
     * city-validation lookup. Holds the canonical city name on success
     * or a user-facing error message on failure.
     */
    private static class ValidationResult {
        final boolean ok;
        final String canonicalName;
        final String message;

        /**
         * Constructs a ValidationResult.
         *
         * @param ok            whether the validation succeeded
         * @param canonicalName the resolved city name (null on failure)
         * @param message       a user-facing error message (null on success)
         */
        private ValidationResult(boolean ok, String canonicalName, String message) {
            this.ok = ok;
            this.canonicalName = canonicalName;
            this.message = message;
        }

        /**
         * Factory for a successful validation result.
         *
         * @param canonicalName the resolved canonical city name
         * @return a successful ValidationResult
         */
        static ValidationResult ok(String canonicalName) {
            return new ValidationResult(true, canonicalName, null);
        }

        /**
         * Factory for a failed validation result.
         *
         * @param message a user-facing description of the failure
         * @return a failed ValidationResult
         */
        static ValidationResult error(String message) {
            return new ValidationResult(false, null, message);
        }
    }
}
