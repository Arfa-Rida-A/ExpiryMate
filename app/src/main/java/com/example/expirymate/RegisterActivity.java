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
 * Screen 4: Registration Screen
 * Allows new users to create an account for their selected role.
 * Validates inputs and routes user to the appropriate dashboard.
 */
public class RegisterActivity extends AppCompatActivity {

    private TextView tvRegisterRoleBadge;
    private TextInputLayout tilFullName;
    private TextInputLayout tilRegisterEmail;
    private TextInputLayout tilRegisterPassword;
    private TextInputLayout tilConfirmPassword;
    private TextInputEditText etFullName;
    private TextInputEditText etRegisterEmail;
    private TextInputEditText etRegisterPassword;
    private TextInputEditText etConfirmPassword;

    private String userRole = RoleSelectionActivity.ROLE_CUSTOMER;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        WindowCompat.enableEdgeToEdge(getWindow());
        setContentView(R.layout.activity_register);

        View root = findViewById(R.id.registerRoot);
        if (root != null) {
            ViewCompat.setOnApplyWindowInsetsListener(root, (v, insets) -> {
                Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
                v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
                return insets;
            });
        }

        // Extract selected role from intent
        if (getIntent() != null && getIntent().hasExtra(RoleSelectionActivity.EXTRA_USER_ROLE)) {
            String roleExtra = getIntent().getStringExtra(RoleSelectionActivity.EXTRA_USER_ROLE);
            if (roleExtra != null && !roleExtra.isEmpty()) {
                userRole = roleExtra;
            }
        }

        // Initialize UI components
        tvRegisterRoleBadge = findViewById(R.id.tvRegisterRoleBadge);
        tilFullName = findViewById(R.id.tilFullName);
        tilRegisterEmail = findViewById(R.id.tilRegisterEmail);
        tilRegisterPassword = findViewById(R.id.tilRegisterPassword);
        tilConfirmPassword = findViewById(R.id.tilConfirmPassword);

        etFullName = findViewById(R.id.etFullName);
        etRegisterEmail = findViewById(R.id.etRegisterEmail);
        etRegisterPassword = findViewById(R.id.etRegisterPassword);
        etConfirmPassword = findViewById(R.id.etConfirmPassword);

        MaterialButton btnRegister = findViewById(R.id.btnRegister);
        TextView tvLoginLink = findViewById(R.id.tvLoginLink);

        updateRoleBadge();

        btnRegister.setOnClickListener(v -> attemptRegistration());

        tvLoginLink.setOnClickListener(v -> {
            Intent intent = new Intent(RegisterActivity.this, LoginActivity.class);
            intent.putExtra(RoleSelectionActivity.EXTRA_USER_ROLE, userRole);
            startActivity(intent);
            finish();
        });
    }

    private void updateRoleBadge() {
        String roleCapitalized = userRole.substring(0, 1).toUpperCase(Locale.US) + userRole.substring(1);
        String badgeText = getString(R.string.role_badge_prefix) + roleCapitalized;
        tvRegisterRoleBadge.setText(badgeText);
    }

    private void attemptRegistration() {
        // Clear previous error messages
        tilFullName.setError(null);
        tilRegisterEmail.setError(null);
        tilRegisterPassword.setError(null);
        tilConfirmPassword.setError(null);

        String fullName = etFullName.getText() != null ? etFullName.getText().toString().trim() : "";
        String email = etRegisterEmail.getText() != null ? etRegisterEmail.getText().toString().trim() : "";
        String password = etRegisterPassword.getText() != null ? etRegisterPassword.getText().toString().trim() : "";
        String confirmPassword = etConfirmPassword.getText() != null ? etConfirmPassword.getText().toString().trim() : "";

        boolean valid = true;

        // Full name validation
        if (fullName.isEmpty()) {
            tilFullName.setError(getString(R.string.err_empty_name));
            valid = false;
        }

        // Email validation
        if (email.isEmpty()) {
            tilRegisterEmail.setError(getString(R.string.err_empty_email));
            valid = false;
        } else if (!Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
            tilRegisterEmail.setError(getString(R.string.err_invalid_email));
            valid = false;
        }

        // Password validation
        if (password.isEmpty()) {
            tilRegisterPassword.setError(getString(R.string.err_empty_password));
            valid = false;
        } else if (password.length() < 6) {
            tilRegisterPassword.setError(getString(R.string.err_short_password));
            valid = false;
        }

        // Confirm password validation
        if (confirmPassword.isEmpty()) {
            tilConfirmPassword.setError(getString(R.string.err_empty_confirm_password));
            valid = false;
        } else if (!password.equals(confirmPassword)) {
            tilConfirmPassword.setError(getString(R.string.err_password_mismatch));
            valid = false;
        }

        if (!valid) {
            return;
        }

        performRegistration(fullName, email, password);
    }

    /**
     * Sample registration logic helper.
     * Can be linked with Firebase Authentication & Firestore user profiles.
     */
    private void performRegistration(String fullName, String email, String password) {
        String welcomeMsg = "Account created for " + fullName + " (" + email + ") as " + userRole + "!";
        Toast.makeText(this, welcomeMsg, Toast.LENGTH_SHORT).show();

        Intent dashboardIntent;
        if (RoleSelectionActivity.ROLE_SHOPKEEPER.equals(userRole)) {
            dashboardIntent = new Intent(RegisterActivity.this, ShopkeeperDashboardActivity.class);
            dashboardIntent.putExtra(ShopkeeperDashboardActivity.EXTRA_SHOPKEEPER_ID, email);
        } else {
            dashboardIntent = new Intent(RegisterActivity.this, CustomerDashboardActivity.class);
            dashboardIntent.putExtra("USER_ID", email);
        }

        // Unique customer ID derived from account email for consistent session scope
        String customerUid = "cust_" + Math.abs(email.toLowerCase(Locale.US).trim().hashCode());

        dashboardIntent.putExtra(RoleSelectionActivity.EXTRA_USER_ROLE, userRole);
        dashboardIntent.putExtra("EXTRA_CUSTOMER_ID", customerUid);
        dashboardIntent.putExtra("EXTRA_CUSTOMER_NAME", fullName);
        dashboardIntent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        startActivity(dashboardIntent);
        finish();
    }
}