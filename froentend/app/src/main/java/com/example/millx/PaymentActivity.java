package com.example.millx;

import android.content.Intent;
import android.graphics.Color;
import android.os.Bundle;
import android.view.View;
import android.widget.ProgressBar;
import android.widget.RadioButton;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.bumptech.glide.Glide;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.card.MaterialCardView;
import com.google.android.material.imageview.ShapeableImageView;

import org.json.JSONObject;

import java.text.NumberFormat;
import java.util.List;
import java.util.Locale;

import okhttp3.ResponseBody;
import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class PaymentActivity extends AppCompatActivity {

    private int productId, quantity;
    private double totalPrice, unitPrice;
    private String productName, address, collectionMethod;
    private String productUnit = "Bags";
    private String productImage = "";

    private MaterialCardView cardGPay, cardCash;
    private RadioButton rbUpi, rbCash;
    private MaterialButton btnPayNow;
    private ProgressBar progressSettings;
    private TextView tvProductName, tvQtyUnitPrice, tvCollectionMethod, tvItemTotal;
    private TextView tvBreakdownLabel, tvBreakdownAmount, tvChargeLabel, tvGrandTotal;
    private TextView tvUpiSubtitle, tvCashTitle, tvCashSubtitle;
    private ShapeableImageView ivProductImage;

    private boolean isGPaySelected = true;
    private boolean upiEnabled = false;
    private boolean cashEnabled = true;
    private boolean isSubmitting = false;

    private String merchantBusinessName = "M.R.R Rice Mill";
    private String merchantUpiId = "";
    private String merchantQrImage = "";

    private ApiService apiService;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_payment);

        apiService = ApiClient.getClient().create(ApiService.class);

        productId = getIntent().getIntExtra("product_id", 0);
        quantity = Math.max(1, getIntent().getIntExtra("quantity", 1));
        totalPrice = getIntent().getDoubleExtra("total_price", 0.0);
        unitPrice = quantity > 0 ? totalPrice / quantity : totalPrice;
        productName = getIntent().getStringExtra("product_name");
        if (productName == null) productName = "Product";
        address = getIntent().getStringExtra("address");
        if (address == null) address = "";
        collectionMethod = address.trim().isEmpty() ? "Self Pick Up" : "Home Delivery";

        initViews();
        bindSummaryData();
        fetchProductDetails();
        fetchPaymentSettings();
    }

    private void initViews() {
        findViewById(R.id.btn_back).setOnClickListener(v -> finish());

        ivProductImage = findViewById(R.id.iv_product_image);
        tvProductName = findViewById(R.id.tv_product_name);
        tvQtyUnitPrice = findViewById(R.id.tv_qty_unit_price);
        tvCollectionMethod = findViewById(R.id.tv_collection_method);
        tvItemTotal = findViewById(R.id.tv_item_total);
        tvBreakdownLabel = findViewById(R.id.tv_breakdown_label);
        tvBreakdownAmount = findViewById(R.id.tv_breakdown_amount);
        tvChargeLabel = findViewById(R.id.tv_charge_label);
        tvGrandTotal = findViewById(R.id.tv_grand_total);
        tvUpiSubtitle = findViewById(R.id.tv_upi_subtitle);
        tvCashTitle = findViewById(R.id.tv_cash_title);
        tvCashSubtitle = findViewById(R.id.tv_cash_subtitle);
        progressSettings = findViewById(R.id.progress_settings);

        cardGPay = findViewById(R.id.card_gpay);
        cardCash = findViewById(R.id.card_cash);
        rbUpi = findViewById(R.id.rb_upi);
        rbCash = findViewById(R.id.rb_cash);
        btnPayNow = findViewById(R.id.btn_pay_now);

        if ("Home Delivery".equals(collectionMethod)) {
            tvCashTitle.setText("Cash on Delivery");
            tvCashSubtitle.setText("Pay when receiving your order");
            tvChargeLabel.setText("Delivery charges");
        } else {
            tvCashTitle.setText("Cash on Pickup");
            tvCashSubtitle.setText("Pay when collecting your order");
            tvChargeLabel.setText("Pickup charges");
        }

        cardGPay.setOnClickListener(v -> {
            if (!upiEnabled) {
                Toast.makeText(this, "UPI payment is currently unavailable", Toast.LENGTH_SHORT).show();
                return;
            }
            isGPaySelected = true;
            updateSelectionUI();
        });

        cardCash.setOnClickListener(v -> {
            if (!cashEnabled) {
                Toast.makeText(this, "Cash payment is currently disabled", Toast.LENGTH_SHORT).show();
                return;
            }
            isGPaySelected = false;
            updateSelectionUI();
        });

        btnPayNow.setOnClickListener(v -> {
            if (isSubmitting) return;
            if (!upiEnabled && !cashEnabled) {
                Toast.makeText(this, "No payment methods are currently enabled", Toast.LENGTH_SHORT).show();
                return;
            }
            if (isGPaySelected) {
                if (!upiEnabled || merchantUpiId.isEmpty() || merchantQrImage.isEmpty()) {
                    Toast.makeText(this, "UPI payment is not configured by Admin yet", Toast.LENGTH_SHORT).show();
                    return;
                }
                Intent intent = new Intent(PaymentActivity.this, UpiPaymentActivity.class);
                intent.putExtra("product_id", productId);
                intent.putExtra("product_name", productName);
                intent.putExtra("product_unit", productUnit);
                intent.putExtra("quantity", quantity);
                intent.putExtra("unit_price", unitPrice);
                intent.putExtra("total_price", totalPrice);
                intent.putExtra("address", address);
                intent.putExtra("collection_method", collectionMethod);
                intent.putExtra("business_name", merchantBusinessName);
                intent.putExtra("upi_id", merchantUpiId);
                intent.putExtra("qr_image", merchantQrImage);
                startActivity(intent);
            } else {
                placeCashOrder();
            }
        });

        updateSelectionUI();
    }

    private void bindSummaryData() {
        tvProductName.setText(productName);
        tvCollectionMethod.setText(collectionMethod);
        tvQtyUnitPrice.setText(quantity + " " + productUnit + " × " + formatInr(unitPrice));
        tvItemTotal.setText(formatInr(totalPrice));
        tvBreakdownLabel.setText("Product total (" + quantity + " " + productUnit.toLowerCase(Locale.ROOT) + ")");
        tvBreakdownAmount.setText(formatInr(totalPrice));
        tvGrandTotal.setText(formatInr(totalPrice));
    }

    private void fetchProductDetails() {
        if (productId <= 0) return;
        apiService.getPrices().enqueue(new Callback<List<Product>>() {
            @Override
            public void onResponse(Call<List<Product>> call, Response<List<Product>> response) {
                if (response.isSuccessful() && response.body() != null) {
                    for (Product p : response.body()) {
                        if (p.getId() == productId) {
                            productName = p.getName() != null ? p.getName() : productName;
                            unitPrice = p.getPrice();
                            totalPrice = unitPrice * quantity;
                            if (p.getUnit() != null && !p.getUnit().isEmpty()) {
                                productUnit = p.getUnit();
                            }
                            productImage = p.getImage() != null ? p.getImage() : "";
                            bindSummaryData();
                            if (!productImage.isEmpty()) {
                                String clean = productImage.replace("../", "");
                                Glide.with(PaymentActivity.this)
                                        .load(ApiClient.BASE_URL + clean)
                                        .placeholder(R.drawable.logo)
                                        .error(R.drawable.logo)
                                        .into(ivProductImage);
                            }
                            break;
                        }
                    }
                }
            }

            @Override
            public void onFailure(Call<List<Product>> call, Throwable t) {
                // Keep intent fallback values
            }
        });
    }

    private void fetchPaymentSettings() {
        progressSettings.setVisibility(View.VISIBLE);
        apiService.getPaymentSettings().enqueue(new Callback<ResponseBody>() {
            @Override
            public void onResponse(Call<ResponseBody> call, Response<ResponseBody> response) {
                progressSettings.setVisibility(View.GONE);
                if (response.isSuccessful() && response.body() != null) {
                    try {
                        JSONObject json = new JSONObject(response.body().string());
                        if ("success".equalsIgnoreCase(json.optString("status"))) {
                            JSONObject s = json.optJSONObject("settings");
                            if (s != null) {
                                merchantBusinessName = s.optString("business_name", "M.R.R Rice Mill");
                                merchantUpiId = s.optString("upi_id", "").trim();
                                merchantQrImage = s.optString("qr_image", "").trim();
                                boolean configured = s.optBoolean("upi_configured", !merchantUpiId.isEmpty() && !merchantQrImage.isEmpty());
                                upiEnabled = (s.optInt("upi_enabled", 0) == 1) && configured;
                                cashEnabled = s.optInt("cash_enabled", 1) == 1;

                                if (!upiEnabled) {
                                    tvUpiSubtitle.setText("Currently unavailable (not configured)");
                                    cardGPay.setAlpha(0.5f);
                                    if (cashEnabled) isGPaySelected = false;
                                } else {
                                    tvUpiSubtitle.setText("Pay using UPI QR code");
                                    cardGPay.setAlpha(1.0f);
                                    isGPaySelected = true;
                                }

                                if (!cashEnabled) {
                                    cardCash.setAlpha(0.5f);
                                    if (upiEnabled) isGPaySelected = true;
                                } else {
                                    cardCash.setAlpha(1.0f);
                                }
                                updateSelectionUI();
                            }
                        }
                    } catch (Exception ignored) {}
                }
            }

            @Override
            public void onFailure(Call<ResponseBody> call, Throwable t) {
                progressSettings.setVisibility(View.GONE);
            }
        });
    }

    private void updateSelectionUI() {
        rbUpi.setChecked(isGPaySelected && upiEnabled);
        rbCash.setChecked(!isGPaySelected && cashEnabled);

        int green = Color.parseColor("#4F7E1C");
        int greyBorder = Color.parseColor("#E2E8F0");
        int dp15 = Math.round(1.5f * getResources().getDisplayMetrics().density);
        int dp1 = Math.round(1f * getResources().getDisplayMetrics().density);

        if (isGPaySelected && upiEnabled) {
            cardGPay.setStrokeColor(green);
            cardGPay.setStrokeWidth(dp15);
            cardCash.setStrokeColor(greyBorder);
            cardCash.setStrokeWidth(dp1);
            btnPayNow.setText("Continue to Payment  →");
        } else {
            cardCash.setStrokeColor(green);
            cardCash.setStrokeWidth(dp15);
            cardGPay.setStrokeColor(greyBorder);
            cardGPay.setStrokeWidth(dp1);
            btnPayNow.setText("Place Order");
        }
    }

    private void placeCashOrder() {
        isSubmitting = true;
        btnPayNow.setEnabled(false);
        btnPayNow.setText("Placing Order...");

        String cashMethod = "Home Delivery".equals(collectionMethod) ? "Cash on Delivery" : "Cash on Pickup";
        OrderRequest request = new OrderRequest(productId, quantity, totalPrice, address, collectionMethod, cashMethod);

        apiService.createOrder(request).enqueue(new Callback<ResponseBody>() {
            @Override
            public void onResponse(Call<ResponseBody> call, Response<ResponseBody> response) {
                isSubmitting = false;
                btnPayNow.setEnabled(true);
                updateSelectionUI();

                if (response.isSuccessful() && response.body() != null) {
                    try {
                        JSONObject json = new JSONObject(response.body().string());
                        if ("success".equalsIgnoreCase(json.optString("status"))) {
                            JSONObject o = json.optJSONObject("order");
                            Intent intent = new Intent(PaymentActivity.this, OrderConfirmationActivity.class);
                            intent.putExtra("order_id", o != null ? o.optInt("order_id", 0) : 0);
                            intent.putExtra("order_ref", o != null ? o.optString("order_ref", "") : "");
                            intent.putExtra("product_name", o != null ? o.optString("product_name", productName) : productName);
                            intent.putExtra("quantity", o != null ? o.optInt("quantity", quantity) : quantity);
                            intent.putExtra("unit", o != null ? o.optString("unit", productUnit) : productUnit);
                            intent.putExtra("unit_price", o != null ? o.optDouble("unit_price", unitPrice) : unitPrice);
                            intent.putExtra("total_amount", o != null ? o.optDouble("total_amount", totalPrice) : totalPrice);
                            intent.putExtra("collection_method", o != null ? o.optString("collection_method", collectionMethod) : collectionMethod);
                            intent.putExtra("payment_method", o != null ? o.optString("payment_method", cashMethod) : cashMethod);
                            intent.putExtra("order_status", o != null ? o.optString("order_status", "Booked") : "Booked");
                            intent.putExtra("payment_status", o != null ? o.optString("payment_status", "Payment Due") : "Payment Due");
                            startActivity(intent);
                            finish();
                            return;
                        }
                        Toast.makeText(PaymentActivity.this, json.optString("message", "Failed to place order"), Toast.LENGTH_SHORT).show();
                    } catch (Exception e) {
                        Toast.makeText(PaymentActivity.this, "Error reading server response", Toast.LENGTH_SHORT).show();
                    }
                } else {
                    Toast.makeText(PaymentActivity.this, "Failed to place order", Toast.LENGTH_SHORT).show();
                }
            }

            @Override
            public void onFailure(Call<ResponseBody> call, Throwable t) {
                isSubmitting = false;
                btnPayNow.setEnabled(true);
                updateSelectionUI();
                Toast.makeText(PaymentActivity.this, "Network error: " + t.getMessage(), Toast.LENGTH_SHORT).show();
            }
        });
    }

    private String formatInr(double amount) {
        NumberFormat nf = NumberFormat.getCurrencyInstance(new Locale("en", "IN"));
        return nf.format(amount);
    }
}
