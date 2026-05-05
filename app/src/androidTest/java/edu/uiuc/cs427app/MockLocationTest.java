package edu.uiuc.cs427app;

import static androidx.test.espresso.Espresso.onView;
import static androidx.test.espresso.assertion.ViewAssertions.matches;
import static androidx.test.espresso.matcher.ViewMatchers.withId;
import static androidx.test.espresso.matcher.ViewMatchers.withText;
import static org.hamcrest.Matchers.containsString;

import android.app.Activity;
import android.content.Context;
import android.location.Location;
import android.location.LocationManager;

import android.content.Intent;

import androidx.test.core.app.ActivityScenario;
import androidx.test.ext.junit.runners.AndroidJUnit4;
import androidx.test.core.app.ApplicationProvider;
import androidx.test.core.app.ActivityScenario;
import androidx.test.ext.junit.runners.AndroidJUnit4;

import org.junit.Test;
import org.junit.runner.RunWith;

/**
 * Espresso tests for mocking location
 */
@RunWith(AndroidJUnit4.class)
public class MockLocationTest {

    /**
     * Verifies that changing the input city (via Intent) updates the map display.
     * Launches the activity with different city values and asserts the UI reflects the correct city.
     */
    @Test
    public void testMockLocation_switchCity_updatesMap() throws InterruptedException {
        // Launch the map with Chicago as the location
        Intent intentA = new Intent(
                androidx.test.core.app.ApplicationProvider.getApplicationContext(), MapActivity.class
        );
        intentA.putExtra("city", "Chicago");
        ActivityScenario.launch(intentA);
        Thread.sleep(3000); // give geocoder and UI time to load

        // Check if UI shows Chicago
        onView(withId(R.id.mapTitle)).check(matches(withText("Map for Chicago")));

        // Switch location to Champaign
        Intent intentB = new Intent(
                androidx.test.core.app.ApplicationProvider.getApplicationContext(), MapActivity.class
        );
        intentB.putExtra("city", "Champaign");
        ActivityScenario.launch(intentB);
        Thread.sleep(3000);

        // Check if UI updates to Champaign
        onView(withId(R.id.mapTitle)).check(matches(withText("Map for Champaign")));
    }

    /**
     * Verifies that injecting mock latitude and longitude via Intent overrides
     * the default location behavior and updates the map display accordingly.
     * Launches the activity with mocked coordinates and asserts the UI reflects them.
     */
    @Test
    public void testMockLocation_usingInjectedCoordinates() throws InterruptedException {
        Intent intent = new Intent(ApplicationProvider.getApplicationContext(), MapActivity.class);
        intent.putExtra("city", "Chicago");
        intent.putExtra("mock_lat", 40.1164);
        intent.putExtra("mock_lon", -88.2434);

        ActivityScenario.launch(intent);
        Thread.sleep(3000);

        onView(withId(R.id.latLonText)).check(matches(withText(containsString("40.116"))));
    }

    /**
     * Verifies that mocking the device location using LocationManager updates the map display.
     * Injects a fake GPS location and asserts that the UI reflects the mocked coordinates.
     * Requires going to Settings -> Developer Options -> Select mock location app
     * CURRENTLY DYSFUNCTIONAL DUE TO PERMISSION ISSUES. java.lang.SecurityException: edu.uiuc.cs427app from uid 10234 not allowed to perform MOCK_LOCATION
     */
    @Test
    public void testMockLocation_usingLocationManager() throws Exception {
        Context context = ApplicationProvider.getApplicationContext();
        LocationManager locationManager = (LocationManager) context.getSystemService(Context.LOCATION_SERVICE);
        String provider = "mock_provider";

        // Add mock provider
        locationManager.addTestProvider(provider,
                false, false, false, false,
                true, true, true,
                android.location.Criteria.POWER_LOW, android.location.Criteria.ACCURACY_FINE
        );

        locationManager.setTestProviderEnabled(provider, true);

        // Inject Champaign location
        Location mockLocation = new Location(provider);
        mockLocation.setLatitude(40.1164);
        mockLocation.setLongitude(-88.2434);
        mockLocation.setAccuracy(1.0f);
        mockLocation.setTime(System.currentTimeMillis());
        mockLocation.setElapsedRealtimeNanos(System.nanoTime());

        locationManager.setTestProviderLocation(provider, mockLocation);

        // Launch the activity
        ActivityScenario.launch(MapActivity.class);
        Thread.sleep(3000);

        onView(withId(R.id.latLonText)).check(matches(withText(org.hamcrest.Matchers.containsString("40.116"))));
        onView(withId(R.id.mapTitle)).check(matches(withText("Map for Current Location")));

        locationManager.removeTestProvider(provider);
    }
}
