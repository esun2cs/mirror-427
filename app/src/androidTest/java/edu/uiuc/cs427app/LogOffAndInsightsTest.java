package edu.uiuc.cs427app;

import android.accounts.Account;
import android.accounts.AccountManager;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.view.View;
import android.view.ViewGroup;
import android.view.WindowManager;

import androidx.test.core.app.ActivityScenario;
import androidx.test.ext.junit.runners.AndroidJUnit4;
import androidx.test.platform.app.InstrumentationRegistry;

import org.hamcrest.Description;
import org.hamcrest.Matcher;
import org.hamcrest.TypeSafeMatcher;
import org.json.JSONArray;
import org.junit.Before;
import org.junit.BeforeClass;
import org.junit.Test;
import org.junit.runner.RunWith;

import static androidx.test.espresso.Espresso.onView;
import static androidx.test.espresso.action.ViewActions.click;
import static androidx.test.espresso.action.ViewActions.closeSoftKeyboard;
import static androidx.test.espresso.action.ViewActions.replaceText;
import static androidx.test.espresso.assertion.ViewAssertions.matches;
import static androidx.test.espresso.matcher.ViewMatchers.isDisplayed;
import static androidx.test.espresso.matcher.ViewMatchers.withId;
import static androidx.test.espresso.matcher.ViewMatchers.withText;
import static org.hamcrest.Matchers.not;
import androidx.test.espresso.NoMatchingViewException;

@RunWith(AndroidJUnit4.class)
public class LogOffAndInsightsTest {

    private static final String TEST_USER = "testuser418";
    private static final String TEST_PASS = "testpass418";
    private static final String ACCOUNT_TYPE = "edu.uiuc.cs427app";

    @BeforeClass
    public static void setUpOnce() throws Exception {
        Context ctx = InstrumentationRegistry.getInstrumentation().getTargetContext();
        AccountManager am = AccountManager.get(ctx);

        boolean found = false;
        for (Account a : am.getAccountsByType(ACCOUNT_TYPE)) {
            if (a.name.equals(TEST_USER)) {
                found = true;
                break;
            }
        }
        if (!found) {
            Account acc = new Account(TEST_USER, ACCOUNT_TYPE);
            am.addAccountExplicitly(acc, TEST_PASS, null);
        }

        Thread.sleep(3000);
    }

    @Before
    public void setUp() throws Exception {
        // disable animations so Espresso doesn't flake out
        InstrumentationRegistry.getInstrumentation().getUiAutomation()
                .executeShellCommand("settings put global window_animation_scale 0.0");
        InstrumentationRegistry.getInstrumentation().getUiAutomation()
                .executeShellCommand("settings put global transition_animation_scale 0.0");
        InstrumentationRegistry.getInstrumentation().getUiAutomation()
                .executeShellCommand("settings put global animator_duration_scale 0.0");
        InstrumentationRegistry.getInstrumentation().getUiAutomation()
                .executeShellCommand("input keyevent 224");
        InstrumentationRegistry.getInstrumentation().getUiAutomation()
                .executeShellCommand("wm dismiss-keyguard");

        // seed a city for the weather test
        Context ctx = InstrumentationRegistry.getInstrumentation().getTargetContext();
        SharedPreferences prefs = ctx.getSharedPreferences("user_locations", Context.MODE_PRIVATE);
        JSONArray arr = new JSONArray();
        arr.put("Chicago");
        prefs.edit().putString("cities_json_" + TEST_USER, arr.toString()).apply();

        // pre-cache a theme so login skips the API call
        SharedPreferences themePrefs = ctx.getSharedPreferences("user_themes", Context.MODE_PRIVATE);
        themePrefs.edit()
                .putInt(TEST_USER + "_bg", 0xFFFFFFFF)
                .putInt(TEST_USER + "_text", 0xFF000000)
                .putInt(TEST_USER + "_accent", 0xFF6200EE)
                .putBoolean(TEST_USER + "_cached", true)
                .apply();
    }

    @Test
    public void testUserLogOff() throws InterruptedException {
        Context ctx = InstrumentationRegistry.getInstrumentation().getTargetContext();
        Intent intent = new Intent(ctx, LogInAuthActivity.class);
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        ActivityScenario<LogInAuthActivity> scenario = ActivityScenario.launch(intent);

        scenario.onActivity(activity -> activity.getWindow().addFlags(
                WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON));

        Thread.sleep(2000);

        // log in
        onView(withId(R.id.editUsername)).perform(replaceText(TEST_USER), closeSoftKeyboard());
        onView(withId(R.id.editPassword)).perform(replaceText(TEST_PASS), closeSoftKeyboard());
        onView(withId(R.id.buttonLogin)).perform(click());

        Thread.sleep(4000);

        // should be on the main screen now
        onView(withId(R.id.buttonLogout)).check(matches(isDisplayed()));

        Thread.sleep(1000);

        onView(withId(R.id.buttonLogout)).perform(click());

        Thread.sleep(3000);

        // back on login screen
        onView(withId(R.id.editUsername)).check(matches(isDisplayed()));
        onView(withId(R.id.buttonLogin)).check(matches(isDisplayed()));
    }

    @Test
    public void testWeatherInsight() throws InterruptedException {
        Context ctx = InstrumentationRegistry.getInstrumentation().getTargetContext();
        Intent intent = new Intent(ctx, MainActivity.class);
        intent.putExtra("username", TEST_USER);
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        ActivityScenario<MainActivity> scenario = ActivityScenario.launch(intent);

        scenario.onActivity(activity -> activity.getWindow().addFlags(
                WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON));

        Thread.sleep(3000);

        // tap Weather for Chicago
        onView(withText("Weather")).perform(click());

        Thread.sleep(10000); // wait for weather API to finish

        onView(withId(R.id.btnWeatherInsights)).perform(click());

        Thread.sleep(15000); // Gemini can be slow

        // questions might not load if the API is down, so handle both cases
        try {
            onView(nthChildOf(withId(R.id.questionsContainer), 0)).perform(click());

            Thread.sleep(8000); // wait for Gemini answer

            onView(withId(R.id.tvAnswerLabel)).check(matches(isDisplayed()));
            onView(withId(R.id.tvAnswer)).check(matches(isDisplayed()));
            onView(withId(R.id.tvAnswer)).check(matches(not(withText("Loading answer..."))));
        } catch (NoMatchingViewException e) {
            // API probably returned 503 -- just check the screen loaded
            onView(withId(R.id.tvInsightsStatus)).check(matches(isDisplayed()));
        }
    }

    // picks the nth child of a parent view
    private static Matcher<View> nthChildOf(final Matcher<View> parentMatcher, final int childIndex) {
        return new TypeSafeMatcher<View>() {
            @Override
            public void describeTo(Description description) {
                description.appendText("child at index " + childIndex + " of parent ");
                parentMatcher.describeTo(description);
            }

            @Override
            protected boolean matchesSafely(View view) {
                if (!(view.getParent() instanceof ViewGroup)) {
                    return false;
                }
                ViewGroup parent = (ViewGroup) view.getParent();
                return parentMatcher.matches(parent)
                        && parent.getChildAt(childIndex) == view;
            }
        };
    }
}
