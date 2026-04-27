package edu.uiuc.cs427app;

import static androidx.test.espresso.Espresso.onView;
import static androidx.test.espresso.action.ViewActions.click;
import static androidx.test.espresso.action.ViewActions.closeSoftKeyboard;
import static androidx.test.espresso.action.ViewActions.replaceText;
import static androidx.test.espresso.assertion.ViewAssertions.doesNotExist;
import static androidx.test.espresso.assertion.ViewAssertions.matches;
import static androidx.test.espresso.matcher.ViewMatchers.isDisplayed;
import static androidx.test.espresso.matcher.ViewMatchers.withHint;
import static androidx.test.espresso.matcher.ViewMatchers.withId;
import static androidx.test.espresso.matcher.ViewMatchers.withText;

import android.content.Context;
import android.content.Intent;

import androidx.test.core.app.ActivityScenario;
import androidx.test.core.app.ApplicationProvider;
import androidx.test.ext.junit.runners.AndroidJUnit4;

import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;

/**
 * Espresso tests for adding/removing cities from the main list.
 * These tests use MainActivity's test-mode flag to bypass network validation.
 */
@RunWith(AndroidJUnit4.class)
public class CityListInstrumentedTest {

    private static final String TEST_USER = "test_user_citylist";

    @Before
    public void clearUserLocations() {
        Context ctx = ApplicationProvider.getApplicationContext();
        ctx.getSharedPreferences("user_locations", Context.MODE_PRIVATE).edit().clear().commit();
    }

    private ActivityScenario<MainActivity> launchMain() {
        Context ctx = ApplicationProvider.getApplicationContext();
        Intent intent = new Intent(ctx, MainActivity.class);
        intent.putExtra("username", TEST_USER);
        intent.putExtra("bgColor", 0xFFFFFFFF);
        intent.putExtra("textColor", 0xFF000000);
        intent.putExtra("accentColor", 0xFF6200EE);
        intent.putExtra("testModeSkipValidation", true);
        return ActivityScenario.launch(intent);
    }

    @Test
    public void testAddNewCity() {
        try (ActivityScenario<MainActivity> scenario = launchMain()) {
            onView(withId(R.id.buttonAddLocation)).perform(click());
            onView(withHint("City name (e.g., Champaign)"))
                    .perform(replaceText("Chicago"), closeSoftKeyboard());
            onView(withText("Add")).perform(click());

            onView(withText("Chicago")).check(matches(isDisplayed()));
        }
    }

    @Test
    public void testRemoveCity() {
        try (ActivityScenario<MainActivity> scenario = launchMain()) {
            // Add city first
            onView(withId(R.id.buttonAddLocation)).perform(click());
            onView(withHint("City name (e.g., Champaign)"))
                    .perform(replaceText("Chicago"), closeSoftKeyboard());
            onView(withText("Add")).perform(click());
            onView(withText("Chicago")).check(matches(isDisplayed()));

            // Remove city
            onView(withText("Remove City")).perform(click());
            onView(withText("Yes, remove")).perform(click());

            onView(withText("Chicago")).check(doesNotExist());
        }
    }
}

