package com.example.expirymate;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;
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
        setContentView(R.layout.activity_customer_dashboard);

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
        progressBarProducts.setVisibility(View.GONE);

        // 1. Instantly load local/mock products so items appear immediately without hanging
        List<Product> allProducts = new ArrayList<>(FirestoreHelper.getInstance().getMockProducts());
        List<Product> availableProducts = filterAvailableProducts(allProducts);

        productAdapter.setProducts(availableProducts);
        if (availableProducts.isEmpty()) {
            layoutEmptyProducts.setVisibility(View.VISIBLE);
            rvCustomerProducts.setVisibility(View.GONE);
        } else {
            layoutEmptyProducts.setVisibility(View.GONE);
            rvCustomerProducts.setVisibility(View.VISIBLE);
        }

        if (!FirestoreHelper.getInstance().isFirebaseAvailable()) {
            return;
        }

        // 2. Attach Firestore snapshot listener in background for real-time updates
        productListener = FirestoreHelper.getInstance().listenAllProducts((value, error) -> {
            List<Product> remoteProducts = new ArrayList<>();
            if (value != null && !value.isEmpty()) {
                for (DocumentSnapshot doc : value.getDocuments()) {
                    Product product = doc.toObject(Product.class);
                    if (product != null) {
                        if (product.getId() == null || product.getId().isEmpty()) {
                            product.setId(doc.getId());
                        }
                        remoteProducts.add(product);
                    }
                }
            }

            for (Product mProd : FirestoreHelper.getInstance().getMockProducts()) {
                if (mProd != null) {
                    boolean exists = false;
                    for (Product p : remoteProducts) {
                        if (p.getId() != null && p.getId().equals(mProd.getId())) {
                            exists = true;
                            break;
                        }
                    }
                    if (!exists) {
                        remoteProducts.add(mProd);
                    }
                }
            }

            List<Product> filteredRemote = filterAvailableProducts(remoteProducts);
            productAdapter.setProducts(filteredRemote);

            if (filteredRemote.isEmpty()) {
                layoutEmptyProducts.setVisibility(View.VISIBLE);
                rvCustomerProducts.setVisibility(View.GONE);
            } else {
                layoutEmptyProducts.setVisibility(View.GONE);
                rvCustomerProducts.setVisibility(View.VISIBLE);
            }
        });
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
                        continue;
                    }
                } catch (ParseException e) {
                    // Keep product if date parsing fails
                }
            }

            result.add(p);
        }

        return result;
    }

    @Override
    protected void onResume() {
        super.onResume();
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
