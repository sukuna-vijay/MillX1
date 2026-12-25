package com.example.millx;

import android.content.Intent;
import android.graphics.Color;
import android.os.Bundle;
import android.view.animation.OvershootInterpolator;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;

import com.google.android.material.button.MaterialButton;
import com.google.android.material.card.MaterialCardView;

import java.text.NumberFormat;
import java.util.Locale;

public class OrderConfirmationActivity extends AppCompatActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_order_confirmation);

        int orderId = getIntent().getIntExtra("order_id", 0);
        String orderRef = getIntent().getStringExtra("order_ref");
        if (orderRef == null || orderRef.isEmpty()) {
            orderRef = "ORD-" + orderId;
        }
        String productName = getIntent().getStringExtra("product_name");
        if (productName == null || productName.isEmpty()) productName = "Product";
        int quantity = Math.max(1, getIntent().getIntExtra("quantity", 1));
        String unit = getIntent().getStringExtra("unit");
        if (unit == null || unit.isEmpty()) unit = "Bags";
        double unitPrice = getIntent().getDoubleExtra("unit_price", 0.0);
        double totalAmount = getIntent().getDoubleExtra("total_amount", 0.0);
        String collectionMethod = getIntent().getStringExtra("collection_method");
        if (collectionMethod == null || collectionMethod.isEmpty()) collectionMethod = "Self Pick Up";
        String paymentMethod = getIntent().getStringExtra("payment_method");
        if (paymentMethod == null || paymentMethod.isEmpty()) paymentMethod = "Cash on Pickup";
        String orderStatus = getIntent().getStringExtra("order_status");
        if (orderStatus == null || orderStatus.isEmpty()) orderStatus = "Booked";
        String paymentStatus = getIntent().getStringExtra("payment_status");
        if (paymentStatus == null || paymentStatus.isEmpty()) paymentStatus = "Payment Due";

        MaterialCardView cardIcon = findViewById(R.id.card_status_icon);
        ImageView ivStatusIcon = findViewById(R.id.iv_status_icon);
        TextView tvTitle = findViewById(R.id.tv_confirmation_title);
        TextView tvSubtitle = findViewById(R.id.tv_confirmation_subtitle);
        TextView tvOrderRef = findViewById(R.id.tv_order_ref);

        TextView tvProduct = findViewById(R.id.tv_summary_product);
        TextView tvQuantity = findViewById(R.id.tv_summary_quantity);
        TextView tvUnitPrice = findViewById(R.id.tv_summary_unit_price);
        TextView tvCollection = findViewById(R.id.tv_summary_collection);
        TextView tvPaymentMethod = findViewById(R.id.tv_summary_payment_method);
        TextView tvOrderStatus = findViewById(R.id.tv_summary_order_status);
        TextView tvPaymentStatus = findViewById(R.id.tv_summary_payment_status);
        TextView tvTotalAmount = findViewById(R.id.tv_total_amount);

        TextView tvStep1Desc = findViewById(R.id.tv_step1_desc);
        TextView tvStep2Title = findViewById(R.id.tv_step2_title);
        TextView tvStep3Title = findViewById(R.id.tv_step3_title);

        // Subtle scale animation
        cardIcon.setScaleX(0.6f);
        cardIcon.setScaleY(0.6f);
        cardIcon.setAlpha(0f);
        cardIcon.animate()
                .scaleX(1f)
                .scaleY(1f)
                .alpha(1f)
                .setDuration(420)
                .setInterpolator(new OvershootInterpolator(1.2f))
                .start();

        tvOrderRef.setText("Order #" + orderRef);
        tvProduct.setText(productName);
        tvQuantity.setText(quantity + " " + unit);
        tvUnitPrice.setText(formatInr(unitPrice));
        tvCollection.setText(collectionMethod);
        tvPaymentMethod.setText(paymentMethod);
        tvOrderStatus.setText(orderStatus);
        tvPaymentStatus.setText(paymentStatus);
        tvTotalAmount.setText(formatInr(totalAmount));

        if ("Home Delivery".equalsIgnoreCase(collectionMethod)) {
            tvStep3Title.setText("Out for Delivery");
        } else {
            tvStep3Title.setText("Ready for Pickup");
        }

        if ("Pending Verification".equalsIgnoreCase(paymentStatus)) {
            tvTitle.setText("Payment Submitted!");
            tvTitle.setTextColor(Color.parseColor("#205B36"));
            tvSubtitle.setText("Your order is booked. Admin will verify your UPI payment shortly.");
            tvPaymentStatus.setTextColor(Color.parseColor("#D97706"));
            tvStep1Desc.setText("Payment proof submitted for verification");
            tvStep2Title.setText("Admin Payment Verification");
        } else if ("Rejected".equalsIgnoreCase(paymentStatus)) {
            cardIcon.setCardBackgroundColor(Color.parseColor("#FEE2E2"));
            ivStatusIcon.setColorFilter(Color.parseColor("#DC2626"));
            tvTitle.setText("Payment Verification Failed");
            tvTitle.setTextColor(Color.parseColor("#DC2626"));
            tvSubtitle.setText("Please retry your UPI payment from My Orders.");
            tvPaymentStatus.setTextColor(Color.parseColor("#DC2626"));
        } else if ("Verified".equalsIgnoreCase(paymentStatus)) {
            tvTitle.setText("Booking Confirmed!");
            tvSubtitle.setText("Payment verified and your order is confirmed.");
            tvPaymentStatus.setTextColor(Color.parseColor("#16A34A"));
        } else {
            // Cash on Pickup / Delivery -> Payment Due
            tvTitle.setText("Booking Confirmed!");
            tvSubtitle.setText("Your order has been successfully placed.");
            tvPaymentStatus.setTextColor(Color.parseColor("#D97706"));
        }

        MaterialButton btnViewOrders = findViewById(R.id.btn_view_orders);
        btnViewOrders.setOnClickListener(v -> {
            Intent intent = new Intent(OrderConfirmationActivity.this, MyOrdersActivity.class);
            startActivity(intent);
            finish();
        });

        MaterialButton btnContinue = findViewById(R.id.btn_continue);
        btnContinue.setOnClickListener(v -> {
            Intent intent = new Intent(OrderConfirmationActivity.this, MainActivity.class);
            intent.setFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP);
            startActivity(intent);
            finish();
        });
    }

    private String formatInr(double amount) {
        NumberFormat nf = NumberFormat.getCurrencyInstance(new Locale("en", "IN"));
        return nf.format(amount);
    }
}
