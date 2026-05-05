package edu.uiuc.cs427app;

import android.accounts.Account;
import android.accounts.AccountManager;
import android.content.Context;

import androidx.test.core.app.ActivityScenario;
import androidx.test.core.app.ApplicationProvider;
import androidx.test.espresso.Espresso;
import androidx.test.ext.junit.runners.AndroidJUnit4;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;

import static androidx.test.espresso.Espresso.onView;
import static androidx.test.espresso.action.ViewActions.click;
import static androidx.test.espresso.action.ViewActions.closeSoftKeyboard;
import static androidx.test.espresso.action.ViewActions.typeText;
import static androidx.test.espresso.assertion.ViewAssertions.matches;
import static androidx.test.espresso.matcher.ViewMatchers.isDisplayed;
import static androidx.test.espresso.matcher.ViewMatchers.withId;
import static org.junit.Assert.assertTrue;

@RunWith(AndroidJUnit4.class)
public class LLMAuthInstrumentedTest {

    private static final String ACCOUNT_TYPE = "edu.uiuc.cs427app";
    private static final String TEST_USER_SIGNUP = "test_signup_user";
    private static final String TEST_USER_LOGIN = "test_login_user";
    private static final String TEST_PASS = "password123";
    private static final String TEST_THEME = "modern dark";

    private AccountManager accountManager;

    @Before
    public void setUp() {
        Context context = ApplicationProvider.getApplicationContext();
        accountManager = AccountManager.get(context);
        cleanupTestAccounts();

        // cache theme so signup doesn't hang waiting on Gemini
        context.getSharedPreferences("user_themes", Context.MODE_PRIVATE)
                .edit()
                .putInt(TEST_USER_SIGNUP.toLowerCase() + "_bg", 0xFFFFFFFF)
                .putInt(TEST_USER_SIGNUP.toLowerCase() + "_text", 0xFF000000)
                .putInt(TEST_USER_SIGNUP.toLowerCase() + "_accent", 0xFF6200EE)
                .putBoolean(TEST_USER_SIGNUP.toLowerCase() + "_cached", true)
                .apply();
    }

    @After
    public void tearDown() {
        cleanupTestAccounts();
    }

    private void cleanupTestAccounts() {
        Account[] accounts = accountManager.getAccountsByType(ACCOUNT_TYPE);
        for (Account account : accounts) {
            if (account.name.equals(TEST_USER_SIGNUP) || account.name.equals(TEST_USER_LOGIN)) {
                accountManager.removeAccountExplicitly(account);
            }
        }
    }

    @Test
    public void testSignup() throws InterruptedException {
        ActivityScenario.launch(LogInAuthActivity.class);

        onView(withId(R.id.editUsername)).perform(typeText(TEST_USER_SIGNUP), closeSoftKeyboard());
        Thread.sleep(500);
        onView(withId(R.id.editPassword)).perform(typeText(TEST_PASS), closeSoftKeyboard());
        Thread.sleep(500);
        onView(withId(R.id.editThemeDescription)).perform(typeText(TEST_THEME), closeSoftKeyboard());
        Thread.sleep(500);

        onView(withId(R.id.buttonSignup)).perform(click());
        Thread.sleep(2000); // Wait for theme generation and navigation

        // Assert account created in AccountManager
        Account[] accounts = accountManager.getAccountsByType(ACCOUNT_TYPE);
        boolean found = false;
        for (Account acc : accounts) {
            if (acc.name.equals(TEST_USER_SIGNUP)) {
                found = true;
                break;
            }
        }
        assertTrue("Account should be present in AccountManager", found);

        // Assert navigation to MainActivity
        onView(withId(R.id.buttonAddLocation)).check(matches(isDisplayed()));
    }

    @Test
    public void testLogin() throws InterruptedException {
        // Pre-create account
        Account testAccount = new Account(TEST_USER_LOGIN, ACCOUNT_TYPE);
        accountManager.addAccountExplicitly(testAccount, TEST_PASS, null);

        Context context = ApplicationProvider.getApplicationContext();
        context.getSharedPreferences("user_themes", Context.MODE_PRIVATE)
                .edit()
                .putInt(TEST_USER_LOGIN.toLowerCase() + "_bg", 0xFFFFFFFF)
                .putInt(TEST_USER_LOGIN.toLowerCase() + "_text", 0xFF000000)
                .putInt(TEST_USER_LOGIN.toLowerCase() + "_accent", 0xFF6200EE)
                .putBoolean(TEST_USER_LOGIN.toLowerCase() + "_cached", true)
                .apply();

        ActivityScenario.launch(LogInAuthActivity.class);

        onView(withId(R.id.editUsername)).perform(typeText(TEST_USER_LOGIN), closeSoftKeyboard());
        Thread.sleep(500);
        onView(withId(R.id.editPassword)).perform(typeText(TEST_PASS), closeSoftKeyboard());
        Thread.sleep(500);

        onView(withId(R.id.buttonLogin)).perform(click());
        Thread.sleep(2000); // Wait for processing

        // Assert navigation to MainActivity
        onView(withId(R.id.buttonAddLocation)).check(matches(isDisplayed()));
    }
}