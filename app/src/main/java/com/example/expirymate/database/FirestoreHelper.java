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
 * Member 4 Database & Order Management Helper.
 * Handles Firebase Firestore operations for Users, Products, and Orders.
 * Also includes mock data fallback capability for offline/pre-Firebase development.
 */
public class FirestoreHelper {

    public static final String COLLECTION_USERS = "users";
    public static final String COLLECTION_PRODUCTS = "products";
    public static final String COLLECTION_ORDERS = "orders";

    private static FirestoreHelper instance;
    private final FirebaseFirestore db;

    // In-memory fallback sample storage if Firebase is not yet connected
    private final List<Product> mockProducts = new ArrayList<>();
    private final List<Order> mockOrders = new ArrayList<>();

    private FirestoreHelper() {
        FirebaseFirestore firestoreInstance = null;
        try {
            firestoreInstance = FirebaseFirestore.getInstance();
        } catch (Exception e) {
            firestoreInstance = null;
        }
        db = firestoreInstance;
        initSampleData();
    }

    public static synchronized FirestoreHelper getInstance() {
        if (instance == null) {
            instance = new FirestoreHelper();
        }
        return instance;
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
        if (db == null) {
            if (successListener != null) successListener.onSuccess(null);
            return;
        }
        db.collection(COLLECTION_USERS)
                .document(user.getUid())
                .set(user)
                .addOnSuccessListener(successListener)
                .addOnFailureListener(failureListener);
    }

    // ==========================================
    // PRODUCT OPERATIONS
    // ==========================================

    /**
     * Add a new product to Firestore.
     */
    public void addProduct(Product product, OnSuccessListener<DocumentReference> successListener, OnFailureListener failureListener) {
        if (product.getId() == null || product.getId().isEmpty()) {
            product.setId("p_" + System.currentTimeMillis());
        }
        // Also add to local mock list for immediate fallback preview
        mockProducts.add(product);

        if (db == null) {
            if (successListener != null) successListener.onSuccess(null);
            return;
        }

        db.collection(COLLECTION_PRODUCTS)
                .add(product)
                .addOnSuccessListener(documentReference -> {
                    // Update document ID back into product
                    String docId = documentReference.getId();
                    product.setId(docId);
                    db.collection(COLLECTION_PRODUCTS).document(docId).set(product);

                    if (successListener != null) {
                        successListener.onSuccess(documentReference);
                    }
                })
                .addOnFailureListener(failureListener);
    }

    /**
     * Listen for all products (Customer Dashboard).
     */
    public ListenerRegistration listenAllProducts(EventListener<QuerySnapshot> listener) {
        if (db == null) return null;
        return db.collection(COLLECTION_PRODUCTS)
                .addSnapshotListener(listener);
    }

    /**
     * Listen for products owned by a specific shopkeeper (Shopkeeper Dashboard).
     */
    public ListenerRegistration listenProductsByShopkeeper(String shopkeeperId, EventListener<QuerySnapshot> listener) {
        if (db == null) return null;
        return db.collection(COLLECTION_PRODUCTS)
                .whereEqualTo("shopkeeperId", shopkeeperId)
                .addSnapshotListener(listener);
    }

    /**
     * Delete a product by document ID.
     */
    public void deleteProduct(String productId, OnSuccessListener<Void> successListener, OnFailureListener failureListener) {
        // Remove from local mock
        for (int i = 0; i < mockProducts.size(); i++) {
            if (mockProducts.get(i).getId() != null && mockProducts.get(i).getId().equals(productId)) {
                mockProducts.remove(i);
                break;
            }
        }

        if (db == null) {
            if (successListener != null) successListener.onSuccess(null);
            return;
        }

        db.collection(COLLECTION_PRODUCTS)
                .document(productId)
                .delete()
                .addOnSuccessListener(successListener)
                .addOnFailureListener(failureListener);
    }

    // ==========================================
    // ORDER & INVENTORY MANAGEMENT
    // ==========================================

