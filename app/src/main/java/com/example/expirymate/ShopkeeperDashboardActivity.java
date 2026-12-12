package com.example.expirymate;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.LinearLayout;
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
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.floatingactionbutton.ExtendedFloatingActionButton;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.ListenerRegistration;

import java.util.ArrayList;
import java.util.List;

/**
 * Main Dashboard for Shopkeeper Role.
 * Displays listed products filtered by the logged-in shopkeeper's UID.
 * Supports adding, editing, and deleting products in real-time.
 */
public class ShopkeeperDashboardActivity extends AppCompatActivity implements ProductAdapter.OnProductActionListener {

    public static final String EXTRA_SHOPKEEPER_ID = "EXTRA_SHOPKEEPER_ID";

    private RecyclerView rvShopkeeperProducts;
    private LinearLayout llEmptyState;
    private ProductAdapter adapter;

    private ListenerRegistration snapshotListener;
    private String shopkeeperId = "";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        WindowCompat.enableEdgeToEdge(getWindow());
        setContentView(R.layout.activity_shopkeeper_dashboard);

        getWindow().setBackgroundDrawable(new android.graphics.drawable.ColorDrawable(
                getResources().getColor(R.color.background_cream, getTheme())
        ));

        View root = findViewById(R.id.shopkeeperDashboardRoot);
        if (root != null) {
            ViewCompat.setOnApplyWindowInsetsListener(root, (v, insets) -> {
                Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
                v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
                return insets;
            });
        }

        // Determine logged-in shopkeeper UID dynamically
        resolveShopkeeperUid();

