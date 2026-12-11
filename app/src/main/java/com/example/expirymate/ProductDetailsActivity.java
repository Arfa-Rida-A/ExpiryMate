package com.example.expirymate;

import android.graphics.Paint;
import android.os.Bundle;
import android.view.View;
import android.widget.ImageButton;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowCompat;
import androidx.core.view.WindowInsetsCompat;

import com.example.expirymate.database.FirestoreHelper;
import com.example.expirymate.model.Order;
import com.example.expirymate.model.Product;
import com.google.android.material.button.MaterialButton;

import java.util.Locale;

/**
 * Product Details Screen for Customers.
 * Displays detailed information, quantity selector, total price calculation,
 * and handles order placement with stock verification.
 */
public class ProductDetailsActivity extends AppCompatActivity {

    public static final String EXTRA_PRODUCT = "EXTRA_PRODUCT";
    public static final String EXTRA_CUSTOMER_ID = "EXTRA_CUSTOMER_ID";

    private Product product;
    private String customerId = "";
    private int selectedQuantity = 1;

    private TextView tvDetailName;
    private TextView tvDetailDiscountBadge;
    private TextView tvDetailDiscountedPrice;
    private TextView tvDetailOriginalPrice;
    private TextView tvDetailExpiryDate;
    private TextView tvDetailStock;
    private TextView tvDetailShopkeeper;
    private TextView tvQuantityCount;
    private TextView tvCalculatedTotal;
    private ImageButton btnMinus;
    private ImageButton btnPlus;
    private MaterialButton btnPlaceOrder;
    private ProgressBar progressBarOrder;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        WindowCompat.enableEdgeToEdge(getWindow());
        setContentView(R.layout.activity_product_details);

        View root = findViewById(R.id.productDetailsRoot);
        if (root != null) {
            ViewCompat.setOnApplyWindowInsetsListener(root, (v, insets) -> {
                Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
                v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
                return insets;
            });
        }

        // Extract Intent extras
        if (getIntent() != null) {
            if (getIntent().hasExtra(EXTRA_PRODUCT)) {
                product = (Product) getIntent().getSerializableExtra(EXTRA_PRODUCT);
            }
            if (getIntent().hasExtra(EXTRA_CUSTOMER_ID)) {
                String cId = getIntent().getStringExtra(EXTRA_CUSTOMER_ID);
                if (cId != null && !cId.isEmpty()) {
                    customerId = cId;
                }
            }
        }

        if (customerId == null || customerId.isEmpty()) {
            customerId = "cust_session_" + System.currentTimeMillis();
        }

        if (product == null) {
            Toast.makeText(this, "Product details unavailable", Toast.LENGTH_SHORT).show();
            finish();
            return;
        }

        // Initialize UI components
        ImageButton btnBack = findViewById(R.id.btnBack);
        tvDetailName = findViewById(R.id.tvDetailName);
        tvDetailDiscountBadge = findViewById(R.id.tvDetailDiscountBadge);
        tvDetailDiscountedPrice = findViewById(R.id.tvDetailDiscountedPrice);
        tvDetailOriginalPrice = findViewById(R.id.tvDetailOriginalPrice);
        tvDetailExpiryDate = findViewById(R.id.tvDetailExpiryDate);
        tvDetailStock = findViewById(R.id.tvDetailStock);
        tvDetailShopkeeper = findViewById(R.id.tvDetailShopkeeper);
        tvQuantityCount = findViewById(R.id.tvQuantityCount);
        tvCalculatedTotal = findViewById(R.id.tvCalculatedTotal);

        btnMinus = findViewById(R.id.btnMinus);
        btnPlus = findViewById(R.id.btnPlus);
        btnPlaceOrder = findViewById(R.id.btnPlaceOrder);
        progressBarOrder = findViewById(R.id.progressBarOrder);

        // Bind product data to UI
        displayProductDetails();

