package edu.uiuc.cs427app;

import static androidx.test.espresso.Espresso.onView;
import static androidx.test.espresso.action.ViewActions.click;
import static androidx.test.espresso.assertion.ViewAssertions.matches;
import static androidx.test.espresso.matcher.ViewMatchers.isDisplayed;
import static androidx.test.espresso.matcher.ViewMatchers.withId;
import static androidx.test.espresso.matcher.ViewMatchers.withText;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;

import android.content.Intent;

import androidx.test.core.app.ActivityScenario;
import androidx.test.ext.junit.runners.AndroidJUnit4;
import androidx.test.core.app.ApplicationProvider;

import org.junit.Test;
import org.junit.runner.RunWith;

/**
 * Instrumented tests for WeatherActivity.
 * Verifies that weather information is correctly displayed for two cities.
 */
@RunWith(AndroidJUnit4.class)
public class WeatherActivityTest {

    /**
     * Launches WeatherActivity for Champaign and asserts that
     * weather information labels are displayed and populated.
     */
    @Test
    public void testWeatherCityOne() throws InterruptedException {
        Intent intent = new Intent(ApplicationProvider.getApplicationContext(), WeatherActivity.class);
        intent.putExtra("city", "Champaign");

        try (ActivityScenario<WeatherActivity> scenario = ActivityScenario.launch(intent)) {
            // Check city label contains the correct city name
            onView(withId(R.id.tvCity))
                    .check(matches(withText(containsString("Champaign"))));

            // Check date/time label is displayed
            onView(withId(R.id.tvDateTime))
                    .check(matches(isDisplayed()));

            // Wait for weather data to load
            Thread.sleep(8000);

            // Assert weather fields are populated
            onView(withId(R.id.tvTemperature))
                    .check(matches(not(withText(containsString("loading")))));
            onView(withId(R.id.tvWeather))
                    .check(matches(not(withText(containsString("loading")))));
            onView(withId(R.id.tvHumidity))
                    .check(matches(not(withText(containsString("loading")))));
            onView(withId(R.id.tvWind))
                    .check(matches(not(withText(containsString("loading")))));

            // Assert the Weather Insights button is visible
            onView(withId(R.id.btnWeatherInsights))
                    .check(matches(isDisplayed()));
        }
    }

    /**
     * Launches WeatherActivity for Chicago and asserts that
     * weather information labels are displayed and populated.
     */
    @Test
    public void testWeatherCityTwo() throws InterruptedException {
        Intent intent = new Intent(ApplicationProvider.getApplicationContext(), WeatherActivity.class);
        intent.putExtra("city", "Chicago");

        try (ActivityScenario<WeatherActivity> scenario = ActivityScenario.launch(intent)) {
            // Check city label contains the correct city name
            onView(withId(R.id.tvCity))
                    .check(matches(withText(containsString("Chicago"))));

            // Check date/time label is displayed
            onView(withId(R.id.tvDateTime))
                    .check(matches(isDisplayed()));

            // Wait for weather data to load
            Thread.sleep(8000);

            // Assert weather fields are populated
            onView(withId(R.id.tvTemperature))
                    .check(matches(not(withText(containsString("loading")))));
            onView(withId(R.id.tvWeather))
                    .check(matches(not(withText(containsString("loading")))));
            onView(withId(R.id.tvHumidity))
                    .check(matches(not(withText(containsString("loading")))));
            onView(withId(R.id.tvWind))
                    .check(matches(not(withText(containsString("loading")))));

            // Assert the Weather Insights button is visible
            onView(withId(R.id.btnWeatherInsights))
                    .check(matches(isDisplayed()));
        }
    }
}