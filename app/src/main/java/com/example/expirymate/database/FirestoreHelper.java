package com.example.expirymate.database;

import com.example.expirymate.model.Order;
import com.example.expirymate.model.Product;
import com.example.expirymate.model.User;
import com.google.android.gms.tasks.OnFailureListener;
import com.google.android.gms.tasks.OnSuccessListener;
import com.google.firebase.firestore.DocumentReference;
import com.google.firebase.firestore.EventListener;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.ListenerRegistration;
import com.google.firebase.firestore.QuerySnapshot;

import java.util.ArrayList;
import java.util.List;

/**
 * Database & Order Management Helper.
 * Handles Firebase Firestore operations for Users, Products, and Orders.
 * Features safe fallback to in-memory mock storage when Firebase is not configured.
 */
public class FirestoreHelper {

    public static final String COLLECTION_USERS = "users";
    public static final String COLLECTION_PRODUCTS = "products";
    public static final String COLLECTION_ORDERS = "orders";

    private static FirestoreHelper instance;
    private FirebaseFirestore db;
    private boolean firebaseAvailable = false;

    // In-memory fallback sample storage if Firebase is not connected
    private final List<Product> mockProducts = new ArrayList<>();
    private final List<Order> mockOrders = new ArrayList<>();

    private FirestoreHelper() {
        initSampleData();
        try {
            db = FirebaseFirestore.getInstance();
            firebaseAvailable = (db != null);
        } catch (Throwable t) {
            db = null;
            firebaseAvailable = false;
        }
    }

    public static synchronized FirestoreHelper getInstance() {
        if (instance == null) {
            instance = new FirestoreHelper();
        }
        return instance;
    }

    public boolean isFirebaseAvailable() {
        return firebaseAvailable && db != null;
    }

    public FirebaseFirestore getDb() {
        return db;
    }

    // Initialize mock sample data for testing screens before Firebase setup
    private void initSampleData() {
        mockProducts.add(new Product("p1", "Organic Fresh Milk (1L)", 4.50, 40.0, 2.70, 10, "2025-05-20", "shop1"));
        mockProducts.add(new Product("p2", "Whole Wheat Bread", 3.00, 50.0, 1.50, 5, "2025-05-18", "shop1"));
        mockProducts.add(new Product("p3", "Greek Yogurt (500g)", 5.20, 30.0, 3.64, 8, "2025-05-22", "shop2"));
    }

    public List<Product> getMockProducts() {
        return mockProducts;
    }

    public List<Order> getMockOrders() {
        return mockOrders;
    }

    // ==========================================
    // USER OPERATIONS
    // ==========================================

    public void saveUser(User user, OnSuccessListener<Void> successListener, OnFailureListener failureListener) {
        if (user == null || user.getUid() == null || user.getUid().isEmpty()) {
            return;
        }

        if (!isFirebaseAvailable()) {
            if (successListener != null) {
                successListener.onSuccess(null);
            }
            return;
        }

        try {
            db.collection(COLLECTION_USERS)
                    .document(user.getUid())
                    .set(user)
                    .addOnSuccessListener(successListener)
                    .addOnFailureListener(failureListener);
        } catch (Exception e) {
            if (failureListener != null) {
                failureListener.onFailure(e);
            } else if (successListener != null) {
                successListener.onSuccess(null);
            }
        }
    }

    // ==========================================
    // PRODUCT OPERATIONS
    // ==========================================

    /**
     * Add a new product to Firestore or local mock storage.
     */
    public void addProduct(Product product, OnSuccessListener<DocumentReference> successListener, OnFailureListener failureListener) {
        if (product == null) return;

        if (product.getId() == null || product.getId().isEmpty()) {
            product.setId("p_" + System.currentTimeMillis());
        }

        // Add to local mock list for fallback preview
        mockProducts.add(product);

        if (!isFirebaseAvailable()) {
            if (successListener != null) {
                successListener.onSuccess(null);
            }
            return;
        }

        try {
            db.collection(COLLECTION_PRODUCTS)
                    .add(product)
                    .addOnSuccessListener(documentReference -> {
                        String docId = documentReference.getId();
                        product.setId(docId);
                        db.collection(COLLECTION_PRODUCTS).document(docId).set(product);

                        if (successListener != null) {
                            successListener.onSuccess(documentReference);
                        }
                    })
                    .addOnFailureListener(e -> {
                        if (failureListener != null) {
                            failureListener.onFailure(e);
                        } else if (successListener != null) {
                            successListener.onSuccess(null);
                        }
                    });
        } catch (Exception e) {
            if (successListener != null) {
                successListener.onSuccess(null);
            }
        }
    }

    /**
     * Listen for all products (Customer Dashboard).
     */
    public ListenerRegistration listenAllProducts(EventListener<QuerySnapshot> listener) {
        if (!isFirebaseAvailable()) {
            return () -> {};
        }
        try {
            return db.collection(COLLECTION_PRODUCTS).addSnapshotListener(listener);
        } catch (Exception e) {
            return () -> {};
        }
    }

    /**
     * Listen for products owned by a specific shopkeeper (Shopkeeper Dashboard).
     */
    public ListenerRegistration listenProductsByShopkeeper(String shopkeeperId, EventListener<QuerySnapshot> listener) {
        if (!isFirebaseAvailable()) {
            return () -> {};
        }
        try {
            return db.collection(COLLECTION_PRODUCTS)
                    .whereEqualTo("shopkeeperId", shopkeeperId)
                    .addSnapshotListener(listener);
        } catch (Exception e) {
            return () -> {};
        }
    }