    /**
     * Customer places an order and reduces stock quantity.
     */
    public void placeOrder(Order order, OnSuccessListener<DocumentReference> successListener, OnFailureListener failureListener) {
        if (order.getId() == null || order.getId().isEmpty()) {
            order.setId("order_" + System.currentTimeMillis());
        }
        mockOrders.add(order);
        reduceProductQuantity(order.getProductId(), order.getQuantity());

        if (db == null) {
            if (successListener != null) successListener.onSuccess(null);
            return;
        }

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
                .addOnFailureListener(failureListener);
    }

    /**
     * Atomic order placement with stock availability check.
     */
    public void placeOrderWithStockCheck(Order order, OnSuccessListener<DocumentReference> successListener, OnFailureListener failureListener) {
        // First check mock products memory list
        for (Product p : mockProducts) {
            if (p.getId() != null && p.getId().equals(order.getProductId())) {
                if (p.getQuantity() < order.getQuantity()) {
                    if (failureListener != null) {
                        failureListener.onFailure(new Exception("Selected quantity exceeds available stock (" + p.getQuantity() + " remaining)."));
                    }
                    return;
                }
            }
        }

        if (db == null) {
            placeOrder(order, successListener, failureListener);
            return;
        }

        DocumentReference productRef = db.collection(COLLECTION_PRODUCTS).document(order.getProductId());
        DocumentReference newOrderRef = db.collection(COLLECTION_ORDERS).document();
        order.setId(newOrderRef.getId());

        db.runTransaction(transaction -> {
            com.google.firebase.firestore.DocumentSnapshot productSnap = transaction.get(productRef);
            if (!productSnap.exists()) {
                throw new com.google.firebase.firestore.FirebaseFirestoreException(
                        "Product is no longer available in store.",
                        com.google.firebase.firestore.FirebaseFirestoreException.Code.NOT_FOUND
                );
            }

            Long currentQtyLong = productSnap.getLong("quantity");
            int currentQty = currentQtyLong != null ? currentQtyLong.intValue() : 0;

            if (currentQty < order.getQuantity()) {
                throw new com.google.firebase.firestore.FirebaseFirestoreException(
                        "Insufficient stock available. Remaining: " + currentQty,
                        com.google.firebase.firestore.FirebaseFirestoreException.Code.ABORTED
                );
            }

            // Reduce stock atomically in transaction
            transaction.update(productRef, "quantity", currentQty - order.getQuantity());

            // Save order atomically in transaction
            transaction.set(newOrderRef, order);

            return newOrderRef;
        }).addOnSuccessListener(docRef -> {
            // Update local in-memory mock stock representation only
            // (Note: stock was already updated in Firestore inside the atomic transaction above)
            updateLocalMockStock(order.getProductId(), order.getQuantity());
            mockOrders.add(order);

            if (successListener != null) {
                successListener.onSuccess(docRef);
            }
        }).addOnFailureListener(failureListener);
    }

    /**
     * Helper to update local in-memory mock stock representation.
     */
    private void updateLocalMockStock(String productId, int orderedQty) {
        if (productId == null || productId.isEmpty()) return;
        for (Product p : mockProducts) {
            if (p.getId() != null && p.getId().equals(productId)) {
                int newQty = Math.max(0, p.getQuantity() - orderedQty);
                p.setQuantity(newQty);
                break;
            }
        }
    }

    /**
     * Reduce product quantity in Firestore inventory.
     */
    public void reduceProductQuantity(String productId, int orderedQty) {
        if (productId == null || productId.isEmpty()) return;

        updateLocalMockStock(productId, orderedQty);

        if (db == null) return;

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
    }

    /**
     * Listen for orders placed by a specific customer.
     */
    public ListenerRegistration listenOrdersForCustomer(String customerId, EventListener<QuerySnapshot> listener) {
        if (db == null) return null;
        return db.collection(COLLECTION_ORDERS)
                .whereEqualTo("customerId", customerId)
                .addSnapshotListener(listener);
    }

    /**
     * Listen for incoming orders for a specific shopkeeper.
     */
    public ListenerRegistration listenOrdersForShopkeeper(String shopkeeperId, EventListener<QuerySnapshot> listener) {
        if (db == null) return null;
        return db.collection(COLLECTION_ORDERS)
                .whereEqualTo("shopkeeperId", shopkeeperId)
                .addSnapshotListener(listener);
    }
}
