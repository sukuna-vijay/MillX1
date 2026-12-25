package com.example.millx;

import com.google.gson.annotations.SerializedName;

public class Order {
    @SerializedName("order_id")
    private int orderId;

    @SerializedName("product_name")
    private String productName;

    @SerializedName("quantity")
    private int quantity;

    @SerializedName("order_status")
    private String status;

    @SerializedName("created_at")
    private String date;

    @SerializedName("image")
    private String image;

    @SerializedName("price")
    private String price;

    @SerializedName("address")
    private String address;

    @SerializedName("order_ref")
    private String orderRef;

    @SerializedName("total_amount")
    private double totalAmount;

    @SerializedName("collection_method")
    private String collectionMethod;

    @SerializedName("payment_method")
    private String paymentMethod;

    @SerializedName("payment_status")
    private String paymentStatus;

    @SerializedName("upi_txn_ref")
    private String upiTxnRef;

    @SerializedName("payment_rejection_reason")
    private String paymentRejectionReason;

    public String getAddress() {
        return address;
    }

    public String getOrderRef() { return orderRef; }
    public double getTotalAmount() { return totalAmount; }
    public String getCollectionMethod() { return collectionMethod; }
    public String getPaymentMethod() { return paymentMethod; }
    public String getPaymentStatus() { return paymentStatus; }
    public String getUpiTxnRef() { return upiTxnRef; }
    public String getPaymentRejectionReason() { return paymentRejectionReason; }

    @SerializedName("unit")
    private String unit;

    public int getOrderId() {
        return orderId;
    }

    public String getProductName() {
        return productName;
    }

    public int getQuantity() {
        return quantity;
    }

    public String getStatus() {
        return status;
    }

    public String getDate() {
        return date;
    }

    public String getImage() {
        return image;
    }

    public String getPrice() {
        return price;
    }

    public String getUnit() {
        return unit;
    }
}
