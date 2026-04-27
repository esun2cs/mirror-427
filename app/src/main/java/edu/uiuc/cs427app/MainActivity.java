package edu.uiuc.cs427app;

import android.app.AlertDialog;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.text.InputType;
import android.util.TypedValue;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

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
 * Main screen after authentication: per-user city list with add/remove, Nominatim validation,
 * persistence, and theme colors passed from {@link LogInAuthActivity}.
 */
public class MainActivity extends AppCompatActivity {

    /**
     * When true, skips Nominatim validation to keep instrumentation tests
     * deterministic and independent of network/service behavior.
     */
    private boolean testModeSkipValidation = false;

    private LinearLayout locationsContainer;
    private TextView emptyLocationsText;
    private String username;

    /** Theme colors from login (defaults match {@link ThemeHelper} fallback). */
    private int bgColor = 0xFFFFFFFF;
    private int textColor = 0xFF000000;
    private int accentColor = 0xFF6200EE;

    private final ArrayList<String> cities = new ArrayList<>();

    /**
     * Initializes the main screen. Reads theme colors from the launching
     * Intent, loads the user's saved city list, and wires add/logout buttons.
     *
     * @param savedInstanceState the saved instance state bundle, or null
     */
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        testModeSkipValidation = getIntent().getBooleanExtra("testModeSkipValidation", false);

        bgColor = getIntent().getIntExtra("bgColor", bgColor);
        textColor = getIntent().getIntExtra("textColor", textColor);
        accentColor = getIntent().getIntExtra("accentColor", accentColor);

        locationsContainer = findViewById(R.id.locationsContainer);
        emptyLocationsText = findViewById(R.id.textEmptyLocations);
        Button buttonNew = findViewById(R.id.buttonAddLocation);
        Button logoutBtn = findViewById(R.id.buttonLogout);

        applyThemeToStaticViews();

        buttonNew.setOnClickListener(v -> showAddLocationDialog());

        username = getIntent().getStringExtra("username");
        if (username != null) {
            setTitle("Team 418 - " + username);
        }

        loadCitiesForUser();
        renderCities();

