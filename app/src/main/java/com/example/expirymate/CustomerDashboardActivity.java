package com.example.expirymate;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.expirymate.adapter.ProductAdapter;
import com.example.expirymate.database.FirestoreHelper;
import com.example.expirymate.model.Product;
import com.google.android.material.button.MaterialButton;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.ListenerRegistration;

import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Date;
import java.util.List;
import java.util.Locale;

/**
 * Main Customer Dashboard Activity.
 * Displays available non-expired discounted products in real-time,
 * welcome banner, navigation to My Orders, and logout functionality.
 */
public class CustomerDashboardActivity extends AppCompatActivity {

    public static final String EXTRA_CUSTOMER_ID = "EXTRA_CUSTOMER_ID";
    public static final String EXTRA_CUSTOMER_NAME = "EXTRA_CUSTOMER_NAME";

    private String customerId = "";
    private String customerName = "Customer";

    private TextView tvCustomerWelcome;
    private RecyclerView rvCustomerProducts;
    private ProductAdapter productAdapter;
    private LinearLayout layoutEmptyProducts;
    private ProgressBar progressBarProducts;

    private ListenerRegistration productListener;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        WindowCompat.enableEdgeToEdge(getWindow());
        setContentView(R.layout.activity_customer_dashboard);

        View root = findViewById(R.id.customerDashboardRoot);
        if (root != null) {
            ViewCompat.setOnApplyWindowInsetsListener(root, (v, insets) -> {
                Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
                v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
                return insets;
            });
        }

        // Extract Intent Extras
        if (getIntent() != null) {
            if (getIntent().hasExtra(EXTRA_CUSTOMER_ID)) {
                String cId = getIntent().getStringExtra(EXTRA_CUSTOMER_ID);
                if (cId != null && !cId.isEmpty()) {
                    customerId = cId;
                }
            }
            if (getIntent().hasExtra(EXTRA_CUSTOMER_NAME)) {
                String cName = getIntent().getStringExtra(EXTRA_CUSTOMER_NAME);
                if (cName != null && !cName.isEmpty()) {
                    customerName = cName;
                }
            }
        }

        if (customerId == null || customerId.isEmpty()) {
            customerId = "cust_session_" + System.currentTimeMillis();
        }

        // Initialize Views
        tvCustomerWelcome = findViewById(R.id.tvCustomerWelcome);
        rvCustomerProducts = findViewById(R.id.rvCustomerProducts);
        layoutEmptyProducts = findViewById(R.id.layoutEmptyProducts);
        progressBarProducts = findViewById(R.id.progressBarProducts);

        MaterialButton btnMyOrders = findViewById(R.id.btnMyOrders);
        MaterialButton btnLogout = findViewById(R.id.btnLogoutCustomer);

        // Welcome Text
        if (!"Customer".equalsIgnoreCase(customerName)) {
            tvCustomerWelcome.setText("Welcome, " + customerName + "!");
        }

        // Setup RecyclerView
        rvCustomerProducts.setLayoutManager(new LinearLayoutManager(this));
        productAdapter = new ProductAdapter(product -> {
            Intent intent = new Intent(CustomerDashboardActivity.this, ProductDetailsActivity.class);
            intent.putExtra(ProductDetailsActivity.EXTRA_PRODUCT, product);
            intent.putExtra(ProductDetailsActivity.EXTRA_CUSTOMER_ID, customerId);
            startActivity(intent);
        });
        rvCustomerProducts.setAdapter(productAdapter);

        // My Orders Button Navigation
        btnMyOrders.setOnClickListener(v -> {
            Intent intent = new Intent(CustomerDashboardActivity.this, CustomerOrdersActivity.class);
            intent.putExtra(CustomerOrdersActivity.EXTRA_CUSTOMER_ID, customerId);
            startActivity(intent);
        });

