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
 * Shopkeeper Orders Tracking Activity.
 * Allows shopkeepers to view, track, and manage orders placed for their listed products.
 */
public class ShopkeeperOrdersActivity extends AppCompatActivity {

    public static final String EXTRA_SHOPKEEPER_ID = "EXTRA_SHOPKEEPER_ID";

    private String shopkeeperId = "shop1";
    private RecyclerView rvShopkeeperOrders;
    private OrderAdapter orderAdapter;
    private LinearLayout layoutEmptyOrders;
    private ProgressBar progressBarOrders;

    private ListenerRegistration orderListener;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_shopkeeper_orders);

        if (getIntent() != null && getIntent().hasExtra(EXTRA_SHOPKEEPER_ID)) {
            String sId = getIntent().getStringExtra(EXTRA_SHOPKEEPER_ID);
            if (sId != null && !sId.isEmpty()) {
                shopkeeperId = sId;
            }
        }

        ImageButton btnBack = findViewById(R.id.btnBack);
        rvShopkeeperOrders = findViewById(R.id.rvShopkeeperOrders);
        layoutEmptyOrders = findViewById(R.id.layoutEmptyOrders);
        progressBarOrders = findViewById(R.id.progressBarOrders);

        rvShopkeeperOrders.setLayoutManager(new LinearLayoutManager(this));
        orderAdapter = new OrderAdapter();
        rvShopkeeperOrders.setAdapter(orderAdapter);

        btnBack.setOnClickListener(v -> finish());

        loadShopkeeperOrders();
    }

    private void loadShopkeeperOrders() {
        progressBarOrders.setVisibility(View.GONE);

        // Instant load mock/local orders
        List<Order> mockOrders = FirestoreHelper.getInstance().getMockOrders();
        List<Order> filteredMock = new ArrayList<>();
        for (Order o : mockOrders) {
            if (o != null && shopkeeperId.equals(o.getShopkeeperId())) {
                filteredMock.add(o);
            }
        }
        orderAdapter.setOrders(filteredMock);
        updateEmptyState(filteredMock);

        if (!FirestoreHelper.getInstance().isFirebaseAvailable()) {
            return;
        }

        // Firestore real-time orders tracking listener
        orderListener = FirestoreHelper.getInstance().listenOrdersForShopkeeper(shopkeeperId, (value, error) -> {
            List<Order> orders = new ArrayList<>();
            if (value != null && !value.isEmpty()) {
                for (DocumentSnapshot doc : value.getDocuments()) {
                    Order order = doc.toObject(Order.class);
                    if (order != null) {
                        orders.add(order);
                    }
                }
            }

            for (Order mOrder : filteredMock) {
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
            rvShopkeeperOrders.setVisibility(View.GONE);
        } else {
            layoutEmptyOrders.setVisibility(View.GONE);
            rvShopkeeperOrders.setVisibility(View.VISIBLE);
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
