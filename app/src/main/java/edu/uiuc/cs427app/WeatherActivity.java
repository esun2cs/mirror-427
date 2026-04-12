package edu.uiuc.cs427app;

import android.content.Intent;
import android.os.Bundle;
import android.view.MenuItem;
import android.widget.Button;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.IOException;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;
import java.net.URLEncoder;

import okhttp3.Call;
import okhttp3.Callback;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.Response;

/**
 * Displays current weather information for a selected city.
 *
 * This activity receives a city name (e.g. from {@link MainActivity} or
 * {@link DetailsActivity}), fetches
 * real-time weather data from the OpenWeather API, and displays key
 * information including temperature, weather condition, humidity, wind,
 * and last updated time.
 *
 * A "Weather Insights" button is also provided as an entry point for
 * AI-based analysis.
 */
public class WeatherActivity extends AppCompatActivity {

    /** HTTP client used to perform API requests. */
    private final OkHttpClient client = new OkHttpClient();

    /** Weather data stored after a successful fetch, for passing to WeatherInsightsActivity. */
    private String cityName;
    private double fetchedTemp;
    private String fetchedDesc;
    private int fetchedHumidity;
    private double fetchedWind;
    private boolean weatherFetched = false;
    private int bgColor, textColor, accentColor;

    /**
     * Initializes the weather screen.
     *
     * Extracts the selected city name from the Intent, initializes UI elements,
     * displays placeholder values, and triggers the weather data fetch.
     *
     * @param savedInstanceState the saved instance state bundle, or null
     */
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_weather);

        if (getSupportActionBar() != null) {
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
        }

        // Retrieve city name from intent
        cityName = getIntent().getStringExtra("city");

        // Get theme colors from intent
        bgColor = getIntent().getIntExtra("bgColor", 0xFFFFFFFF);
        textColor = getIntent().getIntExtra("textColor", 0xFF000000);
        accentColor = getIntent().getIntExtra("accentColor", 0xFF6200EE);

        // Initialize UI components
        TextView weatherTitle = findViewById(R.id.weatherTitle);
        TextView tvCity = findViewById(R.id.tvCity);
        TextView tvDateTime = findViewById(R.id.tvDateTime);
        TextView tvTemperature = findViewById(R.id.tvTemperature);
        TextView tvWeather = findViewById(R.id.tvWeather);
        TextView tvHumidity = findViewById(R.id.tvHumidity);
        TextView tvWind = findViewById(R.id.tvWind);
        Button btnWeatherInsights = findViewById(R.id.btnWeatherInsights);

        // Apply theme colors
        findViewById(R.id.weatherScrollView).setBackgroundColor(bgColor);
        weatherTitle.setTextColor(textColor);
        tvCity.setTextColor(textColor);
        tvDateTime.setTextColor(textColor);
        tvTemperature.setTextColor(textColor);
        tvWeather.setTextColor(textColor);
        tvHumidity.setTextColor(textColor);
        tvWind.setTextColor(textColor);
        btnWeatherInsights.setBackgroundColor(accentColor);

        // Display initial placeholder values
        String now = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault())
                .format(new Date());

        weatherTitle.setText("Weather for " + cityName);
        tvCity.setText("City: " + cityName);
        tvDateTime.setText("Date/Time: " + now);
        tvTemperature.setText("Temperature: loading...");
        tvWeather.setText("Weather: loading...");
        tvHumidity.setText("Humidity: loading...");
        tvWind.setText("Wind: loading...");

        btnWeatherInsights.setOnClickListener(v -> {
            if (!weatherFetched) {
                Toast.makeText(this, "Weather data is still loading, please wait.", Toast.LENGTH_SHORT).show();
                return;
            }
            Intent intent = new Intent(this, WeatherInsightsActivity.class);
            intent.putExtra("city", cityName);
            intent.putExtra("temperature", fetchedTemp);
            intent.putExtra("weatherDesc", fetchedDesc);
            intent.putExtra("humidity", fetchedHumidity);
            intent.putExtra("windSpeed", fetchedWind);
            intent.putExtra("bgColor", bgColor);
            intent.putExtra("textColor", textColor);
            intent.putExtra("accentColor", accentColor);
            startActivity(intent);
        });

        // Fetch real-time weather data
        fetchWeather(cityName, tvTemperature, tvWeather, tvHumidity, tvWind, tvDateTime);
    }

    /**
     * Handles the action bar up (back) control: returns to the previous screen
     * (typically {@link MainActivity}).
     */
    @Override
    public boolean onOptionsItemSelected(MenuItem item) {
        if (item.getItemId() == android.R.id.home) {
            finish();
            return true;
        }
        return super.onOptionsItemSelected(item);
    }

    /**
     * Fetches weather data from the OpenWeather API.
     *
     * Builds the API request using the provided city name, sends an asynchronous
     * HTTP request, and updates the UI with the parsed results.
     *
     * @param cityName       the selected city name
     * @param tvTemperature  TextView for temperature display
     * @param tvWeather      TextView for weather condition display
     * @param tvHumidity     TextView for humidity display
     * @param tvWind         TextView for wind speed display
     * @param tvDateTime     TextView for last updated time display
     */
    private void fetchWeather(
            String cityName,
            TextView tvTemperature,
            TextView tvWeather,
            TextView tvHumidity,
            TextView tvWind,
            TextView tvDateTime
    ) {
        String apiKey = BuildConfig.OPEN_WEATHER_API_KEY;

        // Check if API key is available
        if (apiKey == null || apiKey.equals("MISSING_KEY") || apiKey.isEmpty()) {
            Toast.makeText(this, "Weather API key is missing", Toast.LENGTH_SHORT).show();
            return;
        }

        // Build API URL (metric units for Celsius)
        String encodedCity;
        try {
            encodedCity = URLEncoder.encode(cityName, "UTF-8");
        } catch (Exception e) {
            encodedCity = cityName;
        }

        String url = "https://api.openweathermap.org/data/2.5/weather?q="
                + encodedCity
                + "&appid=" + apiKey
                + "&units=metric";

        Request request = new Request.Builder()
                .url(url)
                .build();

        // Execute API call asynchronously
        client.newCall(request).enqueue(new Callback() {

            /**
             * Called when the request fails (e.g., network error).
             */
            @Override
            public void onFailure(Call call, IOException e) {
                runOnUiThread(() ->
                        Toast.makeText(WeatherActivity.this, "Failed to fetch weather data", Toast.LENGTH_SHORT).show()
                );
            }

            /**
             * Called when the API response is received.
             * Parses JSON response and updates UI accordingly.
             */
            @Override
            public void onResponse(Call call, Response response) throws IOException {
                if (!response.isSuccessful() || response.body() == null) {
                    runOnUiThread(() ->
                            Toast.makeText(WeatherActivity.this, "Weather API error", Toast.LENGTH_SHORT).show()
                    );
                    return;
                }

                String responseBody = response.body().string();

                try {
                    // Parse JSON response
                    JSONObject jsonObject = new JSONObject(responseBody);

                    JSONObject mainObject = jsonObject.getJSONObject("main");
                    JSONArray weatherArray = jsonObject.getJSONArray("weather");
                    JSONObject weatherObject = weatherArray.getJSONObject(0);
                    JSONObject windObject = jsonObject.getJSONObject("wind");

                    double temperature = mainObject.getDouble("temp");
                    int humidity = mainObject.getInt("humidity");
                    String weatherDescription = weatherObject.getString("description");
                    double windSpeed = windObject.getDouble("speed");

                    // Store for WeatherInsightsActivity
                    fetchedTemp = temperature;
                    fetchedDesc = weatherDescription;
                    fetchedHumidity = humidity;
                    fetchedWind = windSpeed;
                    weatherFetched = true;

                    // Generate current timestamp for display
                    String updatedTime = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault())
                            .format(new Date());

                    // Update UI on main thread
                    runOnUiThread(() -> {
                        tvTemperature.setText("Temperature: " + temperature + " °C");
                        tvWeather.setText("Weather: " + weatherDescription);
                        tvHumidity.setText("Humidity: " + humidity + "%");
                        tvWind.setText("Wind: " + windSpeed + " m/s");
                        tvDateTime.setText("Date/Time: " + updatedTime);
                    });

                } catch (Exception e) {
                    runOnUiThread(() ->
                            Toast.makeText(WeatherActivity.this, "Failed to parse weather data", Toast.LENGTH_SHORT).show()
                    );
                }
            }
        });
    }
}
