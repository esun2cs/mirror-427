package edu.uiuc.cs427app;

import static androidx.test.espresso.Espresso.onView;
import static androidx.test.espresso.action.ViewActions.click;
import static androidx.test.espresso.assertion.ViewAssertions.matches;
import static androidx.test.espresso.matcher.ViewMatchers.withId;
import static androidx.test.espresso.matcher.ViewMatchers.withText;

import android.content.Intent;

import androidx.test.core.app.ActivityScenario;
import androidx.test.core.app.ApplicationProvider;
import androidx.test.ext.junit.runners.AndroidJUnit4;

import org.junit.Test;
import org.junit.runner.RunWith;

@RunWith(AndroidJUnit4.class)
public class MapLocationInstrumentedTest {

    @Test
    public void testLocationCityOne() throws InterruptedException {
        Intent intent = new Intent(
                ApplicationProvider.getApplicationContext(),
                DetailsActivity.class
        );
        intent.putExtra("city", "Chicago");

        try (ActivityScenario<DetailsActivity> scenario = ActivityScenario.launch(intent)) {
            Thread.sleep(1000);

            onView(withId(R.id.mapButton)).perform(click());

            Thread.sleep(2000);

            onView(withId(R.id.mapTitle))
                    .check(matches(withText("Map for Chicago")));
        }
    }

    @Test
    public void testLocationCityTwo() throws InterruptedException {
        Intent intent = new Intent(
                ApplicationProvider.getApplicationContext(),
                DetailsActivity.class
        );
        intent.putExtra("city", "Champaign");

        try (ActivityScenario<DetailsActivity> scenario = ActivityScenario.launch(intent)) {
            Thread.sleep(1000);

            onView(withId(R.id.mapButton)).perform(click());

            Thread.sleep(2000);

            onView(withId(R.id.mapTitle))
                    .check(matches(withText("Map for Champaign")));
        }
    }
}