    /**
     * Delete a product by document ID.
     */
    public void deleteProduct(String productId, OnSuccessListener<Void> successListener, OnFailureListener failureListener) {
        if (productId != null) {
            for (int i = 0; i < mockProducts.size(); i++) {
                if (productId.equals(mockProducts.get(i).getId())) {
                    mockProducts.remove(i);
                    break;
                }
            }
        }

        if (!isFirebaseAvailable() || productId == null) {
            if (successListener != null) {
                successListener.onSuccess(null);
            }
            return;
        }

        try {
            db.collection(COLLECTION_PRODUCTS)
                    .document(productId)
                    .delete()
                    .addOnSuccessListener(successListener)
                    .addOnFailureListener(e -> {
                        if (failureListener != null) {
                            failureListener.onFailure(e);
                        } else if (successListener != null) {
                            successListener.onSuccess(null);
                        }
                    });
        } catch (Exception e) {
            if (successListener != null) {
                successListener.onSuccess(null);
            }
        }
    }

    /**
     * Update an existing product in Firestore and local mock storage.
     */
    public void updateProduct(Product product, OnSuccessListener<Void> successListener, OnFailureListener failureListener) {
        if (product == null || product.getId() == null || product.getId().isEmpty()) {
            if (failureListener != null) {
                failureListener.onFailure(new IllegalArgumentException("Product ID cannot be null or empty"));
            }
            return;
        }

        // Update in local mock list
        boolean found = false;
        for (int i = 0; i < mockProducts.size(); i++) {
            if (product.getId().equals(mockProducts.get(i).getId())) {
                mockProducts.set(i, product);
                found = true;
                break;
            }
        }
        if (!found) {
            mockProducts.add(product);
        }

        if (!isFirebaseAvailable()) {
            if (successListener != null) {
                successListener.onSuccess(null);
            }
            return;
        }

        try {
            db.collection(COLLECTION_PRODUCTS)
                    .document(product.getId())
                    .set(product)
                    .addOnSuccessListener(successListener)
                    .addOnFailureListener(e -> {
                        if (failureListener != null) {
                            failureListener.onFailure(e);
                        } else if (successListener != null) {
                            successListener.onSuccess(null);
                        }
                    });
        } catch (Exception e) {
            if (successListener != null) {
                successListener.onSuccess(null);
            }
        }
    }

    // ==========================================
    // ORDER & INVENTORY MANAGEMENT
    // ==========================================

    /**
     * Customer places an order and reduces stock quantity.
     */
    public void placeOrder(Order order, OnSuccessListener<DocumentReference> successListener, OnFailureListener failureListener) {
        if (order == null) return;
        if (order.getId() == null || order.getId().isEmpty()) {
            order.setId("o_" + System.currentTimeMillis());
        }

        mockOrders.add(order);
        reduceProductQuantity(order.getProductId(), order.getQuantity());

        if (!isFirebaseAvailable()) {
            if (successListener != null) {
                successListener.onSuccess(null);
            }
            return;
        }

        try {
            db.collection(COLLECTION_ORDERS)
                    .add(order)
                    .addOnSuccessListener(documentReference -> {
                        String orderId = documentReference.getId();
                        order.setId(orderId);
                        db.collection(COLLECTION_ORDERS).document(orderId).set(order);

                        if (successListener != null) {
                            successListener.onSuccess(documentReference);
                        }
                    })
                    .addOnFailureListener(e -> {
                        if (failureListener != null) {
                            failureListener.onFailure(e);
                        } else if (successListener != null) {
                            successListener.onSuccess(null);
                        }
                    });
        } catch (Exception e) {
            if (successListener != null) {
                successListener.onSuccess(null);
            }
        }
    }

    /**
     * Reduce product quantity in Firestore inventory.
     */
    public void reduceProductQuantity(String productId, int orderedQty) {
        if (productId == null || productId.isEmpty()) return;

        for (Product p : mockProducts) {
            if (productId.equals(p.getId())) {
                p.setQuantity(Math.max(0, p.getQuantity() - orderedQty));
                break;
            }
        }

        if (!isFirebaseAvailable()) return;

        try {
            db.collection(COLLECTION_PRODUCTS)
                    .document(productId)
                    .get()
                    .addOnSuccessListener(documentSnapshot -> {
                        if (documentSnapshot.exists()) {
                            Product product = documentSnapshot.toObject(Product.class);
                            if (product != null) {
                                int newQty = Math.max(0, product.getQuantity() - orderedQty);
                                db.collection(COLLECTION_PRODUCTS)
                                        .document(productId)
                                        .update("quantity", newQty);
                            }
                        }
                    });
        } catch (Exception ignored) {}
    }

    /**
     * Listen for orders placed by a specific customer.
     */
    public ListenerRegistration listenOrdersForCustomer(String customerId, EventListener<QuerySnapshot> listener) {
        if (!isFirebaseAvailable()) {
            return () -> {};
        }
        try {
            return db.collection(COLLECTION_ORDERS)
                    .whereEqualTo("customerId", customerId)
                    .addSnapshotListener(listener);
        } catch (Exception e) {
            return () -> {};
        }
    }

    /**
     * Listen for incoming orders for a specific shopkeeper.
     */
    public ListenerRegistration listenOrdersForShopkeeper(String shopkeeperId, EventListener<QuerySnapshot> listener) {
        if (!isFirebaseAvailable()) {
            return () -> {};
        }
        try {
            return db.collection(COLLECTION_ORDERS)
                    .whereEqualTo("shopkeeperId", shopkeeperId)
                    .addSnapshotListener(listener);
        } catch (Exception e) {
            return () -> {};
        }
    }
}
