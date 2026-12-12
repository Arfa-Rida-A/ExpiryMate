package com.example.expirymate;

import android.os.Bundle;
import android.view.View;
import android.widget.ImageButton;
import android.widget.LinearLayout;
import android.widget.ProgressBar;

import androidx.appcompat.app.AppCompatActivity;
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
        setContentView(R.layout.activity_customer_orders);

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
        progressBarOrders.setVisibility(View.GONE);

        // 1. Instantly load local/mock orders so customer orders appear immediately without hanging
        List<Order> mockOrders = FirestoreHelper.getInstance().getMockOrders();
        List<Order> customerOrders = new ArrayList<>();
        for (Order mOrder : mockOrders) {
            if (mOrder != null && customerId.equals(mOrder.getCustomerId())) {
                customerOrders.add(mOrder);
            }
        }

        orderAdapter.setOrders(customerOrders);
        updateEmptyState(customerOrders);

        if (!FirestoreHelper.getInstance().isFirebaseAvailable()) {
            return;
        }

        // 2. Attach Firestore orders listener in background for real-time order tracking updates
        orderListener = FirestoreHelper.getInstance().listenOrdersForCustomer(customerId, (value, error) -> {
            List<Order> orders = new ArrayList<>();
            if (value != null && !value.isEmpty()) {
                for (DocumentSnapshot doc : value.getDocuments()) {
                    Order order = doc.toObject(Order.class);
                    if (order != null) {
                        orders.add(order);
                    }
                }
            }

            for (Order mOrder : customerOrders) {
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

            orderAdapter.setOrders(orders);
            updateEmptyState(orders);
        });
    }

    private void updateEmptyState(List<Order> orders) {
        if (orders == null || orders.isEmpty()) {
            layoutEmptyOrders.setVisibility(View.VISIBLE);
            rvOrders.setVisibility(View.GONE);
        } else {
            layoutEmptyOrders.setVisibility(View.GONE);
            rvOrders.setVisibility(View.VISIBLE);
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
