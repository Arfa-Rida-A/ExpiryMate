package com.example.expirymate.model;

import java.io.Serializable;

/**
 * Data model for Customer Orders.
 * Compatible with Firebase Firestore deserialization.
 */
public class Order implements Serializable {

    private String id;
    private String productId;
    private String productName;
    private String customerId;
    private String shopkeeperId;
    private int quantity;
    private double totalPrice;
    private String status; // e.g. "PENDING", "COMPLETED", "CANCELLED"

    // Required empty constructor for Firebase Firestore
    public Order() {
    }

    public Order(String id, String productId, String productName, String customerId,
                 String shopkeeperId, int quantity, double totalPrice, String status) {
        this.id = id;
        this.productId = productId;
        this.productName = productName;
        this.customerId = customerId;
        this.shopkeeperId = shopkeeperId;
        this.quantity = quantity;
        this.totalPrice = totalPrice;
        this.status = status;
    }

    public String getId() {
        return id;
    }

    public void setId(String id) {
        this.id = id;
    }

    public String getProductId() {
        return productId;
    }

    public void setProductId(String productId) {
        this.productId = productId;
    }

    public String getProductName() {
        return productName;
    }

    public void setProductName(String productName) {
        this.productName = productName;
    }

    public String getCustomerId() {
        return customerId;
    }

    public void setCustomerId(String customerId) {
        this.customerId = customerId;
    }

    public String getShopkeeperId() {
        return shopkeeperId;
    }

    public void setShopkeeperId(String shopkeeperId) {
        this.shopkeeperId = shopkeeperId;
    }

    public int getQuantity() {
        return quantity;
    }

    public void setQuantity(int quantity) {
        this.quantity = quantity;
    }

    public double getTotalPrice() {
        return totalPrice;
    }

    public void setTotalPrice(double totalPrice) {
        this.totalPrice = totalPrice;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }
}
