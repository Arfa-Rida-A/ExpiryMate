package com.example.expirymate.model;

import java.io.Serializable;

/**
 * Data model for Product items.
 * Compatible with Firebase Firestore deserialization.
 */
public class Product implements Serializable {

    private String id;
    private String name;
    private double originalPrice;
    private double discount;
    private double discountedPrice;
    private int quantity;
    private String expiryDate;
    private String shopkeeperId;
    private String unit = "pieces";

    // Required empty constructor for Firebase Firestore
    public Product() {
    }

    // Constructor without unit (defaults unit to "pieces" for backward compatibility)
    public Product(String id, String name, double originalPrice, double discount,
                   double discountedPrice, int quantity, String expiryDate, String shopkeeperId) {
        this(id, name, originalPrice, discount, discountedPrice, quantity, expiryDate, shopkeeperId, "pieces");
    }

    // Full constructor including unit
    public Product(String id, String name, double originalPrice, double discount,
                   double discountedPrice, int quantity, String expiryDate, String shopkeeperId, String unit) {
        this.id = id;
        this.name = name;
        this.originalPrice = originalPrice;
        this.discount = discount;
        this.discountedPrice = discountedPrice;
        this.quantity = quantity;
        this.expiryDate = expiryDate;
        this.shopkeeperId = shopkeeperId;
        setUnit(unit);
    }

    public String getId() {
        return id;
    }

    public void setId(String id) {
        this.id = id;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public double getOriginalPrice() {
        return originalPrice;
    }

    public void setOriginalPrice(double originalPrice) {
        this.originalPrice = originalPrice;
    }

    public double getDiscount() {
        return discount;
    }

    public void setDiscount(double discount) {
        this.discount = discount;
    }

    public double getDiscountedPrice() {
        return discountedPrice;
    }

    public void setDiscountedPrice(double discountedPrice) {
        this.discountedPrice = discountedPrice;
    }

    public int getQuantity() {
        return quantity;
    }

    public void setQuantity(int quantity) {
        this.quantity = quantity;
    }

    public String getExpiryDate() {
        return expiryDate;
    }

    public void setExpiryDate(String expiryDate) {
        this.expiryDate = expiryDate;
    }

    public String getShopkeeperId() {
        return shopkeeperId;
    }

    public void setShopkeeperId(String shopkeeperId) {
        this.shopkeeperId = shopkeeperId;
    }

    public String getUnit() {
        if (unit == null || unit.trim().isEmpty()) {
            return "pieces";
        }
        return unit;
    }

    public void setUnit(String unit) {
        this.unit = (unit != null && !unit.trim().isEmpty()) ? unit.trim() : "pieces";
    }
}
