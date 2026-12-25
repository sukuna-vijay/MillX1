package com.example.millx;

import android.app.AlertDialog;
import android.content.Context;
import android.content.res.ColorStateList;
import android.graphics.Color;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.bumptech.glide.Glide;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.imageview.ShapeableImageView;

import org.json.JSONObject;

import java.text.NumberFormat;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import okhttp3.ResponseBody;
import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class AdminOrderAdapter extends RecyclerView.Adapter<AdminOrderAdapter.ViewHolder> {

    private final Context context;
    private List<AdminOrder> orderList;
    private boolean selectionMode = false;
    private final java.util.Set<Integer> selectedOrderIds = new java.util.HashSet<>();
    private final ApiService apiService;

    public AdminOrderAdapter(Context context, List<AdminOrder> orderList) {
        this.context = context;
        this.orderList = orderList != null ? orderList : new ArrayList<>();
        this.apiService = ApiClient.getClient().create(ApiService.class);
    }

    public void setSelectionMode(boolean enabled) {
        this.selectionMode = enabled;
        if (!enabled) {
            selectedOrderIds.clear();
        }
        notifyDataSetChanged();
    }

    public boolean isSelectionMode() {
        return selectionMode;
    }

    public List<Integer> getSelectedOrderIds() {
        return new ArrayList<>(selectedOrderIds);
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(context).inflate(R.layout.item_admin_order, parent, false);
        return new ViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        AdminOrder order = orderList.get(position);

        holder.userName.setText(order.getUserName() != null && !order.getUserName().isEmpty() ? order.getUserName() : "Customer");
        holder.userPhone.setText(order.getUserPhone() != null && !order.getUserPhone().isEmpty() ? order.getUserPhone() : "No phone");
        String displayRef = (order.getOrderRef() != null && !order.getOrderRef().isEmpty())
                ? "#" + order.getOrderRef()
                : "#ORD-" + order.getOrderId();
        holder.orderId.setText(displayRef);
        holder.orderDate.setText(order.getDate() != null ? order.getDate() : "");
        holder.productName.setText(order.getProductName() != null && !order.getProductName().isEmpty() ? order.getProductName() : "Product");

        String unitText = (order.getUnit() != null && !order.getUnit().isEmpty()) ? order.getUnit() : "Bags";
        try {
            double unitPrice = order.getPrice() != null ? Double.parseDouble(order.getPrice()) : 0.0;
            double total = order.getTotalAmount() > 0 ? order.getTotalAmount() : unitPrice * order.getQuantity();
            holder.totalPrice.setText(formatInr(total));
            holder.quantity.setText("Qty: " + order.getQuantity() + " " + unitText + " (" + formatInr(unitPrice) + ")");
        } catch (Exception e) {
            holder.totalPrice.setText("₹-");
            holder.quantity.setText("Qty: " + order.getQuantity() + " " + unitText);
        }

        if (order.getAddress() != null && !order.getAddress().trim().isEmpty()) {
            holder.address.setVisibility(View.VISIBLE);
            holder.address.setText("Address: " + order.getAddress());
        } else {
            holder.address.setVisibility(View.GONE);
        }

        // Order Status badge
        String rawStatus = order.getStatus() != null ? order.getStatus().trim() : "";
        boolean isCancelled = "cancelled".equalsIgnoreCase(rawStatus) || "rejected".equalsIgnoreCase(rawStatus);
        if ("booked".equalsIgnoreCase(rawStatus) || "confirmed".equalsIgnoreCase(rawStatus) || rawStatus.isEmpty()) {
            holder.status.setText("Booked");
            holder.status.setTextColor(Color.parseColor("#16A34A"));
            holder.status.setBackgroundTintList(ColorStateList.valueOf(Color.parseColor("#DCFCE7")));
        } else if (isCancelled) {
            holder.status.setText("Cancelled");
            holder.status.setTextColor(Color.parseColor("#DC2626"));
            holder.status.setBackgroundTintList(ColorStateList.valueOf(Color.parseColor("#FEE2E2")));
        } else if ("completed".equalsIgnoreCase(rawStatus) || "ready".equalsIgnoreCase(rawStatus)) {
            holder.status.setText(rawStatus);
            holder.status.setTextColor(Color.parseColor("#16A34A"));
            holder.status.setBackgroundTintList(ColorStateList.valueOf(Color.parseColor("#DCFCE7")));
        } else {
            holder.status.setText(rawStatus);
            holder.status.setTextColor(Color.parseColor("#D97706"));
            holder.status.setBackgroundTintList(ColorStateList.valueOf(Color.parseColor("#FEF3C7")));
        }

        // Payment Info & Verification Controls
        String payMethod = (order.getPaymentMethod() != null && !order.getPaymentMethod().isEmpty())
                ? order.getPaymentMethod() : "Cash on Pickup";
        String payStatus = (order.getPaymentStatus() != null && !order.getPaymentStatus().isEmpty())
                ? order.getPaymentStatus() : "Payment Due";

        holder.tvPaymentMethod.setText(payMethod);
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

        if (order.getUpiTxnRef() != null && !order.getUpiTxnRef().trim().isEmpty()) {
            holder.tvUpiTxnRef.setVisibility(View.VISIBLE);
            holder.tvUpiTxnRef.setText("UPI UTR: " + order.getUpiTxnRef());
        } else {
            holder.tvUpiTxnRef.setVisibility(View.GONE);
        }

        if (order.getPaymentRejectionReason() != null && !order.getPaymentRejectionReason().trim().isEmpty()) {
            holder.tvRejectionReason.setVisibility(View.VISIBLE);
            holder.tvRejectionReason.setText("Rejection Reason: " + order.getPaymentRejectionReason());
        } else {
            holder.tvRejectionReason.setVisibility(View.GONE);
        }

        if (order.getPaymentProofImage() != null && !order.getPaymentProofImage().trim().isEmpty()) {
            holder.btnViewScreenshot.setVisibility(View.VISIBLE);
            holder.btnViewScreenshot.setOnClickListener(v -> showScreenshotDialog(order.getPaymentProofImage()));
        } else {
            holder.btnViewScreenshot.setVisibility(View.GONE);
        }

        boolean showVerifyActions = !isCancelled && ("Pending Verification".equalsIgnoreCase(payStatus) || "Payment Due".equalsIgnoreCase(payStatus));
        if (showVerifyActions) {
            holder.layoutVerifyActions.setVisibility(View.VISIBLE);
            boolean isCashDue = "Payment Due".equalsIgnoreCase(payStatus);
            holder.btnVerifyPayment.setText(isCashDue ? "Mark Cash Paid" : "Verify Payment");
            holder.btnRejectPayment.setVisibility(isCashDue ? View.GONE : View.VISIBLE);

            holder.btnVerifyPayment.setOnClickListener(v -> new AlertDialog.Builder(context)
                    .setTitle(isCashDue ? "Confirm Cash Payment" : "Verify UPI Payment")
                    .setMessage(isCashDue
                            ? "Confirm that cash payment has been received for " + displayRef + "?"
                            : "Have you verified the transaction in your merchant account for " + displayRef + "?")
                    .setPositiveButton("Confirm", (d, w) -> callVerifyApi(order, "verify", "", holder.getAdapterPosition()))
                    .setNegativeButton("Cancel", null)
                    .show());

            holder.btnRejectPayment.setOnClickListener(v -> {
                EditText etReason = new EditText(context);
                etReason.setHint("Enter rejection reason (e.g. UTR mismatch)");
                int pad = (int) (16 * context.getResources().getDisplayMetrics().density);
                LinearLayout container = new LinearLayout(context);
                container.setPadding(pad, pad / 2, pad, 0);
                container.addView(etReason, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
                new AlertDialog.Builder(context)
                        .setTitle("Reject Payment")
                        .setView(container)
                        .setPositiveButton("Reject", (d, w) -> {
                            String reason = etReason.getText().toString().trim();
                            if (reason.isEmpty()) reason = "Payment could not be verified";
                            callVerifyApi(order, "reject", reason, holder.getAdapterPosition());
                        })
                        .setNegativeButton("Cancel", null)
                        .show();
            });
        } else {
            holder.layoutVerifyActions.setVisibility(View.GONE);
        }

        // Product Image
        if (holder.image != null) {
            String imgPath = order.getImage();
            if (imgPath != null && !imgPath.trim().isEmpty()) {
                String cleanPath = imgPath.replace("../", "");
                Glide.with(context)
                        .load(ApiClient.BASE_URL + cleanPath)
                        .placeholder(R.drawable.logo)
                        .error(R.drawable.logo)
                        .into(holder.image);
            } else {
                holder.image.setImageResource(R.drawable.logo);
            }
        }

        if (holder.cbSelect != null) {
            holder.cbSelect.setOnCheckedChangeListener(null);
            holder.cbSelect.setVisibility(selectionMode ? View.VISIBLE : View.GONE);
            holder.cbSelect.setChecked(selectedOrderIds.contains(order.getOrderId()));
            holder.cbSelect.setOnCheckedChangeListener((buttonView, isChecked) -> {
                if (isChecked) {
                    selectedOrderIds.add(order.getOrderId());
                } else {
                    selectedOrderIds.remove(order.getOrderId());
                }
            });
            holder.itemView.setOnClickListener(v -> {
                if (selectionMode) {
                    holder.cbSelect.setChecked(!holder.cbSelect.isChecked());
                }
            });
        }
    }

    private void showScreenshotDialog(String proofPath) {
        ImageView iv = new ImageView(context);
        iv.setAdjustViewBounds(true);
        iv.setScaleType(ImageView.ScaleType.FIT_CENTER);
        int pad = (int) (12 * context.getResources().getDisplayMetrics().density);
        iv.setPadding(pad, pad, pad, pad);
        String url = ApiClient.BASE_URL + proofPath.replace("../", "");
        Glide.with(context).load(url).placeholder(R.drawable.logo).into(iv);

        new AlertDialog.Builder(context)
                .setTitle("Payment Screenshot")
                .setView(iv)
                .setPositiveButton("Close", null)
                .show();
    }

    private void callVerifyApi(AdminOrder order, String action, String reason, int pos) {
        Map<String, Object> body = new HashMap<>();
        body.put("order_id", order.getOrderId());
        body.put("action", action);
        if (!reason.isEmpty()) {
            body.put("rejection_reason", reason);
        }
        apiService.verifyOrderPayment(body).enqueue(new Callback<ResponseBody>() {
            @Override
            public void onResponse(Call<ResponseBody> call, Response<ResponseBody> response) {
                if (response.isSuccessful() && response.body() != null) {
                    try {
                        JSONObject json = new JSONObject(response.body().string());
                        Toast.makeText(context, json.optString("message", "Updated"), Toast.LENGTH_SHORT).show();
                        if ("success".equalsIgnoreCase(json.optString("status"))) {
                            order.setPaymentStatus(json.optString("payment_status", "verify".equals(action) ? "Verified" : "Rejected"));
                            if ("reject".equals(action)) {
                                order.setPaymentRejectionReason(reason);
                            } else {
                                order.setPaymentRejectionReason(null);
                            }
                            if (pos >= 0 && pos < orderList.size()) {
                                notifyItemChanged(pos);
                            } else {
                                notifyDataSetChanged();
                            }
                        }
                    } catch (Exception e) {
                        Toast.makeText(context, "Unexpected response", Toast.LENGTH_SHORT).show();
                    }
                } else {
                    Toast.makeText(context, "Failed to update payment status", Toast.LENGTH_SHORT).show();
                }
            }

            @Override
            public void onFailure(Call<ResponseBody> call, Throwable t) {
                Toast.makeText(context, "Network error: " + t.getMessage(), Toast.LENGTH_SHORT).show();
            }
        });
    }

    private String formatInr(double amount) {
        return NumberFormat.getCurrencyInstance(new Locale("en", "IN")).format(amount);
    }

    @Override
    public int getItemCount() {
        return orderList != null ? orderList.size() : 0;
    }

    public void updateList(List<AdminOrder> newList) {
        if (this.orderList == null) {
            this.orderList = new ArrayList<>();
        }
        if (newList != null) {
            this.orderList = new ArrayList<>(newList);
        } else {
            this.orderList.clear();
        }
        notifyDataSetChanged();
    }

    public static class ViewHolder extends RecyclerView.ViewHolder {
        TextView userName, userPhone, orderId, orderDate, productName, quantity, status, totalPrice, address;
        TextView tvPaymentMethod, tvPaymentStatus, tvUpiTxnRef, tvRejectionReason, btnViewScreenshot;
        LinearLayout layoutVerifyActions;
        MaterialButton btnVerifyPayment, btnRejectPayment;
        ShapeableImageView image;
        android.widget.CheckBox cbSelect;

        public ViewHolder(@NonNull View itemView) {
            super(itemView);
            userName = itemView.findViewById(R.id.tv_user_name);
            userPhone = itemView.findViewById(R.id.tv_user_phone);
            orderId = itemView.findViewById(R.id.tv_order_id);
            orderDate = itemView.findViewById(R.id.tv_order_date);
            productName = itemView.findViewById(R.id.tv_product_name);
            quantity = itemView.findViewById(R.id.tv_quantity);
            status = itemView.findViewById(R.id.tv_order_status);
            totalPrice = itemView.findViewById(R.id.tv_total_price);
            address = itemView.findViewById(R.id.tv_address);
            image = itemView.findViewById(R.id.img_product);
            cbSelect = itemView.findViewById(R.id.cb_select_order);

            tvPaymentMethod = itemView.findViewById(R.id.tv_payment_method);
            tvPaymentStatus = itemView.findViewById(R.id.tv_payment_status);
            tvUpiTxnRef = itemView.findViewById(R.id.tv_upi_txn_ref);
            tvRejectionReason = itemView.findViewById(R.id.tv_rejection_reason);
            btnViewScreenshot = itemView.findViewById(R.id.btn_view_screenshot);
            layoutVerifyActions = itemView.findViewById(R.id.layout_verify_actions);
            btnVerifyPayment = itemView.findViewById(R.id.btn_verify_payment);
            btnRejectPayment = itemView.findViewById(R.id.btn_reject_payment);
        }
    }
}
