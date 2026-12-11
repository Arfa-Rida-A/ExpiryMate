package com.example.expirymate.adapter;

import android.graphics.Color;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.RecyclerView;

import com.example.expirymate.R;
import com.example.expirymate.model.Order;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * RecyclerView Adapter for displaying Customer Orders.
 */
public class OrderAdapter extends RecyclerView.Adapter<OrderAdapter.OrderViewHolder> {

    private List<Order> orderList = new ArrayList<>();

    public void setOrders(List<Order> orders) {
        this.orderList = orders != null ? orders : new ArrayList<>();
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public OrderViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_order_card, parent, false);
        return new OrderViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull OrderViewHolder holder, int position) {
        Order order = orderList.get(position);
        holder.bind(order);
    }

    @Override
    public int getItemCount() {
        return orderList.size();
    }

    static class OrderViewHolder extends RecyclerView.ViewHolder {

        private final TextView tvOrderProductName;
        private final TextView tvOrderStatus;
        private final TextView tvOrderQuantity;
        private final TextView tvOrderId;
        private final TextView tvOrderTotalPrice;

        public OrderViewHolder(@NonNull View itemView) {
            super(itemView);
            tvOrderProductName = itemView.findViewById(R.id.tvOrderProductName);
            tvOrderStatus = itemView.findViewById(R.id.tvOrderStatus);
            tvOrderQuantity = itemView.findViewById(R.id.tvOrderQuantity);
            tvOrderId = itemView.findViewById(R.id.tvOrderId);
            tvOrderTotalPrice = itemView.findViewById(R.id.tvOrderTotalPrice);
        }

        public void bind(Order order) {
            if (order == null) return;

            String pName = order.getProductName();
            if (pName == null || pName.isEmpty()) {
                pName = "Product #" + order.getProductId();
            }
            tvOrderProductName.setText(pName);

            tvOrderQuantity.setText("Quantity: " + order.getQuantity() + (order.getQuantity() > 1 ? " items" : " item"));
            tvOrderTotalPrice.setText(String.format(Locale.US, "$%.2f", order.getTotalPrice()));

            String oId = order.getId();
            if (oId != null && oId.length() > 8) {
                oId = "#" + oId.substring(0, 8);
            } else if (oId != null) {
                oId = "#" + oId;
            } else {
                oId = "";
            }
            tvOrderId.setText("Order " + oId);

            String status = order.getStatus();
            if (status == null || status.isEmpty()) {
                status = "PENDING";
            }
            tvOrderStatus.setText(status.toUpperCase(Locale.US));

            switch (status.toUpperCase(Locale.US)) {
                case "ACCEPTED":
                    tvOrderStatus.setBackgroundResource(R.drawable.bg_status_accepted);
                    tvOrderStatus.setTextColor(Color.parseColor("#1E88E5"));
                    break;
                case "COMPLETED":
                    tvOrderStatus.setBackgroundResource(R.drawable.bg_status_completed);
                    tvOrderStatus.setTextColor(Color.parseColor("#43A047"));
                    break;
                case "CANCELLED":
                    tvOrderStatus.setBackgroundResource(R.drawable.bg_status_cancelled);
                    tvOrderStatus.setTextColor(Color.parseColor("#E53935"));
                    break;
                case "PENDING":
                default:
                    tvOrderStatus.setBackgroundResource(R.drawable.bg_status_pending);
                    tvOrderStatus.setTextColor(Color.parseColor("#FB8C00"));
                    break;
            }
        }
    }
}
