package com.example.expirymate;

import android.os.Bundle;
import android.view.View;
import android.widget.ImageButton;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.expirymate.adapter.OrderAdapter;
import com.example.expirymate.database.FirestoreHelper;
import com.example.expirymate.model.Order;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.ListenerRegistration;

import java.util.ArrayList;
import java.util.List;

/**
 * Customer Orders Screen.
 * Displays all orders placed by the currently logged-in customer.
 */
public class CustomerOrdersActivity extends AppCompatActivity {

    public static final String EXTRA_CUSTOMER_ID = "EXTRA_CUSTOMER_ID";

    private String customerId = "";

    private RecyclerView rvOrders;
    private OrderAdapter orderAdapter;
    private LinearLayout layoutEmptyOrders;
    private ProgressBar progressBarOrders;

    private ListenerRegistration orderListener;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        WindowCompat.enableEdgeToEdge(getWindow());
        setContentView(R.layout.activity_customer_orders);

        View root = findViewById(R.id.customerOrdersRoot);
        if (root != null) {
            ViewCompat.setOnApplyWindowInsetsListener(root, (v, insets) -> {
                Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
                v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
                return insets;
            });
        }

        // Extract Intent extras
        if (getIntent() != null && getIntent().hasExtra(EXTRA_CUSTOMER_ID)) {
            String cId = getIntent().getStringExtra(EXTRA_CUSTOMER_ID);
            if (cId != null && !cId.isEmpty()) {
                customerId = cId;
            }
        }

        if (customerId == null || customerId.isEmpty()) {
            customerId = "cust_session_" + System.currentTimeMillis();
        }

        // Initialize UI components
        ImageButton btnBack = findViewById(R.id.btnBack);
        rvOrders = findViewById(R.id.rvOrders);
        layoutEmptyOrders = findViewById(R.id.layoutEmptyOrders);
        progressBarOrders = findViewById(R.id.progressBarOrders);

        // RecyclerView Setup
        rvOrders.setLayoutManager(new LinearLayoutManager(this));
        orderAdapter = new OrderAdapter();
        rvOrders.setAdapter(orderAdapter);

        btnBack.setOnClickListener(v -> finish());

        // Fetch customer orders
        loadCustomerOrders();
    }

    private void loadCustomerOrders() {
        progressBarOrders.setVisibility(View.VISIBLE);

        orderListener = FirestoreHelper.getInstance().listenOrdersForCustomer(customerId, (value, error) -> {
            progressBarOrders.setVisibility(View.GONE);

            List<Order> orders = new ArrayList<>();

            // 1. Process Firestore remote orders if available
            if (value != null && !value.isEmpty()) {
                for (DocumentSnapshot doc : value.getDocuments()) {
                    Order order = doc.toObject(Order.class);
                    if (order != null) {
                        orders.add(order);
                    }
                }
            }

            // 2. Combine in-memory mock orders for offline/local testing
            List<Order> mockOrders = FirestoreHelper.getInstance().getMockOrders();
            for (Order mOrder : mockOrders) {
                if (mOrder != null && customerId.equals(mOrder.getCustomerId())) {
                    boolean exists = false;
                    for (Order o : orders) {
                        if (o.getId() != null && o.getId().equals(mOrder.getId())) {
                            exists = true;
                            break;
                        }
                    }
                    if (!exists) {
                        orders.add(mOrder);
                    }
                }
            }

            if (error != null && orders.isEmpty()) {
                Toast.makeText(CustomerOrdersActivity.this, "Network notice: showing cached/local orders", Toast.LENGTH_SHORT).show();
            }

            // Update UI
            orderAdapter.setOrders(orders);

            if (orders.isEmpty()) {
                layoutEmptyOrders.setVisibility(View.VISIBLE);
                rvOrders.setVisibility(View.GONE);
            } else {
                layoutEmptyOrders.setVisibility(View.GONE);
                rvOrders.setVisibility(View.VISIBLE);
            }
        });

        // Fallback check if Firestore listener returns null (e.g., db is null in offline mock mode)
        if (orderListener == null) {
            progressBarOrders.setVisibility(View.GONE);
            List<Order> mockOrders = FirestoreHelper.getInstance().getMockOrders();
            List<Order> customerMockOrders = new ArrayList<>();
            for (Order mOrder : mockOrders) {
                if (mOrder != null && customerId.equals(mOrder.getCustomerId())) {
                    customerMockOrders.add(mOrder);
                }
            }
            orderAdapter.setOrders(customerMockOrders);

            if (customerMockOrders.isEmpty()) {
                layoutEmptyOrders.setVisibility(View.VISIBLE);
                rvOrders.setVisibility(View.GONE);
            } else {
                layoutEmptyOrders.setVisibility(View.GONE);
                rvOrders.setVisibility(View.VISIBLE);
            }
        }
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (orderListener != null) {
            orderListener.remove();
        }
    }
}
