package com.example.expirymate.model;

import java.io.Serializable;

/**
 * Data model for Users (Shopkeeper or Customer).
 * Compatible with Firebase Firestore deserialization.
 */
public class User implements Serializable {

    private String uid;
    private String name;
    private String email;
    private String role; // "shopkeeper" or "customer"

    // Required empty constructor for Firebase Firestore
    public User() {
    }

    public User(String uid, String name, String email, String role) {
        this.uid = uid;
        this.name = name;
        this.email = email;
        this.role = role;
    }

    public String getUid() {
        return uid;
    }

    public void setUid(String uid) {
        this.uid = uid;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public String getRole() {
        return role;
    }

    public void setRole(String role) {
        this.role = role;
    }
}
