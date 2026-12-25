package com.example.millx;

import com.google.gson.annotations.SerializedName;

public class OrderRequest {
    @SerializedName("product_id")
    private int productId;

    @SerializedName("quantity")
    private int quantity;

    @SerializedName("total_price")
    private double totalPrice;

    @SerializedName("address")
    private String address;

    @SerializedName("collection_method")
    private String collectionMethod;

    @SerializedName("payment_method")
    private String paymentMethod;

    public OrderRequest(int productId, int quantity, double totalPrice, String address) {
        this.productId = productId;
        this.quantity = quantity;
        this.totalPrice = totalPrice;
        this.address = address;
        this.collectionMethod = (address != null && !address.trim().isEmpty()) ? "Home Delivery" : "Self Pick Up";
        this.paymentMethod = (address != null && !address.trim().isEmpty()) ? "Cash on Delivery" : "Cash on Pickup";
    }

    public OrderRequest(int productId, int quantity, double totalPrice, String address, String collectionMethod, String paymentMethod) {
        this.productId = productId;
        this.quantity = quantity;
        this.totalPrice = totalPrice;
        this.address = address;
        this.collectionMethod = collectionMethod;
        this.paymentMethod = paymentMethod;
    }

    public String getAddress() { return address; }
    public void setAddress(String address) { this.address = address; }

    public int getQuantity() { return quantity; }
    public void setQuantity(int quantity) { this.quantity = quantity; }

    public double getTotalPrice() { return totalPrice; }
    public void setTotalPrice(double totalPrice) { this.totalPrice = totalPrice; }

    public String getCollectionMethod() { return collectionMethod; }
    public String getPaymentMethod() { return paymentMethod; }
}