        initializeViews();
        setupRecyclerView();
        loadShopkeeperProducts();
    }

    /**
     * Resolves shopkeeper UID dynamically from Intent extra or session context.
     * Leaves UID empty if no authenticated user session Intent extra is passed.
     */
    private void resolveShopkeeperUid() {
        if (getIntent() != null) {
            if (getIntent().hasExtra(EXTRA_SHOPKEEPER_ID)) {
                String extraId = getIntent().getStringExtra(EXTRA_SHOPKEEPER_ID);
                if (extraId != null && !extraId.isEmpty()) {
                    shopkeeperId = extraId;
                    return;
                }
            }
            if (getIntent().hasExtra("USER_ID")) {
                String extraUserId = getIntent().getStringExtra("USER_ID");
                if (extraUserId != null && !extraUserId.isEmpty()) {
                    shopkeeperId = extraUserId;
                    return;
                }
            }
        }
        shopkeeperId = "";
    }

    private void initializeViews() {
        rvShopkeeperProducts = findViewById(R.id.rvShopkeeperProducts);
        llEmptyState = findViewById(R.id.llEmptyState);

        MaterialButton btnLogout = findViewById(R.id.btnLogoutShopkeeper);
        if (btnLogout != null) {
            btnLogout.setOnClickListener(v -> {
                Intent intent = new Intent(ShopkeeperDashboardActivity.this, RoleSelectionActivity.class);
                intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
                startActivity(intent);
                finish();
            });
        }

        MaterialButton btnViewOrders = findViewById(R.id.btnViewOrders);
        if (btnViewOrders != null) {
            btnViewOrders.setOnClickListener(v -> {
                Intent intent = new Intent(ShopkeeperDashboardActivity.this, ShopkeeperOrdersActivity.class);
                intent.putExtra(ShopkeeperOrdersActivity.EXTRA_SHOPKEEPER_ID, shopkeeperId);
                startActivity(intent);
            });
        }

        View.OnClickListener addProductClickListener = v -> openAddProductScreen();

        MaterialButton btnAddHeader = findViewById(R.id.btnAddProductHeader);
        if (btnAddHeader != null) {
            btnAddHeader.setOnClickListener(addProductClickListener);
        }

        ExtendedFloatingActionButton fabAdd = findViewById(R.id.fabAddProduct);
        if (fabAdd != null) {
            fabAdd.setOnClickListener(addProductClickListener);
        }
    }

    private void setupRecyclerView() {
        adapter = new ProductAdapter(this);
        rvShopkeeperProducts.setLayoutManager(new LinearLayoutManager(this));
        rvShopkeeperProducts.setAdapter(adapter);
    }

    private void loadShopkeeperProducts() {
        if (!FirestoreHelper.getInstance().isFirebaseAvailable()) {
            loadMockProducts();
            return;
        }

        // Attempt real-time listener on Firestore
        try {
            snapshotListener = FirestoreHelper.getInstance().listenProductsByShopkeeper(shopkeeperId, (value, error) -> {
                if (error != null || value == null) {
                    // Fallback to local mock data for offline/pre-Firebase support
                    loadMockProducts();
                    return;
                }

                List<Product> products = new ArrayList<>();
                for (DocumentSnapshot doc : value.getDocuments()) {
                    Product product = doc.toObject(Product.class);
                    if (product != null) {
                        if (product.getId() == null || product.getId().isEmpty()) {
                            product.setId(doc.getId());
                        }
                        products.add(product);
                    }
                }

                if (products.isEmpty()) {
                    // Check if local mock has products for this shopkeeper
                    loadMockProducts();
                } else {
                    displayProducts(products);
                }
            });
        } catch (Exception e) {
            loadMockProducts();
        }
    }

    private void loadMockProducts() {
        List<Product> allMocks = FirestoreHelper.getInstance().getMockProducts();
        List<Product> filtered = new ArrayList<>();
        for (Product p : allMocks) {
            if (shopkeeperId.equals(p.getShopkeeperId())) {
                filtered.add(p);
            }
        }
        displayProducts(filtered);
    }

    private void displayProducts(List<Product> products) {
        if (products == null || products.isEmpty()) {
            rvShopkeeperProducts.setVisibility(View.GONE);
            llEmptyState.setVisibility(View.VISIBLE);
        } else {
            llEmptyState.setVisibility(View.GONE);
            rvShopkeeperProducts.setVisibility(View.VISIBLE);
            adapter.setProducts(products);
        }
    }

    private void openAddProductScreen() {
        Intent intent = new Intent(ShopkeeperDashboardActivity.this, AddEditProductActivity.class);
        intent.putExtra(AddEditProductActivity.EXTRA_SHOPKEEPER_ID, shopkeeperId);
        startActivity(intent);
    }

    @Override
    public void onEditProduct(Product product) {
        Intent intent = new Intent(ShopkeeperDashboardActivity.this, AddEditProductActivity.class);
        intent.putExtra(AddEditProductActivity.EXTRA_PRODUCT, product);
        intent.putExtra(AddEditProductActivity.EXTRA_SHOPKEEPER_ID, shopkeeperId);
        startActivity(intent);
    }

    @Override
    public void onDeleteProduct(Product product) {
        if (product == null) return;

        String message = getString(R.string.dialog_delete_message, product.getName());

        new MaterialAlertDialogBuilder(this)
                .setTitle(R.string.dialog_delete_title)
                .setMessage(message)
                .setPositiveButton(R.string.btn_delete, (dialog, which) -> {
                    if (product.getId() != null) {
                        FirestoreHelper.getInstance().deleteProduct(product.getId(),
                                aVoid -> {
                                    Toast.makeText(ShopkeeperDashboardActivity.this, R.string.msg_product_deleted, Toast.LENGTH_SHORT).show();
                                    loadMockProducts();
                                },
                                e -> Toast.makeText(ShopkeeperDashboardActivity.this, "Failed to delete: " + e.getMessage(), Toast.LENGTH_SHORT).show());
                    } else {
                        loadMockProducts();
                    }
                })
                .setNegativeButton(R.string.btn_cancel, null)
                .show();
    }

    @Override
    protected void onResume() {
        super.onResume();
        // Refresh display on resume
        if (snapshotListener == null || !FirestoreHelper.getInstance().isFirebaseAvailable()) {
            loadMockProducts();
        }
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (snapshotListener != null) {
            snapshotListener.remove();
            snapshotListener = null;
        }
    }
}
