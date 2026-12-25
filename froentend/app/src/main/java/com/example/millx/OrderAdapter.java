package com.example.millx;

import android.content.Context;
import android.content.Intent;
import android.content.res.ColorStateList;
import android.graphics.Color;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.bumptech.glide.Glide;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.imageview.ShapeableImageView;

import java.text.NumberFormat;
import java.util.List;
import java.util.Locale;

public class OrderAdapter extends RecyclerView.Adapter<OrderAdapter.ViewHolder> {

    public interface OnOrderCancelListener {
        void onCancelClick(Order order);
    }

    private final Context context;
    private final List<Order> orderList;
    private final OnOrderCancelListener cancelListener;

    public OrderAdapter(Context context, List<Order> orderList, OnOrderCancelListener cancelListener) {
        this.context = context;
        this.orderList = orderList;
        this.cancelListener = cancelListener;
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(context).inflate(R.layout.item_my_order, parent, false);
        return new ViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        Order order = orderList.get(position);
        String displayRef = (order.getOrderRef() != null && !order.getOrderRef().isEmpty())
                ? "Order #" + order.getOrderRef()
                : "Order #" + order.getOrderId();
        holder.orderId.setText(displayRef);
        holder.productName.setText(order.getProductName());
        holder.date.setText(order.getDate());

        // Order Status formatting
        String rawStatus = order.getStatus() != null ? order.getStatus().trim() : "";
        boolean isCancelled = "cancelled".equalsIgnoreCase(rawStatus) || "rejected".equalsIgnoreCase(rawStatus);
        if ("booked".equalsIgnoreCase(rawStatus) || "confirmed".equalsIgnoreCase(rawStatus) || rawStatus.isEmpty()) {
            holder.status.setText("Booked");
            holder.status.setTextColor(Color.parseColor("#16A34A"));
            holder.status.setBackgroundTintList(ColorStateList.valueOf(Color.parseColor("#DCFCE7")));
            holder.btnCancel.setVisibility(View.VISIBLE);
        } else if ("processing".equalsIgnoreCase(rawStatus) || "milling".equalsIgnoreCase(rawStatus)) {
            holder.status.setText(rawStatus);
            holder.status.setTextColor(Color.parseColor("#3182CE"));
            holder.status.setBackgroundTintList(ColorStateList.valueOf(Color.parseColor("#EBF8FF")));
            holder.btnCancel.setVisibility(View.VISIBLE);
        } else if (isCancelled) {
            holder.status.setText("Cancelled");
            holder.status.setTextColor(Color.parseColor("#DC2626"));
            holder.status.setBackgroundTintList(ColorStateList.valueOf(Color.parseColor("#FEE2E2")));
            holder.btnCancel.setVisibility(View.GONE);
        } else {
            holder.status.setText(rawStatus);
            holder.status.setTextColor(Color.parseColor("#718096"));
            holder.status.setBackgroundTintList(ColorStateList.valueOf(Color.parseColor("#F7FAFC")));
            holder.btnCancel.setVisibility(View.GONE);
        }

        // Price & Quantity
        double computedTotal = order.getTotalAmount();
        try {
            double unitPrice = order.getPrice() != null ? Double.parseDouble(order.getPrice()) : 0.0;
            if (computedTotal <= 0) {
                computedTotal = unitPrice * order.getQuantity();
            }
            holder.totalPrice.setText(formatInr(computedTotal));
            holder.quantity.setText("Qty: " + order.getQuantity() + " (" + formatInr(unitPrice) + " / " + (order.getUnit() != null ? order.getUnit() : "unit") + ")");
        } catch (Exception e) {
            holder.totalPrice.setText("₹-");
            holder.quantity.setText("Qty: " + order.getQuantity());
        }

        // Payment Method & Status
        String payMethod = (order.getPaymentMethod() != null && !order.getPaymentMethod().isEmpty())
                ? order.getPaymentMethod() : "Cash on Pickup";
        String payStatus = (order.getPaymentStatus() != null && !order.getPaymentStatus().isEmpty())
                ? order.getPaymentStatus() : "Payment Due";
        if (holder.tvPaymentMethod != null) {
            holder.tvPaymentMethod.setText(payMethod);
        }
        if (holder.tvPaymentStatus != null) {
            holder.tvPaymentStatus.setText(payStatus);
            if ("Verified".equalsIgnoreCase(payStatus)) {
                holder.tvPaymentStatus.setTextColor(Color.parseColor("#16A34A"));
                holder.tvPaymentStatus.setBackgroundTintList(ColorStateList.valueOf(Color.parseColor("#DCFCE7")));
            } else if ("Rejected".equalsIgnoreCase(payStatus)) {
                holder.tvPaymentStatus.setTextColor(Color.parseColor("#DC2626"));
                holder.tvPaymentStatus.setBackgroundTintList(ColorStateList.valueOf(Color.parseColor("#FEE2E2")));
            } else {
                holder.tvPaymentStatus.setTextColor(Color.parseColor("#D97706"));
                holder.tvPaymentStatus.setBackgroundTintList(ColorStateList.valueOf(Color.parseColor("#FEF3C7")));
            }
        }

        if (holder.tvRejectionReason != null) {
            if (!isCancelled && "Rejected".equalsIgnoreCase(payStatus)
                    && order.getPaymentRejectionReason() != null && !order.getPaymentRejectionReason().trim().isEmpty()) {
                holder.tvRejectionReason.setVisibility(View.VISIBLE);
                holder.tvRejectionReason.setText("Reason: " + order.getPaymentRejectionReason());
            } else {
                holder.tvRejectionReason.setVisibility(View.GONE);
            }
        }

        if (holder.btnRetryPayment != null) {
            if (!isCancelled && "Rejected".equalsIgnoreCase(payStatus)) {
                holder.btnRetryPayment.setVisibility(View.VISIBLE);
                final double finalTotal = computedTotal;
                holder.btnRetryPayment.setOnClickListener(v -> {
                    Intent intent = new Intent(context, UpiPaymentActivity.class);
                    intent.putExtra("existing_order_id", order.getOrderId());
                    intent.putExtra("product_name", order.getProductName());
                    intent.putExtra("product_unit", order.getUnit() != null ? order.getUnit() : "Bags");
                    intent.putExtra("quantity", order.getQuantity());
                    intent.putExtra("total_price", finalTotal);
                    intent.putExtra("collection_method", order.getCollectionMethod() != null ? order.getCollectionMethod() : "Self Pick Up");
                    context.startActivity(intent);
                });
            } else {
                holder.btnRetryPayment.setVisibility(View.GONE);
            }
        }

        holder.btnCancel.setOnClickListener(v -> {
            if (cancelListener != null) {
                cancelListener.onCancelClick(order);
            }
        });

        String imageUrl = ApiClient.BASE_URL + (order.getImage() != null ? order.getImage().replace("../", "") : "");
        Glide.with(context)
                .load(imageUrl)
                .placeholder(R.drawable.logo)
                .error(R.drawable.logo)
                .into(holder.image);
    }