        // Logout Button Handler
        btnLogout.setOnClickListener(v -> {
            Intent intent = new Intent(CustomerDashboardActivity.this, RoleSelectionActivity.class);
            intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
            startActivity(intent);
            finish();
        });

        // Fetch products
        loadAvailableProducts();
    }

    private void loadAvailableProducts() {
        progressBarProducts.setVisibility(View.VISIBLE);

        productListener = FirestoreHelper.getInstance().listenAllProducts((value, error) -> {
            progressBarProducts.setVisibility(View.GONE);

            List<Product> allProducts = new ArrayList<>();

            // 1. Remote Firestore products
            if (value != null && !value.isEmpty()) {
                for (DocumentSnapshot doc : value.getDocuments()) {
                    Product product = doc.toObject(Product.class);
                    if (product != null) {
                        allProducts.add(product);
                    }
                }
            }

            // 2. Local mock fallback products if empty or for offline preview
            List<Product> mockProducts = FirestoreHelper.getInstance().getMockProducts();
            for (Product mProd : mockProducts) {
                if (mProd != null) {
                    boolean exists = false;
                    for (Product p : allProducts) {
                        if (p.getId() != null && p.getId().equals(mProd.getId())) {
                            exists = true;
                            break;
                        }
                    }
                    if (!exists) {
                        allProducts.add(mProd);
                    }
                }
            }

            // Filter out expired products & zero quantity stock
            List<Product> availableProducts = filterAvailableProducts(allProducts);

            productAdapter.setProducts(availableProducts);

            if (availableProducts.isEmpty()) {
                layoutEmptyProducts.setVisibility(View.VISIBLE);
                rvCustomerProducts.setVisibility(View.GONE);
            } else {
                layoutEmptyProducts.setVisibility(View.GONE);
                rvCustomerProducts.setVisibility(View.VISIBLE);
            }
        });

        // Fallback if Firestore listener returns null (e.g., db is null in offline mode)
        if (productListener == null) {
            progressBarProducts.setVisibility(View.GONE);
            List<Product> mockProducts = FirestoreHelper.getInstance().getMockProducts();
            List<Product> availableProducts = filterAvailableProducts(mockProducts);
            productAdapter.setProducts(availableProducts);

            if (availableProducts.isEmpty()) {
                layoutEmptyProducts.setVisibility(View.VISIBLE);
                rvCustomerProducts.setVisibility(View.GONE);
            } else {
                layoutEmptyProducts.setVisibility(View.GONE);
                rvCustomerProducts.setVisibility(View.VISIBLE);
            }
        }
    }

    /**
     * Filters out products with quantity <= 0 or with expiry date in the past.
     */
    private List<Product> filterAvailableProducts(List<Product> rawProducts) {
        List<Product> result = new ArrayList<>();
        if (rawProducts == null) return result;

        SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd", Locale.US);
        Calendar calendar = Calendar.getInstance();
        calendar.set(Calendar.HOUR_OF_DAY, 0);
        calendar.set(Calendar.MINUTE, 0);
        calendar.set(Calendar.SECOND, 0);
        calendar.set(Calendar.MILLISECOND, 0);
        Date todayStart = calendar.getTime();

        for (Product p : rawProducts) {
            if (p == null) continue;

            // Exclude zero or negative available quantity
            if (p.getQuantity() <= 0) {
                continue;
            }

            // Exclude expired products
            if (p.getExpiryDate() != null && !p.getExpiryDate().isEmpty()) {
                try {
                    Date expDate = sdf.parse(p.getExpiryDate());
                    if (expDate != null && expDate.before(todayStart)) {
                        // Product has expired!
                        continue;
                    }
                } catch (ParseException e) {
                    // If date string cannot be parsed, keep product so it is not accidentally hidden
                }
            }

            result.add(p);
        }

        return result;
    }

    @Override
    protected void onResume() {
        super.onResume();
        // Refresh product inventory list when returning to dashboard
        loadAvailableProducts();
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (productListener != null) {
            productListener.remove();
        }
    }
}
