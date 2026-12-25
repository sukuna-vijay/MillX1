package com.example.millx;

import android.content.res.ColorStateList;
import android.graphics.Color;
import android.os.Bundle;
import android.view.View;
import android.widget.ImageView;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import androidx.swiperefreshlayout.widget.SwipeRefreshLayout;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import okhttp3.ResponseBody;
import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class UserFeedbackActivity extends AppCompatActivity implements FeedbackAdapter.OnFeedbackDeleteListener {

    private RecyclerView recyclerView;
    private FeedbackAdapter adapter;
    private SwipeRefreshLayout swipeRefresh;
    private ProgressBar progressBar;
    private TextView tvEmpty, tvTotal, tvAvgRating;
    private TextView tabAll, tabMachine, tabProduct, tabApp;
    private String currentFilter = "";
    private ApiService apiService;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_user_feedback);

        apiService = ApiClient.getClient().create(ApiService.class);

        ImageView btnBack = findViewById(R.id.btn_back);
        if (btnBack != null) btnBack.setOnClickListener(v -> finish());

        tvTotal = findViewById(R.id.tv_total_feedback);
        tvAvgRating = findViewById(R.id.tv_avg_rating);
        tvEmpty = findViewById(R.id.tv_empty);
        progressBar = findViewById(R.id.progress_bar);
        swipeRefresh = findViewById(R.id.swipe_refresh);

        tabAll = findViewById(R.id.tab_all);
        tabMachine = findViewById(R.id.tab_machine);
        tabProduct = findViewById(R.id.tab_product);
        tabApp = findViewById(R.id.tab_app);

        tabAll.setOnClickListener(v -> selectTab(""));
        tabMachine.setOnClickListener(v -> selectTab("machine"));
        tabProduct.setOnClickListener(v -> selectTab("product"));
        tabApp.setOnClickListener(v -> selectTab("app"));

        recyclerView = findViewById(R.id.rv_feedbacks);
        recyclerView.setLayoutManager(new LinearLayoutManager(this));
        adapter = new FeedbackAdapter(this, new ArrayList<>(), this);
        recyclerView.setAdapter(adapter);

        if (swipeRefresh != null) {
            swipeRefresh.setOnRefreshListener(this::fetchFeedbacks);
        }

        fetchFeedbacks();
    }

    @Override
    protected void onResume() {
        super.onResume();
        fetchFeedbacks();
    }

    private void selectTab(String filter) {
        currentFilter = filter;
        styleTab(tabAll, "".equals(filter));
        styleTab(tabMachine, "machine".equals(filter));
        styleTab(tabProduct, "product".equals(filter));
        styleTab(tabApp, "app".equals(filter));
        fetchFeedbacks();
    }

    private void styleTab(TextView tab, boolean selected) {
        if (selected) {
            tab.setBackgroundResource(R.drawable.chip_selected_bg);
            tab.setBackgroundTintList(ColorStateList.valueOf(Color.parseColor("#4F7E1C")));
            tab.setTextColor(Color.WHITE);
        } else {
            tab.setBackgroundResource(R.drawable.chip_unselected_bg);
            tab.setBackgroundTintList(null);
            tab.setTextColor(Color.parseColor("#4F7E1C"));
        }
    }

    private void fetchFeedbacks() {
        if (progressBar != null) progressBar.setVisibility(View.VISIBLE);
        Call<ResponseBody> call = currentFilter.isEmpty()
                ? apiService.getAdminFeedbacks()
                : apiService.getAdminFeedbacksByType(currentFilter);

        call.enqueue(new Callback<ResponseBody>() {
            @Override
            public void onResponse(Call<ResponseBody> call, Response<ResponseBody> response) {
                if (progressBar != null) progressBar.setVisibility(View.GONE);
                if (swipeRefresh != null) swipeRefresh.setRefreshing(false);
                if (response.isSuccessful() && response.body() != null) {
                    try {
                        JSONObject json = new JSONObject(response.body().string());
                        if ("success".equalsIgnoreCase(json.optString("status"))) {
                            JSONArray arr = json.optJSONArray("feedback");
                            List<FeedbackAdapter.FeedbackItem> items = new ArrayList<>();
                            int sumRating = 0;
                            if (arr != null) {
                                for (int i = 0; i < arr.length(); i++) {
                                    JSONObject o = arr.getJSONObject(i);
                                    FeedbackAdapter.FeedbackItem item = new FeedbackAdapter.FeedbackItem();
                                    item.id = o.optInt("id");
                                    item.feedbackType = o.optString("feedback_type", "app");
                                    item.rating = o.optInt("rating", 5);
                                    item.category = o.optString("category", "App Feedback");
                                    item.machineName = o.isNull("machine_name") ? "" : o.optString("machine_name");
                                    item.productName = o.isNull("product_name") ? "" : o.optString("product_name");
                                    item.message = o.optString("message");
                                    item.createdAt = o.optString("created_at");
                                    item.userName = o.optString("user_name");
                                    item.userEmail = o.optString("user_email");
                                    sumRating += item.rating;
                                    items.add(item);
                                }
                            }
                            adapter.updateList(items);
                            if (tvTotal != null) tvTotal.setText(String.valueOf(items.size()));
                            if (tvAvgRating != null) {
                                double avg = items.isEmpty() ? 0.0 : (double) sumRating / items.size();
                                tvAvgRating.setText(String.format(Locale.getDefault(), "%.1f ★", avg));
                            }
                            if (tvEmpty != null) {
                                tvEmpty.setVisibility(items.isEmpty() ? View.VISIBLE : View.GONE);
                            }
                        }
                    } catch (Exception e) {
                        Toast.makeText(UserFeedbackActivity.this, "Error parsing feedback", Toast.LENGTH_SHORT).show();
                    }
                } else {
                    Toast.makeText(UserFeedbackActivity.this, "Failed to load feedback", Toast.LENGTH_SHORT).show();
                }
            }

            @Override
            public void onFailure(Call<ResponseBody> call, Throwable t) {
                if (progressBar != null) progressBar.setVisibility(View.GONE);
                if (swipeRefresh != null) swipeRefresh.setRefreshing(false);
                Toast.makeText(UserFeedbackActivity.this, "Error loading feedback: " + t.getMessage(), Toast.LENGTH_SHORT).show();
            }
        });
    }

    @Override
    public void onDeleteClick(FeedbackAdapter.FeedbackItem item) {
        new AlertDialog.Builder(this)
                .setTitle("Delete Feedback")
                .setMessage("Are you sure you want to delete this feedback?")
                .setPositiveButton("Delete", (dialog, which) -> deleteFeedback(item.id))
                .setNegativeButton("Cancel", null)
                .show();
    }

    private void deleteFeedback(int feedbackId) {
        Map<String, Integer> body = new HashMap<>();
        body.put("id", feedbackId);
        apiService.deleteAdminFeedback(body).enqueue(new Callback<ResponseBody>() {
            @Override
            public void onResponse(Call<ResponseBody> call, Response<ResponseBody> response) {
                if (response.isSuccessful()) {
                    Toast.makeText(UserFeedbackActivity.this, "Feedback deleted successfully", Toast.LENGTH_SHORT).show();
                    fetchFeedbacks();
                } else {
                    Toast.makeText(UserFeedbackActivity.this, "Failed to delete feedback", Toast.LENGTH_SHORT).show();
                }
            }

            @Override
            public void onFailure(Call<ResponseBody> call, Throwable t) {
                Toast.makeText(UserFeedbackActivity.this, "Error: " + t.getMessage(), Toast.LENGTH_SHORT).show();
            }
        });
    }
}