    private String formatInr(double amount) {
        return NumberFormat.getCurrencyInstance(new Locale("en", "IN")).format(amount);
    }

    @Override
    public int getItemCount() {
        return orderList.size();
    }

    public static class ViewHolder extends RecyclerView.ViewHolder {
        TextView orderId, status, date, productName, quantity, totalPrice;
        TextView tvPaymentMethod, tvPaymentStatus, tvRejectionReason;
        ShapeableImageView image;
        MaterialButton btnCancel, btnRetryPayment;

        public ViewHolder(@NonNull View itemView) {
            super(itemView);
            orderId = itemView.findViewById(R.id.tv_order_id);
            status = itemView.findViewById(R.id.tv_order_status);
            date = itemView.findViewById(R.id.tv_order_date);
            productName = itemView.findViewById(R.id.tv_product_name);
            quantity = itemView.findViewById(R.id.tv_quantity);
            totalPrice = itemView.findViewById(R.id.tv_total_price);
            image = itemView.findViewById(R.id.img_order_product);
            btnCancel = itemView.findViewById(R.id.btn_cancel_order);
            tvPaymentMethod = itemView.findViewById(R.id.tv_payment_method);
            tvPaymentStatus = itemView.findViewById(R.id.tv_payment_status);
            tvRejectionReason = itemView.findViewById(R.id.tv_payment_rejection_reason);
            btnRetryPayment = itemView.findViewById(R.id.btn_retry_payment);
        }
    }
}
