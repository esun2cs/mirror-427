package edu.uiuc.cs427app;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;

/**
 * Displays detailed weather information for a selected city.
 * Receives the city name through an Intent extra ({@code "city"}) from
 * {@link MainActivity} and populates the welcome message and weather
 * information TextViews. The Show Map button launches {@link MapActivity}
 * to display the city on an interactive map, and the weather button
 * launches {@link WeatherActivity}.
 */
public class DetailsActivity extends AppCompatActivity implements View.OnClickListener {

    /**
     * Initializes the details screen. Extracts the city name from the
     * incoming Intent, builds welcome and weather-info strings, and
     * populates the corresponding TextViews. Also wires the map and
     * weather buttons.
     *
     * @param savedInstanceState the saved instance state bundle, or null
     */
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_details);

        // Process the Intent payload that has opened this Activity and show the information accordingly
        String cityName = getIntent().getStringExtra("city");
        String welcome = "Welcome to the " + cityName;
        String cityWeatherInfo = "Detailed information about the weather of " + cityName;

        // Initializing the GUI elements
        TextView welcomeMessage = findViewById(R.id.welcomeText);
        TextView cityInfoMessage = findViewById(R.id.cityInfo);

        welcomeMessage.setText(welcome);
        cityInfoMessage.setText(cityWeatherInfo);
        // Get the weather information from a Service that connects to a weather server and show the results

        // Initialize the "Show Map" button and set onClick listener
        Button buttonMap = findViewById(R.id.mapButton);
        buttonMap.setOnClickListener(this);

        // Initialize the weather button and set onClick listener
        Button buttonWeather = findViewById(R.id.buttonWeather);
        buttonWeather.setOnClickListener(this);
    }

    /**
     * Handles click events for buttons on this page. Launches
     * {@link MapActivity} or {@link WeatherActivity} with the selected
     * city name as an Intent extra.
     *
     * @param view the view that was clicked
     */
    @Override
    public void onClick(View view) {
        String cityName = getIntent().getStringExtra("city");

        if (view.getId() == R.id.mapButton) {
            Intent intent = new Intent(DetailsActivity.this, MapActivity.class);
            intent.putExtra("city", cityName);
            startActivity(intent);
        } else if (view.getId() == R.id.buttonWeather) {
            Intent intent = new Intent(DetailsActivity.this, WeatherActivity.class);
            intent.putExtra("city", cityName);
            startActivity(intent);
        }
    }
}

