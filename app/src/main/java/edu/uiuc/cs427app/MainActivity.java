package edu.uiuc.cs427app;

import android.content.Intent;
import android.os.Bundle;

import androidx.appcompat.app.AppCompatActivity;

import android.view.View;

import androidx.navigation.ui.AppBarConfiguration;

import edu.uiuc.cs427app.databinding.ActivityMainBinding;

import android.widget.Button;
import android.widget.TextView;

public class MainActivity extends AppCompatActivity implements View.OnClickListener {

    private AppBarConfiguration appBarConfiguration;
    private ActivityMainBinding binding;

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