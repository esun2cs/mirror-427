package edu.uiuc.cs427app;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;

/**
 * onCreate method for this Activity. Sets the UI of the activity.
 * Displays detailed weather information for a selected city.
 * Receives the city name through an Intent extra ({@code "city"}) from
 * {@link MainActivity} and populates the welcome message and weather
 * information TextViews. 
 * Show Map button is wired to launch {@link MapActivity} with the selected city.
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
        String cityName = getIntent().getStringExtra("city");
        String welcome = "Welcome to the "+cityName;
        String cityWeatherInfo = "Detailed information about the weather of "+cityName;

        // Initializing the GUI elements
        TextView welcomeMessage = findViewById(R.id.welcomeText);
        TextView cityInfoMessage = findViewById(R.id.cityInfo);

        welcomeMessage.setText(welcome);
        cityInfoMessage.setText(cityWeatherInfo);
        // Get the weather information from a Service that connects to a weather server and show the results
        
        // Initialize the "Show Map" button and set onClick listener
        Button buttonMap = findViewById(R.id.mapButton);
        buttonMap.setOnClickListener(this);

    }

    /**
     * onClick listener for the "Show Map" button.
     * Currently, this method does not do anything, but it can be extended in the future
     * to show the map view for the selected city.
     *
     * @param view the view object that was clicked
     */
    @Override
    public void onClick(View view) {
        if (view.getId() == R.id.mapButton) {
            String cityName = getIntent().getStringExtra("city");
            Intent intent = new Intent(DetailsActivity.this, MapActivity.class);
            intent.putExtra("city", cityName);
            startActivity(intent);
        }
    }
}

