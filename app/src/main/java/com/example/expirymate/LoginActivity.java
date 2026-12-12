package com.example.expirymate;

import android.content.Intent;
import android.os.Bundle;
import android.util.Patterns;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.google.android.material.button.MaterialButton;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;

import java.util.Locale;

/**
 * Screen 3: Login Screen
 * Accepts user credentials, performs input validation, and navigates to the
 * role-appropriate dashboard activity upon successful authentication.
 */
public class LoginActivity extends AppCompatActivity {

    private TextView tvRoleBadge;
    private TextInputLayout tilEmail;
    private TextInputLayout tilPassword;
    private TextInputEditText etEmail;
    private TextInputEditText etPassword;
    private MaterialButton btnLogin;

    private String userRole = RoleSelectionActivity.ROLE_CUSTOMER;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_login);

        // Get selected user role from Intent
        if (getIntent() != null && getIntent().hasExtra(RoleSelectionActivity.EXTRA_USER_ROLE)) {
            String roleExtra = getIntent().getStringExtra(RoleSelectionActivity.EXTRA_USER_ROLE);
            if (roleExtra != null && !roleExtra.isEmpty()) {
                userRole = roleExtra;
            }
        }

        // Initialize UI elements
        tvRoleBadge = findViewById(R.id.tvRoleBadge);
        tilEmail = findViewById(R.id.tilEmail);
        tilPassword = findViewById(R.id.tilPassword);
        etEmail = findViewById(R.id.etEmail);
        etPassword = findViewById(R.id.etPassword);
        btnLogin = findViewById(R.id.btnLogin);
        TextView tvRegisterLink = findViewById(R.id.tvRegisterLink);

        // Display current role badge
        updateRoleBadge();

        // Login Button Click Handler
        btnLogin.setOnClickListener(v -> attemptLogin());

        // Navigation to Register Screen
        tvRegisterLink.setOnClickListener(v -> {
            Intent intent = new Intent(LoginActivity.this, RegisterActivity.class);
            intent.putExtra(RoleSelectionActivity.EXTRA_USER_ROLE, userRole);
            startActivity(intent);
        });
    }

    private void updateRoleBadge() {
        String roleCapitalized = userRole.substring(0, 1).toUpperCase(Locale.US) + userRole.substring(1);
        String badgeText = getString(R.string.role_badge_prefix) + roleCapitalized;
        tvRoleBadge.setText(badgeText);
    }

    private void attemptLogin() {
        tilEmail.setError(null);
        tilPassword.setError(null);

        String email = etEmail.getText() != null ? etEmail.getText().toString().trim() : "";
        String password = etPassword.getText() != null ? etPassword.getText().toString().trim() : "";

        boolean valid = true;

        if (email.isEmpty()) {
            tilEmail.setError(getString(R.string.err_empty_email));
            valid = false;
        } else if (!Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
            tilEmail.setError(getString(R.string.err_invalid_email));
            valid = false;
        }

        if (password.isEmpty()) {
            tilPassword.setError(getString(R.string.err_empty_password));
            valid = false;
        }

        if (!valid) {
            return;
        }

        performAuthentication(email, password);
    }

    private void performAuthentication(String email, String password) {
        String welcomeMsg = "Logged in successfully as " + userRole + " (" + email + ")";
        Toast.makeText(this, welcomeMsg, Toast.LENGTH_SHORT).show();

        Intent dashboardIntent;
        if (RoleSelectionActivity.ROLE_SHOPKEEPER.equals(userRole)) {
            dashboardIntent = new Intent(LoginActivity.this, ShopkeeperDashboardActivity.class);
            dashboardIntent.putExtra(ShopkeeperDashboardActivity.EXTRA_SHOPKEEPER_ID, email);
        } else {
            dashboardIntent = new Intent(LoginActivity.this, CustomerDashboardActivity.class);
            dashboardIntent.putExtra("USER_ID", email);
        }

        String customerUid = "cust_" + Math.abs(email.toLowerCase(Locale.US).trim().hashCode());

        dashboardIntent.putExtra(RoleSelectionActivity.EXTRA_USER_ROLE, userRole);
        dashboardIntent.putExtra("EXTRA_CUSTOMER_ID", customerUid);
        dashboardIntent.putExtra("EXTRA_CUSTOMER_NAME", email.contains("@") ? email.split("@")[0] : email);
        dashboardIntent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        startActivity(dashboardIntent);
        finish();
    }
}