        logoutBtn.setOnClickListener(v -> {
            Intent intent = new Intent(this, LogInAuthActivity.class);
            intent.setFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP);
            startActivity(intent);
            finish();
        });
    }

    /**
     * Applies background and text/accent colors from the login theme to views declared in the layout.
     */
    private void applyThemeToStaticViews() {
        View mainLayout = findViewById(R.id.mainLayout);
        mainLayout.setBackgroundColor(bgColor);

        TextView tvTitle = findViewById(R.id.textView3);
        TextView tvLocations = findViewById(R.id.textView4);
        tvTitle.setTextColor(textColor);
        tvLocations.setTextColor(textColor);
        if (emptyLocationsText != null) {
            emptyLocationsText.setTextColor(textColor);
        }

        Button addBtn = findViewById(R.id.buttonAddLocation);
        Button logoutBtn = findViewById(R.id.buttonLogout);
        addBtn.setBackgroundColor(accentColor);
        logoutBtn.setBackgroundColor(accentColor);
    }

    /**
     * Shows an input dialog for the user to type a city name.
     * On confirmation, passes input to {@link #attemptAddCity(String)}.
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

        if (testModeSkipValidation) {
            // Test-only: bypass external validation so UI tests don't depend on network.
            if (addCityIfMissing(city)) {
                saveCitiesForUser();
                renderCities();
            }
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

        JSONObject nameDetails = first.optJSONObject("namedetails");
        if (nameDetails != null) {
            String en = nameDetails.optString("name:en", "").trim();
            if (!en.isEmpty()) canonical = en;
            if (canonical == null) {
                String name = nameDetails.optString("name", "").trim();
                if (!name.isEmpty()) canonical = name;
            }
        }

        if (canonical == null) {
            String displayName = first.optString("display_name", "").trim();
            if (!displayName.isEmpty()) {
                canonical = displayName.split(",")[0].trim();
            }
        }

        if (canonical == null || canonical.isEmpty()) canonical = city.trim();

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
     * Each row includes Weather, Map, and Remove City buttons, themed with accent/text colors.
     */
    private void renderCities() {
        if (locationsContainer == null) return;

        locationsContainer.removeAllViews();

        if (cities.isEmpty()) {
            if (emptyLocationsText != null) emptyLocationsText.setVisibility(View.VISIBLE);
            return;
        }

        if (emptyLocationsText != null) emptyLocationsText.setVisibility(View.GONE);

        int buttonGapPx = (int) TypedValue.applyDimension(
                TypedValue.COMPLEX_UNIT_DIP, 8, getResources().getDisplayMetrics());

        for (int i = 0; i < cities.size(); i++) {
            final int idx = i;
            final String city = cities.get(i);

            LinearLayout row = new LinearLayout(this);
            row.setOrientation(LinearLayout.HORIZONTAL);
            LinearLayout.LayoutParams rowLp = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
            );
            if (i < cities.size() - 1) {
                rowLp.bottomMargin = buttonGapPx;
            }
            row.setLayoutParams(rowLp);

            TextView cityLabel = new TextView(this);
            LinearLayout.LayoutParams labelParams = new LinearLayout.LayoutParams(
                    0,
                    LinearLayout.LayoutParams.WRAP_CONTENT,
                    2f
            );
            cityLabel.setLayoutParams(labelParams);
            cityLabel.setText(city);
            cityLabel.setTextColor(textColor);

            Button weatherButton = new Button(this);
            weatherButton.setText("Weather");
            weatherButton.setBackgroundColor(accentColor);
            LinearLayout.LayoutParams weatherLp = new LinearLayout.LayoutParams(
                    0,
                    LinearLayout.LayoutParams.WRAP_CONTENT,
                    1.3f
            );
            weatherButton.setOnClickListener(v -> {
                Intent intent = new Intent(this, WeatherActivity.class);
                intent.putExtra("city", city);
                intent.putExtra("bgColor", bgColor);
                intent.putExtra("textColor", textColor);
                intent.putExtra("accentColor", accentColor);
                startActivity(intent);
            });
            weatherLp.setMarginStart(buttonGapPx);
            weatherButton.setLayoutParams(weatherLp);

            Button mapButton = new Button(this);
            mapButton.setText("Map");
            mapButton.setBackgroundColor(accentColor);
            LinearLayout.LayoutParams mapLp = new LinearLayout.LayoutParams(
                    0,
                    LinearLayout.LayoutParams.WRAP_CONTENT,
                    0.7f
            );
            mapButton.setOnClickListener(v -> {
                Intent intent = new Intent(this, MapActivity.class);
                intent.putExtra("city", city);
                intent.putExtra("bgColor", bgColor);
                intent.putExtra("textColor", textColor);
                intent.putExtra("accentColor", accentColor);
                startActivity(intent);
            });
            mapLp.setMarginStart(buttonGapPx);
            mapButton.setLayoutParams(mapLp);


            Button removeButton = new Button(this);
            removeButton.setText("Remove City");
            removeButton.setBackgroundColor(accentColor);
            LinearLayout.LayoutParams removeLp = new LinearLayout.LayoutParams(
                    0,
                    LinearLayout.LayoutParams.WRAP_CONTENT,
                    1.7f
            );
            removeLp.setMarginStart(buttonGapPx);
            removeButton.setLayoutParams(removeLp);
            removeButton.setOnClickListener(v -> confirmRemoveCity(idx, city));

            row.addView(cityLabel);
            row.addView(weatherButton);
            row.addView(mapButton);
            row.addView(removeButton);

            locationsContainer.addView(row);
        }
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
                if (!c.isEmpty() && addCityIfMissing(c)) {
                    // added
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

    /** Simple value object holding the result of a Nominatim city lookup. */
    private static class ValidationResult {
        final boolean ok;
        final String canonicalName;
        final String message;

        /** @param ok true if lookup succeeded
         *  @param canonicalName resolved name, or null on failure
         *  @param message error message, or null on success */
        private ValidationResult(boolean ok, String canonicalName, String message) {
            this.ok = ok;
            this.canonicalName = canonicalName;
            this.message = message;
        }

        /** Creates a successful result with the given canonical name. */
        static ValidationResult ok(String canonicalName) {
            return new ValidationResult(true, canonicalName, null);
        }

        /** Creates a failure result with the given user-facing message. */
        static ValidationResult error(String message) {
            return new ValidationResult(false, null, message);
        }
    }
}
