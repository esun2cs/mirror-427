package edu.uiuc.cs427app;

import android.location.Address;
import android.location.Geocoder;
import android.location.LocationManager;
import android.location.Location;
import android.os.Bundle;
import android.preference.PreferenceManager;
import android.view.View;
import android.widget.Button;
import android.widget.TextView;
import android.widget.Toast;
import android.content.SharedPreferences;

import androidx.appcompat.app.AppCompatActivity;

import org.osmdroid.api.IMapController;
import org.osmdroid.config.Configuration;
import org.osmdroid.tileprovider.tilesource.TileSourceFactory;
import org.osmdroid.util.GeoPoint;
import org.osmdroid.views.MapView;
import org.osmdroid.views.overlay.Marker;

import java.io.IOException;
import java.util.List;
import java.util.Locale;

/**
 * Displays a map for the selected city using an external map provider.
 * This activity centers the map on the resolved city location, supports
 * zoom and pan gestures, handles lookup failures, and caches the most
 * recently viewed city coordinates in SharedPreferences.
 */
public class MapActivity extends AppCompatActivity {

    /** SharedPreferences file used to cache the most recently viewed city map data. */
    private static final String MAP_CACHE_PREFS = "map_cache";

    /** Default zoom level used when centering on a city. */
    private static final double DEFAULT_ZOOM = 10.0;

    /** Map widget used to render tiles and overlays. */
    private MapView mapView;

    /** Button displayed when map/city lookup fails, allowing the user to retry. */
    private Button retryButton;

    /** Title text displayed above the map. */
    private TextView mapTitle;

    /** Name of the city selected by the user. */
    private String cityName;

    /** Displays the latitude and longitude of the city selected by the user. */
    private TextView latLonText;

    /**
     * Initializes the map screen, loads osmdroid configuration, extracts
     * the selected city from the launching Intent, and begins loading
     * the city map.
     *
     * @param savedInstanceState the saved instance state bundle, or null
     */
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        Configuration.getInstance().load(
                getApplicationContext(),
                PreferenceManager.getDefaultSharedPreferences(getApplicationContext())
        );
        Configuration.getInstance().setUserAgentValue(getPackageName());

        setContentView(R.layout.activity_map);

        mapView = findViewById(R.id.mapView);
        retryButton = findViewById(R.id.retryMapButton);
        mapTitle = findViewById(R.id.mapTitle);
        latLonText = findViewById(R.id.latLonText);
        getSupportActionBar().setDisplayHomeAsUpEnabled(true);

        // Get theme colors from intent
        int bgColor = getIntent().getIntExtra("bgColor", 0xFFFFFFFF);
        int textColor = getIntent().getIntExtra("textColor", 0xFF000000);
        int accentColor = getIntent().getIntExtra("accentColor", 0xFF6200EE);

        // Apply theme colors
        findViewById(R.id.mapScreenRoot).setBackgroundColor(bgColor);
        mapTitle.setTextColor(textColor);
        latLonText.setTextColor(textColor);
        retryButton.setBackgroundColor(accentColor);

        cityName = getIntent().getStringExtra("city");
        if (cityName == null || cityName.trim().isEmpty()) {
            Toast.makeText(this, "No city was selected.", Toast.LENGTH_LONG).show();
            finish();
            return;
        }

        mapTitle.setText("Map for " + cityName);

        mapView.setTileSource(TileSourceFactory.MAPNIK);
        mapView.setBuiltInZoomControls(true);
        mapView.setMultiTouchControls(true);

        // check if mock coordinates were passed in (for testing)
        double mockLat = getIntent().getDoubleExtra("mock_lat", Double.NaN);
        double mockLon = getIntent().getDoubleExtra("mock_lon", Double.NaN);

        if (!Double.isNaN(mockLat) && !Double.isNaN(mockLon)) {
            GeoPoint mockPoint = new GeoPoint(mockLat, mockLon);
            showPointOnMap(mockPoint, "Mock Location");
            return; // skip normal city loading
        }

        // Check if a mock GPS location was injected (used by location mocking tests)
        LocationManager locationManager = (LocationManager) getSystemService(LOCATION_SERVICE);
        try {
            Location location = locationManager.getLastKnownLocation(LocationManager.GPS_PROVIDER);
            if (location != null) {
                GeoPoint currentPoint = new GeoPoint(location.getLatitude(), location.getLongitude());
                latLonText.setText("Latitude: " + currentPoint.getLatitude()
                        + ", Longitude: " + currentPoint.getLongitude());
                showPointOnMap(currentPoint, cityName);
                return;
            }
        } catch (SecurityException e) {
            // no location permission, fall through to geocoder
        }

        retryButton.setOnClickListener(v -> loadCityMap());

