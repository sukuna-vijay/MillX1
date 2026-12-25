package com.example.millx;

import android.graphics.Bitmap;
import android.net.Uri;
import android.os.Bundle;
import android.view.View;
import android.widget.ImageView;
import android.widget.ProgressBar;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.PickVisualMediaRequest;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AppCompatActivity;

import com.bumptech.glide.Glide;
import com.canhub.cropper.CropImageContract;
import com.canhub.cropper.CropImageContractOptions;
import com.canhub.cropper.CropImageOptions;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.card.MaterialCardView;
import com.google.android.material.switchmaterial.SwitchMaterial;
import com.google.android.material.textfield.TextInputEditText;

import org.json.JSONObject;

import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;

import okhttp3.MediaType;
import okhttp3.MultipartBody;
import okhttp3.RequestBody;
import okhttp3.ResponseBody;
import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class AdminPaymentSettingsActivity extends AppCompatActivity {

    private TextInputEditText etBusinessName, etUpiId;
    private MaterialCardView cardQrUpload, cardQrPreview;
    private ImageView ivQrPreview;
    private SwitchMaterial switchUpiEnabled, switchCashEnabled;
    private MaterialButton btnSave;
    private ProgressBar progressBar;

    private ApiService apiService;
    private Uri selectedQrUri = null;
    private String existingQrPath = "";
    private boolean removeQr = false;

    private final ActivityResultLauncher<CropImageContractOptions> cropLauncher =
            registerForActivityResult(new CropImageContract(), result -> {
                if (result.isSuccessful() && result.getUriContent() != null) {
                    selectedQrUri = result.getUriContent();
                    removeQr = false;
                    showQrPreview(selectedQrUri);
                } else if (result.getError() != null) {
                    Toast.makeText(this, "Crop cancelled: " + result.getError().getMessage(), Toast.LENGTH_SHORT).show();
                }
            });

    private final ActivityResultLauncher<PickVisualMediaRequest> pickQrLauncher =
            registerForActivityResult(new ActivityResultContracts.PickVisualMedia(), uri -> {
                if (uri != null) {
                    CropImageOptions options = new CropImageOptions();
                    options.fixAspectRatio = false;
                    options.initialCropWindowPaddingRatio = 0f;
                    options.outputCompressFormat = Bitmap.CompressFormat.PNG;
                    options.outputCompressQuality = 95;
                    options.activityTitle = "Crop QR Code (Keep White Border)";
                    cropLauncher.launch(new CropImageContractOptions(uri, options));
                }
            });

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_admin_payment_settings);

        apiService = ApiClient.getClient().create(ApiService.class);

        etBusinessName = findViewById(R.id.et_business_name);
        etUpiId = findViewById(R.id.et_upi_id);
        cardQrUpload = findViewById(R.id.card_qr_upload);
        cardQrPreview = findViewById(R.id.card_qr_preview);
        ivQrPreview = findViewById(R.id.iv_qr_preview);
        switchUpiEnabled = findViewById(R.id.switch_upi_enabled);
        switchCashEnabled = findViewById(R.id.switch_cash_enabled);
        btnSave = findViewById(R.id.btn_save_payment_settings);
        progressBar = findViewById(R.id.progress_bar);

        findViewById(R.id.btn_back).setOnClickListener(v -> finish());
        cardQrUpload.setOnClickListener(v -> openQrPicker());
        findViewById(R.id.btn_replace_qr).setOnClickListener(v -> openQrPicker());
        findViewById(R.id.btn_remove_qr).setOnClickListener(v -> {
            selectedQrUri = null;
            existingQrPath = "";
            removeQr = true;
            cardQrPreview.setVisibility(View.GONE);
            cardQrUpload.setVisibility(View.VISIBLE);
            switchUpiEnabled.setChecked(false);
        });

        btnSave.setOnClickListener(v -> saveSettings());

        loadSettings();
    }

    private void openQrPicker() {
        pickQrLauncher.launch(new PickVisualMediaRequest.Builder()
                .setMediaType(ActivityResultContracts.PickVisualMedia.ImageOnly.INSTANCE)
                .build());
    }

    private void showQrPreview(Uri uri) {
        cardQrUpload.setVisibility(View.GONE);
        cardQrPreview.setVisibility(View.VISIBLE);
        Glide.with(this).load(uri).fitCenter().into(ivQrPreview);
    }

    private void loadSettings() {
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
                                etBusinessName.setText(s.optString("business_name", "M.R.R Rice Mill"));
                                etUpiId.setText(s.optString("upi_id", ""));
                                switchUpiEnabled.setChecked(s.optInt("upi_enabled", 0) == 1);
                                switchCashEnabled.setChecked(s.optInt("cash_enabled", 1) == 1);
                                existingQrPath = s.optString("qr_image", "");
                                if (!existingQrPath.isEmpty()) {
                                    cardQrUpload.setVisibility(View.GONE);
                                    cardQrPreview.setVisibility(View.VISIBLE);
                                    String fullUrl = ApiClient.BASE_URL + existingQrPath.replace("../", "");
                                    Glide.with(AdminPaymentSettingsActivity.this)
                                            .load(fullUrl)
                                            .fitCenter()
                                            .into(ivQrPreview);
                                }
                            }
                        }
                    } catch (Exception e) {
                        Toast.makeText(AdminPaymentSettingsActivity.this, "Failed to parse settings", Toast.LENGTH_SHORT).show();
                    }
                }
            }

            @Override
            public void onFailure(Call<ResponseBody> call, Throwable t) {
                progressBar.setVisibility(View.GONE);
                Toast.makeText(AdminPaymentSettingsActivity.this, "Network error: " + t.getMessage(), Toast.LENGTH_SHORT).show();
            }
        });
    }

    private void saveSettings() {
        String businessName = etBusinessName.getText() != null ? etBusinessName.getText().toString().trim() : "";
        String upiId = etUpiId.getText() != null ? etUpiId.getText().toString().trim() : "";
        boolean upiOn = switchUpiEnabled.isChecked();
        boolean cashOn = switchCashEnabled.isChecked();

        if (businessName.isEmpty()) {
            etBusinessName.setError("Business name is required");
            return;
        }
        if (upiOn && upiId.isEmpty()) {
            etUpiId.setError("Enter a valid UPI ID to enable UPI");
            return;
        }
        if (upiOn && selectedQrUri == null && existingQrPath.isEmpty()) {
            Toast.makeText(this, "Please upload a Merchant QR Code image to enable UPI", Toast.LENGTH_LONG).show();
            return;
        }
        if (!upiOn && !cashOn) {
            Toast.makeText(this, "At least one payment method must be enabled", Toast.LENGTH_SHORT).show();
            return;
        }

        btnSave.setEnabled(false);
        btnSave.setText("Saving...");
        progressBar.setVisibility(View.VISIBLE);

        RequestBody rbBusiness = RequestBody.create(MediaType.parse("text/plain"), businessName);
        RequestBody rbUpi = RequestBody.create(MediaType.parse("text/plain"), upiId);
        RequestBody rbUpiEn = RequestBody.create(MediaType.parse("text/plain"), upiOn ? "1" : "0");
        RequestBody rbCashEn = RequestBody.create(MediaType.parse("text/plain"), cashOn ? "1" : "0");
        RequestBody rbRemoveQr = RequestBody.create(MediaType.parse("text/plain"), removeQr ? "1" : "0");

        MultipartBody.Part qrPart = null;
        if (selectedQrUri != null) {
            File file = copyUriToCache(selectedQrUri, "qr_upload.png");
            if (file != null) {
                RequestBody fileBody = RequestBody.create(MediaType.parse("image/png"), file);
                qrPart = MultipartBody.Part.createFormData("qr_image", file.getName(), fileBody);
            }
        }

        apiService.updatePaymentSettings(rbBusiness, rbUpi, rbUpiEn, rbCashEn, rbRemoveQr, qrPart)
                .enqueue(new Callback<ResponseBody>() {
                    @Override
                    public void onResponse(Call<ResponseBody> call, Response<ResponseBody> response) {
                        btnSave.setEnabled(true);
                        btnSave.setText("Save Payment Settings");
                        progressBar.setVisibility(View.GONE);
                        if (response.isSuccessful() && response.body() != null) {
                            try {
                                JSONObject json = new JSONObject(response.body().string());
                                String msg = json.optString("message", "Saved");
                                Toast.makeText(AdminPaymentSettingsActivity.this, msg, Toast.LENGTH_SHORT).show();
                                if ("success".equalsIgnoreCase(json.optString("status"))) {
                                    JSONObject s = json.optJSONObject("settings");
                                    if (s != null) {
                                        existingQrPath = s.optString("qr_image", "");
                                        selectedQrUri = null;
                                        removeQr = false;
                                    }
                                    finish();
                                }
                            } catch (Exception e) {
                                Toast.makeText(AdminPaymentSettingsActivity.this, "Unexpected response", Toast.LENGTH_SHORT).show();
                            }
                        } else {
                            Toast.makeText(AdminPaymentSettingsActivity.this, "Failed to save settings", Toast.LENGTH_SHORT).show();
                        }
                    }

                    @Override
                    public void onFailure(Call<ResponseBody> call, Throwable t) {
                        btnSave.setEnabled(true);
                        btnSave.setText("Save Payment Settings");
                        progressBar.setVisibility(View.GONE);
                        Toast.makeText(AdminPaymentSettingsActivity.this, "Error: " + t.getMessage(), Toast.LENGTH_SHORT).show();
                    }
                });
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
}
