package com.example.expirymate.adapter;

import android.graphics.Paint;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.example.expirymate.R;
import com.example.expirymate.model.Product;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * RecyclerView Adapter for displaying discounted products to Customers and Shopkeepers.
 */
public class ProductAdapter extends RecyclerView.Adapter<ProductAdapter.ProductViewHolder> {

    public interface OnProductClickListener {
        void onProductClick(Product product);
    }

    public interface OnProductActionListener {
        void onEditProduct(Product product);
        void onDeleteProduct(Product product);
    }

    private List<Product> productList = new ArrayList<>();
    private OnProductClickListener clickListener;
    private OnProductActionListener actionListener;

    public ProductAdapter(OnProductClickListener clickListener) {
        this.clickListener = clickListener;
    }

    public ProductAdapter(OnProductActionListener actionListener) {
        this.actionListener = actionListener;
    }

    public void setProducts(List<Product> products) {
        this.productList = products != null ? products : new ArrayList<>();
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public ProductViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_product_card, parent, false);
        return new ProductViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ProductViewHolder holder, int position) {
        Product product = productList.get(position);
        holder.bind(product, clickListener, actionListener);
    }

    @Override
    public int getItemCount() {
        return productList.size();
    }

    static class ProductViewHolder extends RecyclerView.ViewHolder {

        private final TextView tvProductName;
        private final TextView tvDiscountBadge;
        private final TextView tvDiscountedPrice;
        private final TextView tvOriginalPrice;
        private final TextView tvExpiryDate;
        private final TextView tvQuantity;

        public ProductViewHolder(@NonNull View itemView) {
            super(itemView);
            tvProductName = itemView.findViewById(R.id.tvProductName);
            tvDiscountBadge = itemView.findViewById(R.id.tvDiscountBadge);
            tvDiscountedPrice = itemView.findViewById(R.id.tvDiscountedPrice);
            tvOriginalPrice = itemView.findViewById(R.id.tvOriginalPrice);
            tvExpiryDate = itemView.findViewById(R.id.tvExpiryDate);
            tvQuantity = itemView.findViewById(R.id.tvQuantity);
        }

        public void bind(Product product, OnProductClickListener clickListener, OnProductActionListener actionListener) {
            if (product == null) return;

            tvProductName.setText(product.getName());

            double discountPercent = product.getDiscount();
            if (discountPercent <= 0 && product.getOriginalPrice() > 0) {
                discountPercent = ((product.getOriginalPrice() - product.getDiscountedPrice()) / product.getOriginalPrice()) * 100.0;
            }
            tvDiscountBadge.setText(String.format(Locale.US, "%.0f%% OFF", discountPercent));

            tvDiscountedPrice.setText(String.format(Locale.US, "$%.2f", product.getDiscountedPrice()));
            tvOriginalPrice.setText(String.format(Locale.US, "$%.2f", product.getOriginalPrice()));
            tvOriginalPrice.setPaintFlags(tvOriginalPrice.getPaintFlags() | Paint.STRIKE_THRU_TEXT_FLAG);

            tvExpiryDate.setText("Expires: " + (product.getExpiryDate() != null ? product.getExpiryDate() : "N/A"));
            tvQuantity.setText(product.getQuantity() + " left in stock");

            itemView.setOnClickListener(v -> {
                if (clickListener != null) {
                    clickListener.onProductClick(product);
                } else if (actionListener != null) {
                    actionListener.onEditProduct(product);
                }
            });
        }
    }
}