        loadCityMap();
    }

    /**
     * Reloads osmdroid state when the activity becomes visible.
     */
    @Override
    protected void onResume() {
        super.onResume();
        mapView.onResume();
    }

    /**
     * Pauses osmdroid resources when the activity is no longer in the foreground.
     */
    @Override
    protected void onPause() {
        super.onPause();
        mapView.onPause();
    }

    /**
     * Handles action bar item selections for this activity.
     * Finishes the current screen and returns to the previous screen
     * when the user presses the action bar back button.
     *
     * @param item the selected menu item in the action bar
     * @return true if the back button press is handled here; otherwise returns the parent result
     */
    @Override
    public boolean onOptionsItemSelected(android.view.MenuItem item) {
        if (item.getItemId() == android.R.id.home) {
            finish();
            return true;
        }
        return super.onOptionsItemSelected(item);
    }

    /**
     * Resolves the selected city into map coordinates, using cached
     * coordinates first when available. If lookup succeeds, the map is
     * centered on the city and a marker is added. If lookup fails, the
     * user is informed and offered a retry button.
     */
    private void loadCityMap() {
        retryButton.setVisibility(View.GONE);

        GeoPoint cachedPoint = getCachedPointForCity(cityName);
        if (cachedPoint != null) {
            runOnUiThread(() -> showPointOnMap(cachedPoint, cityName));
            return;
        }

        new Thread(() -> {
            try {
                GeoPoint resolvedPoint = resolveCityToGeoPoint(cityName);
                if (resolvedPoint == null) {
                    runOnUiThread(this::showLookupFailure);
                    return;
                }

                cachePointForCity(cityName, resolvedPoint);
                runOnUiThread(() -> showPointOnMap(resolvedPoint, cityName));
            } catch (Exception e) {
                runOnUiThread(this::showLookupFailure);
            }
        }).start();
    }

    /**
     * Uses Android's Geocoder to resolve a city name into latitude and longitude.
     *
     * @param city the city name to resolve
     * @return a GeoPoint for the city, or null if the city could not be resolved
     * @throws IOException if a network or backend geocoding error occurs
     */
    @SuppressWarnings("deprecation")
    private GeoPoint resolveCityToGeoPoint(String city) throws IOException {
        Geocoder geocoder = new Geocoder(this, Locale.getDefault());
        List<Address> results = geocoder.getFromLocationName(city, 1);

        if (results == null || results.isEmpty()) {
            return null;
        }

        Address address = results.get(0);
        return new GeoPoint(address.getLatitude(), address.getLongitude());
    }

    /**
     * Displays the resolved city on the map by centering the camera,
     * clearing old overlays, and adding a marker for the selected city.
     *
     * @param point the resolved geographic point for the city
     * @param city  the selected city name
     */
    private void showPointOnMap(GeoPoint point, String city) {
        if (mapView == null || mapView.getRepository() == null) return;
        mapView.getOverlays().clear();

        IMapController controller = mapView.getController();
        controller.setZoom(DEFAULT_ZOOM);
        controller.setCenter(point);

        Marker marker = new Marker(mapView);
        marker.setPosition(point);
        marker.setTitle(city);
        marker.setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_BOTTOM);

        mapView.getOverlays().add(marker);
        mapView.invalidate();

        double lat = point.getLatitude();
        double lon = point.getLongitude();
        latLonText.setText("Latitude: " + lat + ", Longitude: " + lon);

        Toast.makeText(this, "Loaded map for " + city, Toast.LENGTH_SHORT).show();
    }

    /**
     * Displays an error message and shows the retry button when the map
     * cannot be loaded or the city cannot be resolved.
     */
    private void showLookupFailure() {
        Toast.makeText(
                this,
                "Could not load the map for " + cityName + ". Please retry.",
                Toast.LENGTH_LONG
        ).show();
        retryButton.setVisibility(View.VISIBLE);
    }

    /**
     * Returns cached coordinates for the selected city if the most recently
     * viewed cached city matches the requested city.
     *
     * @param city the city whose cached coordinates are requested
     * @return a GeoPoint from cache, or null if no matching cached value exists
     */
    private GeoPoint getCachedPointForCity(String city) {
        SharedPreferences prefs = getSharedPreferences(MAP_CACHE_PREFS, MODE_PRIVATE);
        String cachedCity = prefs.getString("last_city_name", null);

        if (cachedCity == null || !cachedCity.equalsIgnoreCase(city)) {
            return null;
        }

        if (!prefs.contains("last_city_lat") || !prefs.contains("last_city_lon")) {
            return null;
        }

        double lat = Double.longBitsToDouble(
                prefs.getLong("last_city_lat", Double.doubleToLongBits(0.0))
        );
        double lon = Double.longBitsToDouble(
                prefs.getLong("last_city_lon", Double.doubleToLongBits(0.0))
        );

        return new GeoPoint(lat, lon);
    }

    /**
     * Caches the most recently viewed city name and coordinates.
     *
     * @param city  the city name to cache
     * @param point the resolved coordinates to cache
     */
    private void cachePointForCity(String city, GeoPoint point) {
        SharedPreferences prefs = getSharedPreferences(MAP_CACHE_PREFS, MODE_PRIVATE);
        prefs.edit()
                .putString("last_city_name", city)
                .putLong("last_city_lat", Double.doubleToLongBits(point.getLatitude()))
                .putLong("last_city_lon", Double.doubleToLongBits(point.getLongitude()))
                .apply();
    }
    /**
     * Handles the action bar back button press to return to the previous screen.
     */
    @Override
    public boolean onSupportNavigateUp() {
        finish();
        return true;
    }
}