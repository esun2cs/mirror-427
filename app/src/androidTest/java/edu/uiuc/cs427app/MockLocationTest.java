package edu.uiuc.cs427app;

import static androidx.test.espresso.Espresso.onView;
import static androidx.test.espresso.assertion.ViewAssertions.matches;
import static androidx.test.espresso.matcher.ViewMatchers.withId;
import static androidx.test.espresso.matcher.ViewMatchers.withText;

import android.content.Intent;

import androidx.test.core.app.ActivityScenario;
import androidx.test.ext.junit.runners.AndroidJUnit4;

import org.junit.Test;
import org.junit.runner.RunWith;

/**
 * Espresso tests for mocking location
 */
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
}
