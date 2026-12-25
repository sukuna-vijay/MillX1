package com.example.millx;

import com.google.gson.annotations.SerializedName;

public class AdminOrder {
    @SerializedName("order_id")
    private int orderId;

    @SerializedName("user_name")
    private String userName;

    @SerializedName("user_phone")
    private String userPhone;

    @SerializedName("product_name")
    private String productName;

    @SerializedName("image")
    private String image;

    @SerializedName("quantity")
    private int quantity;

    @SerializedName("order_status")
    private String status;

    @SerializedName("created_at")
    private String date;
    

    @SerializedName("unit")
    private String unit;

    @SerializedName("price")
    private String price;

    public String getPrice() {
        return price;
    }

    public String getUnit() {
        return unit;
    }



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

    @SerializedName("payment_proof_image")
    private String paymentProofImage;

    @SerializedName("payment_rejection_reason")
    private String paymentRejectionReason;

    public String getAddress() { return address; }
    public String getOrderRef() { return orderRef; }
    public double getTotalAmount() { return totalAmount; }
    public String getCollectionMethod() { return collectionMethod; }
    public String getPaymentMethod() { return paymentMethod; }
    public String getPaymentStatus() { return paymentStatus; }
    public void setPaymentStatus(String paymentStatus) { this.paymentStatus = paymentStatus; }
    public String getUpiTxnRef() { return upiTxnRef; }
    public String getPaymentProofImage() { return paymentProofImage; }
    public String getPaymentRejectionReason() { return paymentRejectionReason; }
    public void setPaymentRejectionReason(String reason) { this.paymentRejectionReason = reason; }

    public int getOrderId() {
        return orderId;
    }

    public String getUserName() {
        return userName;
    }

    public String getUserPhone() {
        return userPhone;
    }

    public String getProductName() {
        return productName;
    }

    public String getImage() {
        return image;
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
}
