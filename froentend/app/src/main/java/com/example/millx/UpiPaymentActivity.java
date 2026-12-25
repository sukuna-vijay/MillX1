package com.example.millx;

import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.view.View;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.PickVisualMediaRequest;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AppCompatActivity;

import com.bumptech.glide.Glide;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.card.MaterialCardView;
import com.google.android.material.textfield.TextInputEditText;

import org.json.JSONObject;

import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.text.NumberFormat;
import java.util.Locale;

import okhttp3.MediaType;
import okhttp3.MultipartBody;
import okhttp3.RequestBody;
import okhttp3.ResponseBody;
import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class UpiPaymentActivity extends AppCompatActivity {

    private int existingOrderId = 0;
    private int productId, quantity;
    private double totalPrice, unitPrice;
    private String productName, productUnit, address, collectionMethod;
    private String businessName = "M.R.R Rice Mill";
    private String upiId = "";
    private String qrImagePath = "";

    private TextView tvTotalAmount, tvProductBadge, tvBusinessName, tvUpiId, tvQrCaption;
    private ImageView ivMerchantQr, ivScreenshotPreview;
    private TextInputEditText etTxnRef;
    private LinearLayout layoutUploadScreenshot;
    private MaterialCardView cardScreenshotPreview;
    private MaterialButton btnSubmitPayment, btnOpenUpiApp;
    private ProgressBar progressBar;

    private Uri screenshotUri = null;
    private boolean isSubmitting = false;
    private ApiService apiService;

    private final ActivityResultLauncher<PickVisualMediaRequest> pickScreenshotLauncher =
            registerForActivityResult(new ActivityResultContracts.PickVisualMedia(), uri -> {
                if (uri != null) {
                    screenshotUri = uri;
                    layoutUploadScreenshot.setVisibility(View.GONE);
                    cardScreenshotPreview.setVisibility(View.VISIBLE);
                    Glide.with(this).load(uri).fitCenter().into(ivScreenshotPreview);
                }
            });

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_upi_payment);

        apiService = ApiClient.getClient().create(ApiService.class);

        existingOrderId = getIntent().getIntExtra("existing_order_id", 0);
        productId = getIntent().getIntExtra("product_id", 0);
        quantity = Math.max(1, getIntent().getIntExtra("quantity", 1));
        totalPrice = getIntent().getDoubleExtra("total_price", 0.0);
        unitPrice = getIntent().getDoubleExtra("unit_price", quantity > 0 ? totalPrice / quantity : totalPrice);
        productName = getIntent().getStringExtra("product_name");
        if (productName == null) productName = "Product";
        productUnit = getIntent().getStringExtra("product_unit");
        if (productUnit == null || productUnit.isEmpty()) productUnit = "Bags";
        address = getIntent().getStringExtra("address");
        if (address == null) address = "";
        collectionMethod = getIntent().getStringExtra("collection_method");
        if (collectionMethod == null || collectionMethod.isEmpty()) {
            collectionMethod = address.trim().isEmpty() ? "Self Pick Up" : "Home Delivery";
        }
        String bName = getIntent().getStringExtra("business_name");
        if (bName != null && !bName.isEmpty()) businessName = bName;
        String uId = getIntent().getStringExtra("upi_id");
        if (uId != null) upiId = uId;
        String qPath = getIntent().getStringExtra("qr_image");
        if (qPath != null) qrImagePath = qPath;

        initViews();
        loadPaymentSettings();
    }

    private void initViews() {
        findViewById(R.id.btn_back).setOnClickListener(v -> finish());

        tvTotalAmount = findViewById(R.id.tv_total_amount);
        tvProductBadge = findViewById(R.id.tv_product_badge);
        tvBusinessName = findViewById(R.id.tv_business_name);
        tvUpiId = findViewById(R.id.tv_upi_id);
        tvQrCaption = findViewById(R.id.tv_qr_caption);
        ivMerchantQr = findViewById(R.id.iv_merchant_qr);
        ivScreenshotPreview = findViewById(R.id.iv_screenshot_preview);
        etTxnRef = findViewById(R.id.et_upi_txn_ref);
        layoutUploadScreenshot = findViewById(R.id.layout_upload_screenshot);
        cardScreenshotPreview = findViewById(R.id.card_screenshot_preview);
        btnSubmitPayment = findViewById(R.id.btn_confirm_payment);
        btnOpenUpiApp = findViewById(R.id.btn_open_upi_app);
        progressBar = findViewById(R.id.progress_bar);

        tvTotalAmount.setText(formatInr(totalPrice));
        tvProductBadge.setText(productName + " · " + quantity + " " + productUnit);
        bindMerchantDetails();

        findViewById(R.id.btn_copy_upi).setOnClickListener(v -> {
            if (upiId.isEmpty()) {
                Toast.makeText(this, "UPI ID not configured", Toast.LENGTH_SHORT).show();
                return;
            }
            ClipboardManager clipboard = (ClipboardManager) getSystemService(Context.CLIPBOARD_SERVICE);
            clipboard.setPrimaryClip(ClipData.newPlainText("UPI ID", upiId));
            Toast.makeText(this, "UPI ID copied to clipboard", Toast.LENGTH_SHORT).show();
        });

        btnOpenUpiApp.setOnClickListener(v -> openUpiIntent());

        layoutUploadScreenshot.setOnClickListener(v -> pickScreenshot());
        findViewById(R.id.btn_replace_screenshot).setOnClickListener(v -> pickScreenshot());

        btnSubmitPayment.setOnClickListener(v -> submitPayment());
    }

    private void bindMerchantDetails() {
        tvBusinessName.setText(businessName);
        if (upiId.isEmpty()) {
            tvUpiId.setText("UPI ID not configured");
        } else {
            tvUpiId.setText(upiId);
        }
        if (!qrImagePath.isEmpty()) {
            String fullUrl = ApiClient.BASE_URL + qrImagePath.replace("../", "");
            Glide.with(this)
                    .load(fullUrl)
                    .fitCenter()
                    .placeholder(R.drawable.ic_qr_code)
                    .error(R.drawable.ic_qr_code)
                    .into(ivMerchantQr);
            tvQrCaption.setText("QR image uploaded by Admin");
        } else {
            ivMerchantQr.setImageResource(R.drawable.ic_qr_code);
            tvQrCaption.setText("Merchant QR not available");
        }
    }

    private void loadPaymentSettings() {
        progressBar.setVisibility(View.VISIBLE);
        apiService.getPaymentSettings().enqueue(new Callback<ResponseBody>() {
            @Override
            public void onResponse(Call<ResponseBody> call, Response<ResponseBody> response) {
                progressBar.setVisibility(View.GONE);
                if (response.isSuccessful() && response.body() != null) {
                    try {
                        JSONObject json = new JSONObject(response.body().string());
                        if ("success".equalsIgnoreCase(json.optString("status"))) {
                            JSONObject s = json.optJSONObject("settings");
                            if (s != null) {
                                businessName = s.optString("business_name", "M.R.R Rice Mill");
                                upiId = s.optString("upi_id", "").trim();
                                qrImagePath = s.optString("qr_image", "").trim();
                                bindMerchantDetails();
                            }
                        }
                    } catch (Exception ignored) {}
                }
            }

            @Override
            public void onFailure(Call<ResponseBody> call, Throwable t) {
                progressBar.setVisibility(View.GONE);
            }
        });
    }

    private void openUpiIntent() {
        if (upiId.isEmpty()) {
            Toast.makeText(this, "Merchant UPI ID is not configured", Toast.LENGTH_SHORT).show();
            return;
        }
        String amountStr = String.format(Locale.US, "%.2f", totalPrice);
        Uri uri = new Uri.Builder()
                .scheme("upi")
                .authority("pay")
                .appendQueryParameter("pa", upiId)
                .appendQueryParameter("pn", businessName)
                .appendQueryParameter("am", amountStr)
                .appendQueryParameter("cu", "INR")
                .appendQueryParameter("tn", "MillX Order " + productName)
                .build();
        Intent intent = new Intent(Intent.ACTION_VIEW, uri);
        Intent chooser = Intent.createChooser(intent, "Pay with UPI");
        if (intent.resolveActivity(getPackageManager()) != null) {
            startActivity(chooser);
        } else {
            Toast.makeText(this, "No UPI app installed. Please scan the QR code instead.", Toast.LENGTH_LONG).show();
        }
    }

    private void pickScreenshot() {
        pickScreenshotLauncher.launch(new PickVisualMediaRequest.Builder()
                .setMediaType(ActivityResultContracts.PickVisualMedia.ImageOnly.INSTANCE)
                .build());
    }

    private void submitPayment() {
        if (isSubmitting) return;

        String txnRef = etTxnRef.getText() != null ? etTxnRef.getText().toString().trim() : "";
        if (txnRef.length() < 6) {
            etTxnRef.setError("Enter a valid UPI Transaction ID / UTR (min 6 characters)");
            etTxnRef.requestFocus();
            return;
        }
        if (screenshotUri == null) {
            Toast.makeText(this, "Please upload your payment screenshot", Toast.LENGTH_SHORT).show();
            return;
        }

        File file = copyUriToCache(screenshotUri, "payment_proof_" + System.currentTimeMillis() + ".jpg");
        if (file == null) {
            Toast.makeText(this, "Unable to read selected screenshot", Toast.LENGTH_SHORT).show();
            return;
        }

        isSubmitting = true;
        btnSubmitPayment.setEnabled(false);
        btnSubmitPayment.setText("Submitting Payment...");
        progressBar.setVisibility(View.VISIBLE);

        RequestBody fileBody = RequestBody.create(MediaType.parse("image/*"), file);
        MultipartBody.Part screenshotPart = MultipartBody.Part.createFormData("payment_screenshot", file.getName(), fileBody);
        RequestBody rbTxnRef = RequestBody.create(MediaType.parse("text/plain"), txnRef);

        Callback<ResponseBody> callback = new Callback<ResponseBody>() {
            @Override
            public void onResponse(Call<ResponseBody> call, Response<ResponseBody> response) {
                isSubmitting = false;
                btnSubmitPayment.setEnabled(true);
                btnSubmitPayment.setText("Submit Payment for Verification");
                progressBar.setVisibility(View.GONE);

                if (response.isSuccessful() && response.body() != null) {
                    try {
                        JSONObject json = new JSONObject(response.body().string());
                        if ("success".equalsIgnoreCase(json.optString("status"))) {
                            JSONObject o = json.optJSONObject("order");
                            Intent intent = new Intent(UpiPaymentActivity.this, OrderConfirmationActivity.class);
                            intent.putExtra("order_id", o != null ? o.optInt("order_id", existingOrderId) : json.optInt("order_id", existingOrderId));
                            intent.putExtra("order_ref", o != null ? o.optString("order_ref", "") : json.optString("order_ref", ""));
                            intent.putExtra("product_name", o != null ? o.optString("product_name", productName) : productName);
                            intent.putExtra("quantity", o != null ? o.optInt("quantity", quantity) : quantity);
                            intent.putExtra("unit", o != null ? o.optString("unit", productUnit) : productUnit);
                            intent.putExtra("unit_price", o != null ? o.optDouble("unit_price", unitPrice) : unitPrice);
                            intent.putExtra("total_amount", o != null ? o.optDouble("total_amount", totalPrice) : totalPrice);
                            intent.putExtra("collection_method", o != null ? o.optString("collection_method", collectionMethod) : collectionMethod);
                            intent.putExtra("payment_method", o != null ? o.optString("payment_method", "Google Pay / UPI") : "Google Pay / UPI");
                            intent.putExtra("order_status", o != null ? o.optString("order_status", "Booked") : "Booked");
                            intent.putExtra("payment_status", o != null ? o.optString("payment_status", "Pending Verification") : "Pending Verification");
                            startActivity(intent);
                            finish();
                            return;
                        }
                        Toast.makeText(UpiPaymentActivity.this, json.optString("message", "Submission failed"), Toast.LENGTH_LONG).show();
                    } catch (Exception e) {
                        Toast.makeText(UpiPaymentActivity.this, "Invalid server response", Toast.LENGTH_SHORT).show();
                    }
                } else {
                    Toast.makeText(UpiPaymentActivity.this, "Server error while submitting payment", Toast.LENGTH_SHORT).show();
                }
            }

            @Override
            public void onFailure(Call<ResponseBody> call, Throwable t) {
                isSubmitting = false;
                btnSubmitPayment.setEnabled(true);
                btnSubmitPayment.setText("Submit Payment for Verification");
                progressBar.setVisibility(View.GONE);
                Toast.makeText(UpiPaymentActivity.this, "Network error: " + t.getMessage(), Toast.LENGTH_LONG).show();
            }
        };

        if (existingOrderId > 0) {
            RequestBody rbOrderId = RequestBody.create(MediaType.parse("text/plain"), String.valueOf(existingOrderId));
            apiService.resubmitUpiPayment(rbOrderId, rbTxnRef, screenshotPart).enqueue(callback);
        } else {
            RequestBody rbProdId = RequestBody.create(MediaType.parse("text/plain"), String.valueOf(productId));
            RequestBody rbQty = RequestBody.create(MediaType.parse("text/plain"), String.valueOf(quantity));
            RequestBody rbAddr = RequestBody.create(MediaType.parse("text/plain"), address);
            RequestBody rbColl = RequestBody.create(MediaType.parse("text/plain"), collectionMethod);
            RequestBody rbMethod = RequestBody.create(MediaType.parse("text/plain"), "Google Pay / UPI");
            apiService.createUpiOrder(rbProdId, rbQty, rbAddr, rbColl, rbMethod, rbTxnRef, screenshotPart).enqueue(callback);
        }
    }

    private File copyUriToCache(Uri uri, String filename) {
        try (InputStream is = getContentResolver().openInputStream(uri)) {
            if (is == null) return null;
            File outFile = new File(getCacheDir(), filename);
            try (FileOutputStream fos = new FileOutputStream(outFile)) {
                byte[] buf = new byte[4096];
                int len;
                while ((len = is.read(buf)) > 0) {
                    fos.write(buf, 0, len);
                }
            }
            return outFile;
        } catch (Exception e) {
            return null;
        }
    }

    private String formatInr(double amount) {
        NumberFormat nf = NumberFormat.getCurrencyInstance(new Locale("en", "IN"));
        return nf.format(amount);
    }
}
