package com.example.expirymate;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.ImageButton;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.example.expirymate.database.FirestoreHelper;
import com.example.expirymate.model.Product;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.textfield.TextInputEditText;

/**
 * Add / Edit Product Activity for Shopkeepers.
 * Allows adding new items or updating existing near-expiry inventory items.
 */
public class AddEditProductActivity extends AppCompatActivity {

    public static final String EXTRA_PRODUCT = "EXTRA_PRODUCT";
    public static final String EXTRA_SHOPKEEPER_ID = "EXTRA_SHOPKEEPER_ID";

    private String shopkeeperId = "shop1";
    private Product existingProduct;

    private TextInputEditText etProductName, etOriginalPrice, etDiscount, etQuantity, etExpiryDate;
    private MaterialButton btnSaveProduct;
    private ProgressBar progressBarProduct;
    private TextView tvTitle;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_add_edit_product);

        if (getIntent() != null) {
            if (getIntent().hasExtra(EXTRA_SHOPKEEPER_ID)) {
                String sId = getIntent().getStringExtra(EXTRA_SHOPKEEPER_ID);
                if (sId != null && !sId.isEmpty()) {
                    shopkeeperId = sId;
                }
            }
            if (getIntent().hasExtra(EXTRA_PRODUCT)) {
                existingProduct = (Product) getIntent().getSerializableExtra(EXTRA_PRODUCT);
            }
        }

        ImageButton btnBack = findViewById(R.id.btnBack);
        ImageButton btnHome = findViewById(R.id.btnHome);
        tvTitle = findViewById(R.id.tvTitle);
        etProductName = findViewById(R.id.etProductName);
        etOriginalPrice = findViewById(R.id.etOriginalPrice);
        etDiscount = findViewById(R.id.etDiscount);
        etQuantity = findViewById(R.id.etQuantity);
        etExpiryDate = findViewById(R.id.etExpiryDate);
        btnSaveProduct = findViewById(R.id.btnSaveProduct);
        progressBarProduct = findViewById(R.id.progressBarProduct);

        btnBack.setOnClickListener(v -> finish());
        btnHome.setOnClickListener(v -> {
            Intent intent = new Intent(AddEditProductActivity.this, RoleSelectionActivity.class);
            intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
            startActivity(intent);
            finish();
        });

        if (existingProduct != null) {
            tvTitle.setText("Edit Product");
            etProductName.setText(existingProduct.getName());
            etOriginalPrice.setText(String.valueOf(existingProduct.getOriginalPrice()));
            etDiscount.setText(String.valueOf(existingProduct.getDiscount()));
            etQuantity.setText(String.valueOf(existingProduct.getQuantity()));
            etExpiryDate.setText(existingProduct.getExpiryDate());
            btnSaveProduct.setText("Update Product");
        } else {
            tvTitle.setText("Add New Product");
        }

        btnSaveProduct.setOnClickListener(v -> attemptSaveProduct());
    }

    private void attemptSaveProduct() {
        String name = etProductName.getText() != null ? etProductName.getText().toString().trim() : "";
        String origPriceStr = etOriginalPrice.getText() != null ? etOriginalPrice.getText().toString().trim() : "";
        String discountStr = etDiscount.getText() != null ? etDiscount.getText().toString().trim() : "";
        String qtyStr = etQuantity.getText() != null ? etQuantity.getText().toString().trim() : "";
        String expiry = etExpiryDate.getText() != null ? etExpiryDate.getText().toString().trim() : "";

        if (name.isEmpty()) {
            etProductName.setError("Product name required");
            return;
        }
        if (origPriceStr.isEmpty()) {
            etOriginalPrice.setError("Original price required");
            return;
        }
        if (discountStr.isEmpty()) {
            etDiscount.setError("Discount percentage required");
            return;
        }
        if (qtyStr.isEmpty()) {
            etQuantity.setError("Quantity required");
            return;
        }
        if (expiry.isEmpty()) {
            etExpiryDate.setError("Expiry date required");
            return;
        }

        double origPrice;
        double discount;
        int quantity;

        try {
            origPrice = Double.parseDouble(origPriceStr);
            discount = Double.parseDouble(discountStr);
            quantity = Integer.parseInt(qtyStr);
        } catch (NumberFormatException e) {
            Toast.makeText(this, "Please enter valid numeric values", Toast.LENGTH_SHORT).show();
            return;
        }

        double discountedPrice = origPrice * (1.0 - (discount / 100.0));

        progressBarProduct.setVisibility(View.VISIBLE);
        btnSaveProduct.setEnabled(false);

        if (existingProduct != null) {
            existingProduct.setName(name);
            existingProduct.setOriginalPrice(origPrice);
            existingProduct.setDiscount(discount);
            existingProduct.setDiscountedPrice(discountedPrice);
            existingProduct.setQuantity(quantity);
            existingProduct.setExpiryDate(expiry);
            existingProduct.setShopkeeperId(shopkeeperId);

            FirestoreHelper.getInstance().updateProduct(existingProduct,
                    aVoid -> {
                        progressBarProduct.setVisibility(View.GONE);
                        Toast.makeText(this, "Product updated successfully", Toast.LENGTH_SHORT).show();
                        finish();
                    },
                    e -> {
                        progressBarProduct.setVisibility(View.GONE);
                        btnSaveProduct.setEnabled(true);
                        Toast.makeText(this, "Failed to update: " + e.getMessage(), Toast.LENGTH_SHORT).show();
                    });
        } else {
            Product newProduct = new Product();
            newProduct.setId("p_" + System.currentTimeMillis());
            newProduct.setName(name);
            newProduct.setOriginalPrice(origPrice);
            newProduct.setDiscount(discount);
            newProduct.setDiscountedPrice(discountedPrice);
            newProduct.setQuantity(quantity);
            newProduct.setExpiryDate(expiry);
            newProduct.setShopkeeperId(shopkeeperId);

            FirestoreHelper.getInstance().addProduct(newProduct,
                    docRef -> {
                        progressBarProduct.setVisibility(View.GONE);
                        Toast.makeText(this, "Product added successfully", Toast.LENGTH_SHORT).show();
                        finish();
                    },
                    e -> {
                        progressBarProduct.setVisibility(View.GONE);
                        btnSaveProduct.setEnabled(true);
                        Toast.makeText(this, "Failed to add product: " + e.getMessage(), Toast.LENGTH_SHORT).show();
                    });
        }
    }
}
