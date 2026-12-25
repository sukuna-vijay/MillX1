package com.example.millx;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.ImageView;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import androidx.swiperefreshlayout.widget.SwipeRefreshLayout;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.List;

import okhttp3.ResponseBody;
import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class NotificationActivity extends AppCompatActivity implements NotificationAdapter.OnNotificationClickListener {

    private RecyclerView recyclerView;
    private NotificationAdapter adapter;
    private SwipeRefreshLayout swipeRefresh;
    private ProgressBar progressBar;
    private TextView tvEmpty, tvHeaderTitle;
    private ApiService apiService;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_notification);

        apiService = ApiClient.getClient().create(ApiService.class);

        ImageView btnBack = findViewById(R.id.btn_back);
        if (btnBack != null) btnBack.setOnClickListener(v -> finish());

        tvHeaderTitle = findViewById(R.id.tv_header_title);
        tvEmpty = findViewById(R.id.tv_empty);
        progressBar = findViewById(R.id.progress_bar);
        swipeRefresh = findViewById(R.id.swipe_refresh);

        recyclerView = findViewById(R.id.rv_notifications);
        recyclerView.setLayoutManager(new LinearLayoutManager(this));
        adapter = new NotificationAdapter(this, new ArrayList<>(), this);
        adapter.setOnNotificationDeleteListener(this::confirmDeleteNotification);
        recyclerView.setAdapter(adapter);

        if (swipeRefresh != null) {
            swipeRefresh.setOnRefreshListener(this::loadNotifications);
        }

        TextView btnMarkAll = findViewById(R.id.btn_mark_read);
        if (btnMarkAll != null) {
            btnMarkAll.setOnClickListener(v -> markAsRead(0, null));
        }

        TextView btnClearAll = findViewById(R.id.btn_clear_all);
        if (btnClearAll != null) {
            btnClearAll.setOnClickListener(v -> confirmClearAllNotifications());
        }

        loadNotifications();
    }

    @Override
    protected void onResume() {
        super.onResume();
        loadNotifications();
    }

    private void loadNotifications() {
        if (progressBar != null) progressBar.setVisibility(View.VISIBLE);
        int userId = new SessionManager(this).getUserId();
        apiService.getNotifications(userId).enqueue(new Callback<ResponseBody>() {
            @Override
            public void onResponse(Call<ResponseBody> call, Response<ResponseBody> response) {
                if (progressBar != null) progressBar.setVisibility(View.GONE);
                if (swipeRefresh != null) swipeRefresh.setRefreshing(false);
                if (response.isSuccessful() && response.body() != null) {
                    try {
                        JSONObject json = new JSONObject(response.body().string());
                        if ("success".equalsIgnoreCase(json.optString("status"))) {
                            int unread = json.optInt("unread_count", 0);
                            if (tvHeaderTitle != null) {
                                tvHeaderTitle.setText(unread > 0 ? "Notifications (" + unread + ")" : "Notifications");
                            }
                            JSONArray arr = json.optJSONArray("notifications");
                            List<NotificationItem> items = new ArrayList<>();
                            if (arr != null) {
                                for (int i = 0; i < arr.length(); i++) {
                                    JSONObject o = arr.getJSONObject(i);
                                    NotificationItem item = new NotificationItem();
                                    item.id = o.optInt("id");
                                    item.userId = o.optInt("user_id");
                                    item.recipientRole = o.optString("recipient_role");
                                    item.title = o.optString("title");
                                    item.message = o.optString("message");
                                    item.type = o.optString("type");
                                    item.relatedRecordId = o.optInt("related_record_id", 0);
                                    item.isRead = o.optInt("is_read", 0);
                                    item.createdAt = o.optString("created_at");
                                    items.add(item);
                                }
                            }
                            adapter.updateList(items);
                            if (tvEmpty != null) {
                                tvEmpty.setVisibility(items.isEmpty() ? View.VISIBLE : View.GONE);
                            }
                        }
                    } catch (Exception e) {
                        Toast.makeText(NotificationActivity.this, "Failed to parse notifications", Toast.LENGTH_SHORT).show();
                    }
                }
            }

            @Override
            public void onFailure(Call<ResponseBody> call, Throwable t) {
                if (progressBar != null) progressBar.setVisibility(View.GONE);
                if (swipeRefresh != null) swipeRefresh.setRefreshing(false);
                Toast.makeText(NotificationActivity.this, "Failed to load notifications", Toast.LENGTH_SHORT).show();
            }
        });
    }

    @Override
    public void onNotificationClick(NotificationItem item) {
        markAsRead(item.id, () -> {
            String title = item.title != null ? item.title.toLowerCase() : "";
            if (title.contains("product") || title.contains("price")) {
                startActivity(new Intent(this, ProductsActivity.class));
            } else {
                startActivity(new Intent(this, MainActivity.class));
            }
        });
    }

    private void markAsRead(int notificationId, Runnable onDone) {
        apiService.markNotificationRead(notificationId).enqueue(new Callback<ResponseBody>() {
            @Override
            public void onResponse(Call<ResponseBody> call, Response<ResponseBody> response) {
                loadNotifications();
                if (onDone != null) {
                    onDone.run();
                } else if (notificationId == 0) {
                    Toast.makeText(NotificationActivity.this, "All notifications marked as read", Toast.LENGTH_SHORT).show();
                }
            }

            @Override
            public void onFailure(Call<ResponseBody> call, Throwable t) {
                if (onDone != null) onDone.run();
            }
        });
    }

    private void confirmDeleteNotification(NotificationItem item) {
        new androidx.appcompat.app.AlertDialog.Builder(this)
                .setTitle("Delete Notification")
                .setMessage("Are you sure you want to delete this notification?")
                .setPositiveButton("Delete", (dialog, which) -> performDeleteNotification(item.id, false))
                .setNegativeButton("Cancel", null)
                .show();
    }

    private void confirmClearAllNotifications() {
        if (adapter == null || adapter.getItemCount() == 0) {
            Toast.makeText(this, "No notifications to clear", Toast.LENGTH_SHORT).show();
            return;
        }
        new androidx.appcompat.app.AlertDialog.Builder(this)
                .setTitle("Clear All Notifications")
                .setMessage("Are you sure you want to clear all your notifications?")
                .setPositiveButton("Clear All", (dialog, which) -> performDeleteNotification(0, true))
                .setNegativeButton("Cancel", null)
                .show();
    }

    private void performDeleteNotification(int id, boolean clearAll) {
        java.util.Map<String, Object> body = new java.util.HashMap<>();
        if (clearAll) {
            body.put("clear_all", true);
        } else {
            body.put("id", id);
        }
        apiService.deleteNotification(body).enqueue(new Callback<ResponseBody>() {
            @Override
            public void onResponse(Call<ResponseBody> call, Response<ResponseBody> response) {
                if (response.isSuccessful()) {
                    Toast.makeText(NotificationActivity.this,
                            clearAll ? "All notifications cleared" : "Notification deleted",
                            Toast.LENGTH_SHORT).show();
                    loadNotifications();
                } else {
                    Toast.makeText(NotificationActivity.this, "Failed to delete notification", Toast.LENGTH_SHORT).show();
                }
            }

            @Override
            public void onFailure(Call<ResponseBody> call, Throwable t) {
                Toast.makeText(NotificationActivity.this, "Error: " + t.getMessage(), Toast.LENGTH_SHORT).show();
            }
        });
    }
}
