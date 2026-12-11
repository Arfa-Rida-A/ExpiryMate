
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

public class FirestoreHelper {

    public static final String COLLECTION_USERS = "users";
    public static final String COLLECTION_PRODUCTS = "products";
    public static final String COLLECTION_ORDERS = "orders";

    private static FirestoreHelper instance;
    private FirebaseFirestore db;
    private boolean firebaseAvailable = false;

    private final List<Product> mockProducts = new ArrayList<>();
    private final List<Order> mockOrders = new ArrayList<>();

    private FirestoreHelper() {
        initSampleData();

        try {
            db = FirebaseFirestore.getInstance();
            firebaseAvailable = db != null;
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

    private void initSampleData() {
        mockProducts.add(new Product("p1", "Organic Fresh Milk (1L)",
                4.50, 40.0, 2.70, 10, "2025-05-20", "shop1"));

        mockProducts.add(new Product("p2", "Whole Wheat Bread",
                3.00, 50.0, 1.50, 5, "2025-05-18", "shop1"));

        mockProducts.add(new Product("p3", "Greek Yogurt (500g)",
                5.20, 30.0, 3.64, 8, "2025-05-22", "shop2"));
    }

    public List<Product> getMockProducts() {
        return mockProducts;
    }

    public List<Order> getMockOrders() {
        return mockOrders;
    }

    // USER OPERATIONS

    public void saveUser(User user,
                         OnSuccessListener<Void> successListener,
                         OnFailureListener failureListener) {

        if (user == null || user.getUid() == null || user.getUid().isEmpty()) {
            return;
        }

        if (!isFirebaseAvailable()) {
            if (successListener != null) successListener.onSuccess(null);
            return;
        }

        db.collection(COLLECTION_USERS)
                .document(user.getUid())
                .set(user)
                .addOnSuccessListener(successListener)
                .addOnFailureListener(failureListener);
    }

    // PRODUCT OPERATIONS

    public void addProduct(Product product,
                           OnSuccessListener<DocumentReference> successListener,
                           OnFailureListener failureListener) {

        if (product == null) return;

        if (product.getId() == null || product.getId().isEmpty()) {
            product.setId("p_" + System.currentTimeMillis());
        }

        mockProducts.add(product);

        if (!isFirebaseAvailable()) {
            if (successListener != null) successListener.onSuccess(null);
            return;
        }

        db.collection(COLLECTION_PRODUCTS)
                .add(product)
                .addOnSuccessListener(documentReference -> {
                    String docId = documentReference.getId();
                    product.setId(docId);

                    db.collection(COLLECTION_PRODUCTS)
                            .document(docId)
                            .set(product)
                            .addOnSuccessListener(unused -> {
                                if (successListener != null) {
                                    successListener.onSuccess(documentReference);
                                }
                            })
                            .addOnFailureListener(failureListener);
                })
                .addOnFailureListener(failureListener);
    }

    public void updateProduct(Product product,
                              OnSuccessListener<Void> successListener,
                              OnFailureListener failureListener) {

        if (product == null || product.getId() == null
                || product.getId().isEmpty()) {
            if (failureListener != null) {
                failureListener.onFailure(
                        new IllegalArgumentException("Product ID cannot be null or empty"));
            }
            return;
        }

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
            if (successListener != null) successListener.onSuccess(null);
            return;
        }

        db.collection(COLLECTION_PRODUCTS)
                .document(product.getId())
                .set(product)
                .addOnSuccessListener(successListener)
                .addOnFailureListener(failureListener);
    }

    public void deleteProduct(String productId,
                              OnSuccessListener<Void> successListener,
                              OnFailureListener failureListener) {

        if (productId == null) return;

        for (int i = 0; i < mockProducts.size(); i++) {
            if (productId.equals(mockProducts.get(i).getId())) {
                mockProducts.remove(i);
                break;
            }
        }

        if (!isFirebaseAvailable()) {
            if (successListener != null) successListener.onSuccess(null);
            return;
        }

        db.collection(COLLECTION_PRODUCTS)
                .document(productId)
                .delete()
                .addOnSuccessListener(successListener)
                .addOnFailureListener(failureListener);
    }

    // PRODUCT LISTENERS

    public ListenerRegistration listenAllProducts(
            EventListener<QuerySnapshot> listener) {

        if (!isFirebaseAvailable()) {
            return () -> {};
        }

        return db.collection(COLLECTION_PRODUCTS)
                .addSnapshotListener(listener);
    }

    public ListenerRegistration listenProductsByShopkeeper(
            String shopkeeperId,
            EventListener<QuerySnapshot> listener) {

        if (!isFirebaseAvailable()) {
            return () -> {};
        }

        return db.collection(COLLECTION_PRODUCTS)
                .whereEqualTo("shopkeeperId", shopkeeperId)
                .addSnapshotListener(listener);
    }

    // ORDER OPERATIONS

    public void placeOrder(Order order,
                           OnSuccessListener<DocumentReference> successListener,
                           OnFailureListener failureListener) {

        if (order == null) return;

        if (order.getId() == null || order.getId().isEmpty()) {
            order.setId("o_" + System.currentTimeMillis());
        }

        mockOrders.add(order);
        reduceProductQuantity(order.getProductId(), order.getQuantity());

        if (!isFirebaseAvailable()) {
            if (successListener != null) successListener.onSuccess(null);
            return;
        }

        db.collection(COLLECTION_ORDERS)
                .add(order)
                .addOnSuccessListener(documentReference -> {
                    String orderId = documentReference.getId();
                    order.setId(orderId);

                    db.collection(COLLECTION_ORDERS)
                            .document(orderId)
                            .set(order)
                            .addOnSuccessListener(unused -> {
                                if (successListener != null) {
                                    successListener.onSuccess(documentReference);
                                }
                            })
                            .addOnFailureListener(failureListener);
                })
                .addOnFailureListener(failureListener);
    }

    public void placeOrderWithStockCheck(
            Order order,
            OnSuccessListener<DocumentReference> successListener,
            OnFailureListener failureListener) {

        if (order == null) return;

        for (Product product : mockProducts) {
            if (product.getId() != null
                    && product.getId().equals(order.getProductId())) {

                if (product.getQuantity() < order.getQuantity()) {
                    if (failureListener != null) {
                        failureListener.onFailure(
                                new Exception("Insufficient stock available."));
                    }
                    return;
                }
                break;
            }
        }

        if (!isFirebaseAvailable()) {
            placeOrder(order, successListener, failureListener);
            return;
        }

        DocumentReference productRef = db.collection(COLLECTION_PRODUCTS)
                .document(order.getProductId());

        DocumentReference newOrderRef = db.collection(COLLECTION_ORDERS)
                .document();

        order.setId(newOrderRef.getId());

        db.runTransaction(transaction -> {
            com.google.firebase.firestore.DocumentSnapshot snapshot =
                    transaction.get(productRef);

            if (!snapshot.exists()) {
                throw new Exception("Product is no longer available.");
            }

            Long quantity = snapshot.getLong("quantity");
            int availableQuantity = quantity != null ? quantity.intValue() : 0;

            if (availableQuantity < order.getQuantity()) {
                throw new Exception("Insufficient stock available.");
            }

            transaction.update(productRef, "quantity",
                    availableQuantity - order.getQuantity());

            transaction.set(newOrderRef, order);

            return newOrderRef;
        }).addOnSuccessListener(documentReference -> {
            updateLocalMockStock(order.getProductId(), order.getQuantity());
            mockOrders.add(order);

            if (successListener != null) {
                successListener.onSuccess(documentReference);
            }
        }).addOnFailureListener(failureListener);
    }

    private void updateLocalMockStock(String productId, int orderedQty) {
        if (productId == null) return;

        for (Product product : mockProducts) {
            if (productId.equals(product.getId())) {
                product.setQuantity(
                        Math.max(0, product.getQuantity() - orderedQty));
                break;
            }
        }
    }

    public void reduceProductQuantity(String productId, int orderedQty) {
        if (productId == null || productId.isEmpty()) return;

        updateLocalMockStock(productId, orderedQty);

        if (!isFirebaseAvailable()) return;

        db.collection(COLLECTION_PRODUCTS)
                .document(productId)
                .get()
                .addOnSuccessListener(snapshot -> {
                    if (snapshot.exists()) {
                        Product product = snapshot.toObject(Product.class);

                        if (product != null) {
                            int newQuantity = Math.max(
                                    0, product.getQuantity() - orderedQty);

                            db.collection(COLLECTION_PRODUCTS)
                                    .document(productId)
                                    .update("quantity", newQuantity);
                        }
                    }
                });
    }

    // ORDER LISTENERS

    public ListenerRegistration listenOrdersForCustomer(
            String customerId,
            EventListener<QuerySnapshot> listener) {

        if (!isFirebaseAvailable()) {
            return () -> {};
        }

        return db.collection(COLLECTION_ORDERS)
                .whereEqualTo("customerId", customerId)
                .addSnapshotListener(listener);
    }

    public ListenerRegistration listenOrdersForShopkeeper(
            String shopkeeperId,
            EventListener<QuerySnapshot> listener) {

        if (!isFirebaseAvailable()) {
            return () -> {};
        }

        return db.collection(COLLECTION_ORDERS)
                .whereEqualTo("shopkeeperId", shopkeeperId)
                .addSnapshotListener(listener);
    }
}
