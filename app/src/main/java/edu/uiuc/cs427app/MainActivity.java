package edu.uiuc.cs427app;

import android.content.Intent;
import android.os.Bundle;

import androidx.appcompat.app.AppCompatActivity;

import android.view.View;

import androidx.navigation.ui.AppBarConfiguration;

import edu.uiuc.cs427app.databinding.ActivityMainBinding;

import android.widget.Button;
import android.widget.TextView;

/**
 * Main screen of the app, displayed after successful authentication.
 * Shows a list of hardcoded city locations (Champaign, Chicago, Los Angeles)
 * with buttons to view details for each city, an "Add a location" button
 * (not yet implemented), and a logout button. The title bar displays the
 * authenticated username.
 */
public class MainActivity extends AppCompatActivity implements View.OnClickListener {

    /** Navigation configuration (currently unused, reserved for future navigation). */
    private AppBarConfiguration appBarConfiguration;

    /** View binding for the main activity layout (currently unused). */
    private ActivityMainBinding binding;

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
        int bgColor = getIntent().getIntExtra("bgColor", 0xFFFFFFFF);
        int textColor = getIntent().getIntExtra("textColor", 0xFF000000);
        int accentColor = getIntent().getIntExtra("accentColor", 0xFF6200EE);

        // Apply background color to the main layout
        View mainLayout = findViewById(R.id.mainLayout);
        mainLayout.setBackgroundColor(bgColor);

        // Apply accent color to all buttons
        Button buttonChampaign = findViewById(R.id.buttonChampaign);
        Button buttonChicago = findViewById(R.id.buttonChicago);
        Button buttonLA = findViewById(R.id.buttonLA);
        Button buttonNew = findViewById(R.id.buttonAddLocation);
        Button logoutBtn = findViewById(R.id.buttonLogout);

        buttonChampaign.setBackgroundColor(accentColor);
        buttonChicago.setBackgroundColor(accentColor);
        buttonLA.setBackgroundColor(accentColor);
        buttonNew.setBackgroundColor(accentColor);
        logoutBtn.setBackgroundColor(accentColor);

        // Apply text color to all TextViews
        TextView tvTitle = findViewById(R.id.textView3);
        TextView tvLocations = findViewById(R.id.textView4);
        TextView tvChampaign = findViewById(R.id.textView10);
        TextView tvChicago = findViewById(R.id.textView12);
        TextView tvLA = findViewById(R.id.textView13);

        tvTitle.setTextColor(textColor);
        tvLocations.setTextColor(textColor);
        tvChampaign.setTextColor(textColor);
        tvChicago.setTextColor(textColor);
        tvLA.setTextColor(textColor);

        buttonChampaign.setOnClickListener(this);
        buttonChicago.setOnClickListener(this);
        buttonLA.setOnClickListener(this);
        buttonNew.setOnClickListener(this);

        // Show username in title bar
        String username = getIntent().getStringExtra("username");
        if (username != null) {
            setTitle("Team 418 - " + username);
        }

        // Logout: clear back stack and return to login screen
        logoutBtn.setOnClickListener(v -> {
            Intent intent = new Intent(this, LogInAuthActivity.class);
            intent.setFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP);
            startActivity(intent);
            finish();
        });
    }

    /**
     * Handles click events for the city detail buttons and the add-location
     * button. For city buttons, launches {@link DetailsActivity} with the
     * corresponding city name as an Intent extra. The add-location button
     * is a placeholder for future implementation.
     *
     * @param view the view that was clicked
     */
    @Override
    public void onClick(View view) {
        Intent intent;
        int id = view.getId();
        if (id == R.id.buttonChampaign) {
            intent = new Intent(this, DetailsActivity.class);
            intent.putExtra("city", "Champaign");
            startActivity(intent);
        } else if (id == R.id.buttonChicago) {
            intent = new Intent(this, DetailsActivity.class);
            intent.putExtra("city", "Chicago");
            startActivity(intent);
        } else if (id == R.id.buttonLA) {
            intent = new Intent(this, DetailsActivity.class);
            intent.putExtra("city", "Los Angeles");
            startActivity(intent);
        } else if (id == R.id.buttonAddLocation) {
            // Implement this action to add a new location to the list of locations
        }
    }
}
