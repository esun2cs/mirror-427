package edu.uiuc.cs427app;

import android.os.Bundle;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

/**
 * Displays detailed weather information for a selected city.
 * Receives the city name through an Intent extra ({@code "city"}) from
 * {@link MainActivity} and populates the welcome message and weather
 * information TextViews. Also provides a "Show Map" button (not yet
 * implemented) intended to open a map view of the city.
 */
public class DetailsActivity extends AppCompatActivity implements View.OnClickListener{

    /**
     * Initializes the details screen. Extracts the city name from the
     * incoming Intent, builds welcome and weather-info strings, and
     * populates the corresponding TextViews. Also wires the map button.
     *
     * @param savedInstanceState the saved instance state bundle, or null
     */
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_details);

        // Process the Intent payload that has opened this Activity and show the information accordingly
        String cityName = getIntent().getStringExtra("city").toString();
        String welcome = "Welcome to the "+cityName;
        String cityWeatherInfo = "Detailed information about the weather of "+cityName;

        // Initializing the GUI elements
        TextView welcomeMessage = findViewById(R.id.welcomeText);
        TextView cityInfoMessage = findViewById(R.id.cityInfo);

        welcomeMessage.setText(welcome);
        cityInfoMessage.setText(cityWeatherInfo);
        // Get the weather information from a Service that connects to a weather server and show the results

        Button buttonMap = findViewById(R.id.mapButton);
        buttonMap.setOnClickListener(this);

    }

    /**
     * Handles click events for the "Show Map" button.
     * Currently a placeholder — intended to launch a map Activity
     * showing the selected city's location.
     *
     * @param view the view that was clicked
     */
    @Override
    public void onClick(View view) {
        //Implement this (create an Intent that goes to a new Activity, which shows the map)
    }
}

