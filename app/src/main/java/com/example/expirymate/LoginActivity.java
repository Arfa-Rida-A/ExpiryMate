package com.example.expirymate;

import android.content.Intent;
import android.os.Bundle;
import android.util.Patterns;
import android.view.View;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowCompat;
import androidx.core.view.WindowInsetsCompat;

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
        WindowCompat.enableEdgeToEdge(getWindow());
        setContentView(R.layout.activity_login);

        View root = findViewById(R.id.loginRoot);
        if (root != null) {
            ViewCompat.setOnApplyWindowInsetsListener(root, (v, insets) -> {
                Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
                v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
                return insets;
            });
        }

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

    /**
     * Validates input fields and executes sample authentication.
     */
    private void attemptLogin() {
        // Reset errors
        tilEmail.setError(null);
        tilPassword.setError(null);

        String email = etEmail.getText() != null ? etEmail.getText().toString().trim() : "";
        String password = etPassword.getText() != null ? etPassword.getText().toString().trim() : "";

        boolean valid = true;

        // Email validation
        if (email.isEmpty()) {
            tilEmail.setError(getString(R.string.err_empty_email));
            valid = false;
        } else if (!Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
            tilEmail.setError(getString(R.string.err_invalid_email));
            valid = false;
        }

        // Password validation
        if (password.isEmpty()) {
            tilPassword.setError(getString(R.string.err_empty_password));
            valid = false;
        }

        if (!valid) {
            return;
        }

        // Perform temporary sample authentication logic
        performAuthentication(email, password);
    }

    /**
     * Sample authentication helper.
     * Can be replaced by Firebase Auth in future modules.
     */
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

        // Unique customer ID derived from account email for consistent session scope
        String customerUid = "cust_" + Math.abs(email.toLowerCase(Locale.US).trim().hashCode());

        dashboardIntent.putExtra(RoleSelectionActivity.EXTRA_USER_ROLE, userRole);
        dashboardIntent.putExtra("EXTRA_CUSTOMER_ID", customerUid);
        dashboardIntent.putExtra("EXTRA_CUSTOMER_NAME", email.contains("@") ? email.split("@")[0] : email);
        // Clear backstack so back button exits app from dashboard
        dashboardIntent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        startActivity(dashboardIntent);
        finish();
    }
}