package com.example.millx;

import android.os.Bundle;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.RatingBar;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.google.android.material.button.MaterialButton;

import org.json.JSONObject;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import okhttp3.ResponseBody;
import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class SendFeedbackActivity extends AppCompatActivity {

    private EditText etName, etEmail, etMessage;
    private LinearLayout layoutTargetSelector;
    private TextView tvScreenTitle, tvTargetLabel, tvRatingLabel;
    private Spinner spinnerTarget;
    private RatingBar ratingBar;
    private MaterialButton btnSubmit;
    private ProgressBar progressSubmit;
    private ApiService apiService;
    private boolean isSubmitting = false;

    private String feedbackType = "app";
    private int preselectedMachineId = -1;
    private int preselectedProductId = -1;
    private final List<Integer> targetIds = new ArrayList<>();
    private final List<String> targetNames = new ArrayList<>();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_send_feedback);

        String typeExtra = getIntent().getStringExtra("feedback_type");
        if (typeExtra != null && !typeExtra.trim().isEmpty()) {
            feedbackType = typeExtra.trim().toLowerCase();
        }
        preselectedMachineId = getIntent().getIntExtra("machine_id", -1);
        preselectedProductId = getIntent().getIntExtra("product_id", -1);

        apiService = ApiClient.getClient().create(ApiService.class);

        ImageView btnBack = findViewById(R.id.btn_back);
        if (btnBack != null) btnBack.setOnClickListener(v -> finish());

        tvScreenTitle = findViewById(R.id.tv_screen_title);
        tvTargetLabel = findViewById(R.id.tv_target_label);
        tvRatingLabel = findViewById(R.id.tv_rating_label);
        layoutTargetSelector = findViewById(R.id.layout_target_selector);
        spinnerTarget = findViewById(R.id.spinner_target);

        etName = findViewById(R.id.et_customer_name);
        etEmail = findViewById(R.id.et_customer_email);
        etMessage = findViewById(R.id.et_feedback_message);
        ratingBar = findViewById(R.id.rating_bar);
        btnSubmit = findViewById(R.id.btn_submit_feedback);
        progressSubmit = findViewById(R.id.progress_submit);

        etName.setText(new SessionManager(this).getUserName());
        fetchProfileDetails();
        configureFormForType();

        btnSubmit.setOnClickListener(v -> submitFeedback());
    }

    private void configureFormForType() {
        if ("machine".equals(feedbackType)) {
            tvScreenTitle.setText("Machine Feedback");
            tvTargetLabel.setText("SELECT MACHINE");
            tvRatingLabel.setText("MACHINE RATING (1 TO 5 STARS)");
            layoutTargetSelector.setVisibility(View.VISIBLE);
            loadMachines();
        } else if ("product".equals(feedbackType)) {
            tvScreenTitle.setText("Product Feedback");
            tvTargetLabel.setText("SELECT PRODUCT");
            tvRatingLabel.setText("PRODUCT RATING (1 TO 5 STARS)");
            layoutTargetSelector.setVisibility(View.VISIBLE);
            loadProducts();
        } else {
            feedbackType = "app";
            tvScreenTitle.setText("App Feedback");
            tvRatingLabel.setText("APP RATING (1 TO 5 STARS)");
            layoutTargetSelector.setVisibility(View.GONE);
        }
    }

    private void loadMachines() {
        apiService.getUserMachines().enqueue(new Callback<List<Machine>>() {
            @Override
            public void onResponse(Call<List<Machine>> call, Response<List<Machine>> response) {
                if (response.isSuccessful() && response.body() != null) {
                    targetIds.clear();
                    targetNames.clear();
                    for (Machine m : response.body()) {
                        targetIds.add(m.getId());
                        targetNames.add(m.getMachineName());
                    }
                    ArrayAdapter<String> adapter = new ArrayAdapter<>(
                            SendFeedbackActivity.this,
                            android.R.layout.simple_spinner_dropdown_item,
                            targetNames
                    );
                    spinnerTarget.setAdapter(adapter);
                    if (preselectedMachineId > 0) {
                        int idx = targetIds.indexOf(preselectedMachineId);
                        if (idx >= 0) spinnerTarget.setSelection(idx);
                    }
                }
            }

            @Override
            public void onFailure(Call<List<Machine>> call, Throwable t) {
                Toast.makeText(SendFeedbackActivity.this, "Failed to load machines", Toast.LENGTH_SHORT).show();
            }
        });
    }

    private void loadProducts() {
        // Fetch user's ordered products first; if none, fall back to all products
        apiService.getOrderStatus().enqueue(new Callback<OrderResponse>() {
            @Override
            public void onResponse(Call<OrderResponse> call, Response<OrderResponse> orderResp) {
                Set<String> orderedNames = new HashSet<>();
                if (orderResp.isSuccessful() && orderResp.body() != null && orderResp.body().getOrders() != null) {
                    for (Order o : orderResp.body().getOrders()) {
                        if (o.getProductName() != null) {
                            orderedNames.add(o.getProductName().trim().toLowerCase());
                        }
                    }
                }
                fetchPricesList(orderedNames);
            }

            @Override
            public void onFailure(Call<OrderResponse> call, Throwable t) {
                fetchPricesList(new HashSet<>());
            }
        });
    }

    private void fetchPricesList(Set<String> orderedNames) {
        apiService.getPrices().enqueue(new Callback<List<Product>>() {
            @Override
            public void onResponse(Call<List<Product>> call, Response<List<Product>> response) {
                if (response.isSuccessful() && response.body() != null) {
                    targetIds.clear();
                    targetNames.clear();
                    for (Product p : response.body()) {
                        if (orderedNames.isEmpty() || (p.getName() != null && orderedNames.contains(p.getName().trim().toLowerCase()))) {
                            targetIds.add(p.getId());
                            targetNames.add(p.getName());
                        }
                    }
                    if (targetIds.isEmpty() || (preselectedProductId > 0 && !targetIds.contains(preselectedProductId))) {
                        targetIds.clear();
                        targetNames.clear();
                        for (Product p : response.body()) {
                            targetIds.add(p.getId());
                            targetNames.add(p.getName());
                        }
                    }
                    ArrayAdapter<String> adapter = new ArrayAdapter<>(
                            SendFeedbackActivity.this,
                            android.R.layout.simple_spinner_dropdown_item,
                            targetNames
                    );
                    spinnerTarget.setAdapter(adapter);
                    if (preselectedProductId > 0) {
                        int idx = targetIds.indexOf(preselectedProductId);
                        if (idx >= 0) spinnerTarget.setSelection(idx);
                    }
                }
            }

            @Override
            public void onFailure(Call<List<Product>> call, Throwable t) {
                Toast.makeText(SendFeedbackActivity.this, "Failed to load products", Toast.LENGTH_SHORT).show();
            }
        });
    }

    private void fetchProfileDetails() {
        int userId = new SessionManager(this).getUserId();
        if (userId <= 0) return;

        apiService.getUserProfile(userId).enqueue(new Callback<ProfileResponse>() {
            @Override
            public void onResponse(Call<ProfileResponse> call, Response<ProfileResponse> response) {
                if (response.isSuccessful() && response.body() != null
                        && "success".equalsIgnoreCase(response.body().status)
                        && response.body().data != null) {
                    if (response.body().data.name != null) etName.setText(response.body().data.name);
                    if (response.body().data.email != null) etEmail.setText(response.body().data.email);
                }
            }

            @Override
            public void onFailure(Call<ProfileResponse> call, Throwable t) {}
        });
    }

    private void setLoading(boolean loading) {
        isSubmitting = loading;
        btnSubmit.setEnabled(!loading);
        btnSubmit.setText(loading ? "Submitting..." : "Submit Feedback");
        if (progressSubmit != null) {
            progressSubmit.setVisibility(loading ? View.VISIBLE : View.GONE);
        }
    }

    private void submitFeedback() {
        if (isSubmitting) return;

        String message = etMessage.getText() != null ? etMessage.getText().toString().trim() : "";
        if (message.isEmpty()) {
            etMessage.setError("Please enter your feedback message");
            etMessage.requestFocus();
            return;
        }

        int rating = Math.max(1, Math.min(5, Math.round(ratingBar.getRating())));
        Map<String, Object> body = new HashMap<>();
        body.put("feedback_type", feedbackType);
        body.put("rating", rating);
        body.put("message", message);

        if ("machine".equals(feedbackType)) {
            int pos = spinnerTarget.getSelectedItemPosition();
            if (pos < 0 || pos >= targetIds.size()) {
                Toast.makeText(this, "Please select a machine", Toast.LENGTH_SHORT).show();
                return;
            }
            body.put("machine_id", targetIds.get(pos));
            body.put("category", "Machine Feedback");
        } else if ("product".equals(feedbackType)) {
            int pos = spinnerTarget.getSelectedItemPosition();
            if (pos < 0 || pos >= targetIds.size()) {
                Toast.makeText(this, "Please select a product", Toast.LENGTH_SHORT).show();
                return;
            }
            body.put("product_id", targetIds.get(pos));
            body.put("category", "Product Feedback");
        } else {
            body.put("category", "App Feedback");
        }

        setLoading(true);
        apiService.submitDetailedFeedback(body).enqueue(new Callback<ResponseBody>() {
            @Override
            public void onResponse(Call<ResponseBody> call, Response<ResponseBody> response) {
                setLoading(false);
                if (response.isSuccessful() && response.body() != null) {
                    try {
                        JSONObject json = new JSONObject(response.body().string());
                        if ("success".equalsIgnoreCase(json.optString("status"))) {
                            Toast.makeText(SendFeedbackActivity.this, "Feedback submitted successfully!", Toast.LENGTH_SHORT).show();
                            finish();
                            return;
                        }
                        Toast.makeText(SendFeedbackActivity.this, json.optString("message", "Submission failed"), Toast.LENGTH_LONG).show();
                    } catch (Exception e) {
                        Toast.makeText(SendFeedbackActivity.this, "Feedback submitted successfully!", Toast.LENGTH_SHORT).show();
                        finish();
                    }
                } else {
                    Toast.makeText(SendFeedbackActivity.this, "Failed to submit feedback", Toast.LENGTH_SHORT).show();
                }
            }

            @Override
            public void onFailure(Call<ResponseBody> call, Throwable t) {
                setLoading(false);
                Toast.makeText(SendFeedbackActivity.this, "Network error: " + t.getMessage(), Toast.LENGTH_SHORT).show();
            }
        });
    }
}
