package com.example.expirymate;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.ImageView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowCompat;
import androidx.core.view.WindowInsetsCompat;

import com.google.android.material.button.MaterialButton;
import com.google.android.material.card.MaterialCardView;

/**
 * Screen 2: Role Selection Screen
 * Allows user to choose between "shopkeeper" or "customer" role.
 * Passes the selected role to LoginActivity via Intent extra "USER_ROLE".
 */
public class RoleSelectionActivity extends AppCompatActivity {

    public static final String EXTRA_USER_ROLE = "USER_ROLE";
    public static final String ROLE_SHOPKEEPER = "shopkeeper";
    public static final String ROLE_CUSTOMER = "customer";

    private MaterialCardView cardShopkeeper;
    private MaterialCardView cardCustomer;
    private ImageView ivCheckShopkeeper;
    private ImageView ivCheckCustomer;
    private MaterialButton btnContinueRole;

    private String selectedRole = "";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        WindowCompat.enableEdgeToEdge(getWindow());
        setContentView(R.layout.activity_role_selection);

        View root = findViewById(R.id.roleSelectionRoot);
        if (root != null) {
            ViewCompat.setOnApplyWindowInsetsListener(root, (v, insets) -> {
                Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
                v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
                return insets;
            });
        }

        // Initialize views
        cardShopkeeper = findViewById(R.id.cardShopkeeper);
        cardCustomer = findViewById(R.id.cardCustomer);
        ivCheckShopkeeper = findViewById(R.id.ivCheckShopkeeper);
        ivCheckCustomer = findViewById(R.id.ivCheckCustomer);
        btnContinueRole = findViewById(R.id.btnContinueRole);

        // Card selection listeners
        cardShopkeeper.setOnClickListener(v -> selectRole(ROLE_SHOPKEEPER));
        cardCustomer.setOnClickListener(v -> selectRole(ROLE_CUSTOMER));

        // Continue button listener
        btnContinueRole.setOnClickListener(v -> {
            if (selectedRole == null || selectedRole.isEmpty()) {
                Toast.makeText(this, getString(R.string.error_select_role), Toast.LENGTH_SHORT).show();
                return;
            }

            Intent intent = new Intent(RoleSelectionActivity.this, LoginActivity.class);
            intent.putExtra(EXTRA_USER_ROLE, selectedRole);
            startActivity(intent);
        });
    }

    private void selectRole(String role) {
        this.selectedRole = role;
        btnContinueRole.setEnabled(true);

        int borderSelected = ContextCompat.getColor(this, R.color.accent_emerald);
        int borderDefault = ContextCompat.getColor(this, R.color.border_color);
        int bgSelected = ContextCompat.getColor(this, R.color.light_green);
        int bgDefault = ContextCompat.getColor(this, R.color.white_card);

        if (ROLE_SHOPKEEPER.equals(role)) {
            // Highlight Shopkeeper
            cardShopkeeper.setStrokeColor(borderSelected);
            cardShopkeeper.setStrokeWidth(6);
            cardShopkeeper.setCardBackgroundColor(bgSelected);
            ivCheckShopkeeper.setVisibility(View.VISIBLE);

            // Reset Customer
            cardCustomer.setStrokeColor(borderDefault);
            cardCustomer.setStrokeWidth(3);
            cardCustomer.setCardBackgroundColor(bgDefault);
            ivCheckCustomer.setVisibility(View.GONE);
        } else if (ROLE_CUSTOMER.equals(role)) {
            // Highlight Customer
            cardCustomer.setStrokeColor(borderSelected);
            cardCustomer.setStrokeWidth(6);
            cardCustomer.setCardBackgroundColor(bgSelected);
            ivCheckCustomer.setVisibility(View.VISIBLE);

            // Reset Shopkeeper
            cardShopkeeper.setStrokeColor(borderDefault);
            cardShopkeeper.setStrokeWidth(3);
            cardShopkeeper.setCardBackgroundColor(bgDefault);
            ivCheckShopkeeper.setVisibility(View.GONE);
        }
    }
}