        // Listeners
        btnBack.setOnClickListener(v -> finish());
        btnMinus.setOnClickListener(v -> updateQuantity(-1));
        btnPlus.setOnClickListener(v -> updateQuantity(1));
        btnPlaceOrder.setOnClickListener(v -> attemptPlaceOrder());
    }

    private void displayProductDetails() {
        tvDetailName.setText(product.getName());

        double discountPercent = product.getDiscount();
        if (discountPercent <= 0 && product.getOriginalPrice() > 0) {
            discountPercent = ((product.getOriginalPrice() - product.getDiscountedPrice()) / product.getOriginalPrice()) * 100.0;
        }
        tvDetailDiscountBadge.setText(String.format(Locale.US, "%.0f%% OFF", discountPercent));

        tvDetailDiscountedPrice.setText(String.format(Locale.US, "$%.2f", product.getDiscountedPrice()));
        tvDetailOriginalPrice.setText(String.format(Locale.US, "$%.2f", product.getOriginalPrice()));
        tvDetailOriginalPrice.setPaintFlags(tvDetailOriginalPrice.getPaintFlags() | Paint.STRIKE_THRU_TEXT_FLAG);

        tvDetailExpiryDate.setText("Expiry Date: " + (product.getExpiryDate() != null ? product.getExpiryDate() : "N/A"));
        tvDetailStock.setText("Available Stock: " + product.getQuantity() + " units");

        String shopInfo = product.getShopkeeperId() != null ? product.getShopkeeperId() : "Local Merchant";
        tvDetailShopkeeper.setText("Sold by Store: " + shopInfo);

        updateQuantity(0);
    }

    private void updateQuantity(int delta) {
        int maxStock = Math.max(1, product.getQuantity());
        int newQty = selectedQuantity + delta;

        if (delta > 0 && newQty > maxStock) {
            Toast.makeText(this, "Cannot select more than available stock (" + maxStock + ")", Toast.LENGTH_SHORT).show();
            return;
        }
        if (delta < 0 && newQty < 1) {
            Toast.makeText(this, "Minimum quantity is 1", Toast.LENGTH_SHORT).show();
            return;
        }

        selectedQuantity = Math.max(1, Math.min(newQty, maxStock));
        tvQuantityCount.setText(String.valueOf(selectedQuantity));

        double totalPrice = selectedQuantity * product.getDiscountedPrice();
        tvCalculatedTotal.setText(String.format(Locale.US, "$%.2f", totalPrice));
    }

    private void attemptPlaceOrder() {
        if (product.getQuantity() <= 0) {
            Toast.makeText(this, "Product is currently out of stock", Toast.LENGTH_SHORT).show();
            return;
        }

        if (selectedQuantity > product.getQuantity()) {
            Toast.makeText(this, "Selected quantity exceeds available stock", Toast.LENGTH_SHORT).show();
            return;
        }

        double totalPrice = selectedQuantity * product.getDiscountedPrice();

        // Create Order model
        Order order = new Order();
        order.setProductId(product.getId());
        order.setProductName(product.getName());
        order.setCustomerId(customerId);
        order.setShopkeeperId(product.getShopkeeperId() != null ? product.getShopkeeperId() : "shop1");
        order.setQuantity(selectedQuantity);
        order.setTotalPrice(totalPrice);
        order.setStatus("PENDING");

        // UI Loading state
        setLoadingState(true);

        // Save order to Firestore / database helper
        FirestoreHelper.getInstance().placeOrderWithStockCheck(
                order,
                docRef -> {
                    setLoadingState(false);
                    Toast.makeText(ProductDetailsActivity.this, "Order placed successfully!", Toast.LENGTH_LONG).show();
                    finish();
                },
                e -> {
                    setLoadingState(false);
                    String errorMsg = e != null && e.getMessage() != null ? e.getMessage() : "Failed to place order";
                    Toast.makeText(ProductDetailsActivity.this, errorMsg, Toast.LENGTH_LONG).show();
                }
        );
    }

    private void setLoadingState(boolean isLoading) {
        if (isLoading) {
            btnPlaceOrder.setEnabled(false);
            btnPlaceOrder.setText("");
            progressBarOrder.setVisibility(View.VISIBLE);
        } else {
            btnPlaceOrder.setEnabled(true);
            btnPlaceOrder.setText("Place Order Now");
            progressBarOrder.setVisibility(View.GONE);
        }
    }
}
