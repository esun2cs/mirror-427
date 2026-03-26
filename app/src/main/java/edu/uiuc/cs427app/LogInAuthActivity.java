package edu.uiuc.cs427app;

import android.accounts.Account;
import android.accounts.AccountManager;
import android.content.Intent;
import android.os.Bundle;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.Spinner;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

/**
 * Authentication screen that handles user sign-in and sign-up.
 * This is the launcher activity — the first screen users see when
 * opening the app. It uses the Android {@link AccountManager} to
 * store and verify user credentials, and provides a layout-selection
 * spinner for basic UI customization.
 */
public class LogInAuthActivity extends AppCompatActivity {

    /** Input field for the username. */
    private EditText usernameInput;

    /** Input field for the password. */
    private EditText passwordInput;

    /** System AccountManager used to store and verify user accounts. */
    private AccountManager accountManager;

    /** Account type identifier registered with the Android AccountManager. */
    private static final String ACCOUNT_TYPE = "edu.uiuc.cs427app";

    /**
     * Initializes the login screen. Wires up the username and password
     * input fields, login and signup buttons, and the layout-selection
     * spinner with its adapter.
     *
     * @param savedInstanceState the saved instance state bundle, or null
     */
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_log_in_authentication);

        usernameInput = findViewById(R.id.editUsername);
        passwordInput = findViewById(R.id.editPassword);

        accountManager = AccountManager.get(this);

        Button loginBtn = findViewById(R.id.buttonLogin);
        Button signupBtn = findViewById(R.id.buttonSignup);

        loginBtn.setOnClickListener(v -> login());
        signupBtn.setOnClickListener(v -> signup());

        // Spinner ??
        Spinner spinner = findViewById(R.id.spinnerLayout);

        String[] layouts = {"Default", "Dark", "Large Text"};

        ArrayAdapter<String> adapter = new ArrayAdapter<>(
                this,
                android.R.layout.simple_spinner_dropdown_item,
                layouts
        );

        spinner.setAdapter(adapter);
    }

    /**
     * Authenticates an existing user. Retrieves all accounts of this app's
     * type from the {@link AccountManager}, checks if the entered username
     * and password match a stored account, and navigates to
     * {@link MainActivity} on success. Shows a toast on failure.
     */
    private void login() {
        String username = usernameInput.getText().toString();
        String password = passwordInput.getText().toString();

        Account[] accounts = accountManager.getAccountsByType(ACCOUNT_TYPE);

        if (username.isEmpty() || password.isEmpty()) {
            Toast.makeText(this, "Enter username and password", Toast.LENGTH_SHORT).show();
            return;
        }

        for (Account acc : accounts) {
            if (acc.name.equals(username)) {
                String storedPassword = accountManager.getPassword(acc);
                if (storedPassword != null && storedPassword.equals(password)) {
                    goToMain(username);
                    return;
                }
            }
        }

        Toast.makeText(this, "Invalid credentials", Toast.LENGTH_SHORT).show();
    }

    /**
     * Registers a new user. Creates an {@link Account} with the entered
     * username and password via {@link AccountManager#addAccountExplicitly}.
     * On success, shows a confirmation toast and navigates to
     * {@link MainActivity}. On failure (e.g., duplicate username), shows
     * an error toast.
     */
    private void signup() {
        String username = usernameInput.getText().toString().trim();
        String password = passwordInput.getText().toString().trim();

        // check if username or password are empty
        if (username.isEmpty() || password.isEmpty()) {
            Toast.makeText(this, "Username and password cannot be empty", Toast.LENGTH_SHORT).show();
            return;
        }

        Account account = new Account(username, ACCOUNT_TYPE);
        boolean success = accountManager.addAccountExplicitly(account, password, null);

        if (success) {
            Toast.makeText(this, "Account created", Toast.LENGTH_SHORT).show();
            goToMain(username);
        } else {
            Toast.makeText(this, "User already exists", Toast.LENGTH_SHORT).show();
        }
    }

    /**
     * Navigates to {@link MainActivity}, passing the authenticated username
     * as an Intent extra. Finishes this activity so the user cannot
     * navigate back to the login screen with the back button.
     *
     * @param username the authenticated user's name
     */
    private void goToMain(String username) {
        Intent intent = new Intent(this, MainActivity.class);
        intent.putExtra("username", username);
        startActivity(intent);
        finish();
    }

}