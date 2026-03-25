package edu.uiuc.cs427app;

import android.os.Bundle;

//import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
//import androidx.core.graphics.Insets;
//import androidx.core.view.ViewCompat;
//import androidx.core.view.WindowInsetsCompat;

import android.accounts.Account;
import android.accounts.AccountManager;
import android.content.Intent;
//import android.os.Bundle;
//import android.view.View;
import android.widget.*;

public class LogInAuthActivity extends AppCompatActivity {

    private EditText usernameInput, passwordInput;
    private AccountManager accountManager;
    private static final String ACCOUNT_TYPE = "edu.uiuc.cs427app";

//    @Override
//    protected void onCreate(Bundle savedInstanceState) {
//        super.onCreate(savedInstanceState);
//        EdgeToEdge.enable(this);
//        setContentView(R.layout.activity_log_in_authentication);
//        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
//            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
//            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
//            return insets;
//        });
//    }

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

    // Existing user login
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

    // New user registration
    private void signup() {
        String username = usernameInput.getText().toString().trim();
        String password = passwordInput.getText().toString().trim();

        // check if username ro password are empty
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

    // Navigate to MainActivity
    private void goToMain(String username) {
        Intent intent = new Intent(this, MainActivity.class);
        intent.putExtra("username", username);
        startActivity(intent);
        finish();
    }

}