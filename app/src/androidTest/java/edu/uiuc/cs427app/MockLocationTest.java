package edu.uiuc.cs427app;

import static androidx.test.espresso.Espresso.onView;
import static androidx.test.espresso.assertion.ViewAssertions.matches;
import static androidx.test.espresso.matcher.ViewMatchers.withId;
import static androidx.test.espresso.matcher.ViewMatchers.withText;
import static org.hamcrest.Matchers.containsString;

import android.content.Context;
import android.content.Intent;
import android.location.Criteria;
import android.location.Location;
import android.location.LocationManager;

import androidx.test.core.app.ActivityScenario;
import androidx.test.core.app.ApplicationProvider;
import androidx.test.ext.junit.runners.AndroidJUnit4;
import androidx.test.platform.app.InstrumentationRegistry;

import org.junit.After;
import org.junit.Test;
import org.junit.runner.RunWith;

/** Tests for mocking location in MapActivity */
@RunWith(AndroidJUnit4.class)
public class MockLocationTest {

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

    @Test
    public void testMockLocation_usingLocationManager() throws Exception {
        // grant mock location + fine location permissions
        InstrumentationRegistry.getInstrumentation().getUiAutomation()
                .executeShellCommand("appops set edu.uiuc.cs427app android:mock_location allow");
        Thread.sleep(1000);
        InstrumentationRegistry.getInstrumentation().getUiAutomation()
                .executeShellCommand("pm grant edu.uiuc.cs427app android.permission.ACCESS_FINE_LOCATION");
        Thread.sleep(500);

        Context context = ApplicationProvider.getApplicationContext();

        // clear cached city coords so the mock location actually gets used
        context.getSharedPreferences("map_cache", Context.MODE_PRIVATE).edit().clear().apply();
        LocationManager locationManager =
                (LocationManager) context.getSystemService(Context.LOCATION_SERVICE);
        String provider = LocationManager.GPS_PROVIDER;

        // set up test provider for GPS
        locationManager.addTestProvider(provider,
                false, false, false, false,
                true, true, true,
                Criteria.POWER_LOW, Criteria.ACCURACY_FINE);
        locationManager.setTestProviderEnabled(provider, true);

        // push a fake Champaign fix
        Location mockLocation = new Location(provider);
        mockLocation.setLatitude(40.1164);
        mockLocation.setLongitude(-88.2434);
        mockLocation.setAccuracy(1.0f);
        mockLocation.setTime(System.currentTimeMillis());
        mockLocation.setElapsedRealtimeNanos(System.nanoTime());
        locationManager.setTestProviderLocation(provider, mockLocation);

        Thread.sleep(500);

        // launch map — should pick up the mocked GPS location
        Intent intent = new Intent(context, MapActivity.class);
        intent.putExtra("city", "Chicago"); // original city is Chicago
        ActivityScenario.launch(intent);
        Thread.sleep(4000);

        // should show Champaign coords, not Chicago
        onView(withId(R.id.latLonText)).check(matches(withText(containsString("40.116"))));
    }

    @After
    public void cleanupMockProvider() {
        try {
            Context context = ApplicationProvider.getApplicationContext();
            LocationManager lm =
                    (LocationManager) context.getSystemService(Context.LOCATION_SERVICE);
            lm.removeTestProvider(LocationManager.GPS_PROVIDER);
        } catch (Exception ignored) {
            // provider might not exist if test didn't get that far
        }
    }
}
