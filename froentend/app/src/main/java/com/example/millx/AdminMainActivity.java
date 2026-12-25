package com.example.millx;

import android.Manifest;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.View;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.RelativeLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.OnBackPressedCallback;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import androidx.swiperefreshlayout.widget.SwipeRefreshLayout;

import com.google.android.material.card.MaterialCardView;

import java.util.ArrayList;
import java.util.List;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class AdminMainActivity extends AppCompatActivity {

    private boolean doubleBackToExitPressedOnce = false;
    private SwipeRefreshLayout swipeRefresh;
    private TextView tvNotificationCount, tvAdminWelcomeName;
    private TextView tvKpiMachinesCount, tvKpiMachinesActive;
    private TextView tvOrdersBadge, tvEmptyActivity;
    private RecyclerView rvRecentActivity;
    private RecentActivityAdapter activityAdapter;
    private ApiService apiService;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_admin_main);

        apiService = ApiClient.getClient().create(ApiService.class);

        initViews();
        setupClickListeners();
        setupBackPress();
        requestNotificationPermissionIfNeeded();
        loadAdminHeader();
        fetchDashboardData();
    }

    private void initViews() {
        swipeRefresh = findViewById(R.id.swipe_refresh);
        tvNotificationCount = findViewById(R.id.tv_notification_count);
        tvAdminWelcomeName = findViewById(R.id.tv_admin_welcome_name);
        tvKpiMachinesCount = findViewById(R.id.tv_kpi_machines_count);
        tvKpiMachinesActive = findViewById(R.id.tv_kpi_machines_active);
        tvOrdersBadge = findViewById(R.id.tv_orders_badge);
        tvEmptyActivity = findViewById(R.id.tv_empty_activity);

        rvRecentActivity = findViewById(R.id.rv_recent_activity);
        if (rvRecentActivity != null) {
            rvRecentActivity.setLayoutManager(new LinearLayoutManager(this));
            activityAdapter = new RecentActivityAdapter(this, new ArrayList<>());
            activityAdapter.setOnActivityDeleteListener(this::confirmDeleteActivity);
            rvRecentActivity.setAdapter(activityAdapter);
        }

        if (swipeRefresh != null) {
            swipeRefresh.setColorSchemeColors(0xFF2E7D22);
            swipeRefresh.setOnRefreshListener(this::fetchDashboardData);
        }
    }

    private void setupClickListeners() {
        ImageView btnMenu = findViewById(R.id.btn_admin_menu);
        if (btnMenu != null) {
            btnMenu.setOnClickListener(v -> startActivity(new Intent(this, AdminMenuActivity.class)));
        }

        RelativeLayout btnNotification = findViewById(R.id.btn_notification);
        if (btnNotification != null) {
            btnNotification.setOnClickListener(v -> startActivity(new Intent(this, AdminNotificationActivity.class)));
        }

        // Machine summary card -> Machine Details
        MaterialCardView cardKpiMachines = findViewById(R.id.card_kpi_machines);
        if (cardKpiMachines != null) {
            cardKpiMachines.setOnClickListener(v -> startActivity(new Intent(this, AdminMachineManagementActivity.class)));
        }

        // 4 Final Admin Dashboard Shortcuts: Machine Details, Products, Customer Orders, Feedback
        MaterialCardView btnMachineDetails = findViewById(R.id.btn_machine_details);
        if (btnMachineDetails != null) {
            btnMachineDetails.setOnClickListener(v -> startActivity(new Intent(this, AdminMachineManagementActivity.class)));
        }

        MaterialCardView btnProducts = findViewById(R.id.btn_products);
        if (btnProducts != null) {
            btnProducts.setOnClickListener(v -> startActivity(new Intent(this, ManageCustomerOrdersActivity.class)));
        }

        MaterialCardView btnCustomerOrders = findViewById(R.id.btn_customer_orders);
        if (btnCustomerOrders != null) {
            btnCustomerOrders.setOnClickListener(v -> startActivity(new Intent(this, CustomerProductOrdersActivity.class)));
        }

        MaterialCardView btnFeedback = findViewById(R.id.btn_feedback);
        if (btnFeedback != null) {
            btnFeedback.setOnClickListener(v -> startActivity(new Intent(this, UserFeedbackActivity.class)));
        }

        TextView btnViewAll = findViewById(R.id.btn_view_all_activity);
        if (btnViewAll != null) {
            btnViewAll.setOnClickListener(v -> startActivity(new Intent(this, AdminNotificationActivity.class)));
        }

        TextView btnClearActivity = findViewById(R.id.btn_clear_activity_history);
        if (btnClearActivity != null) {
            btnClearActivity.setOnClickListener(v -> confirmClearActivityHistory());
        }

        // Bottom Navigation (Home, Profile, Feedback)
        LinearLayout navHome = findViewById(R.id.nav_home);
        if (navHome != null) {
            navHome.setOnClickListener(v -> fetchDashboardData());
        }

        LinearLayout navProfile = findViewById(R.id.nav_profile);
        if (navProfile != null) {
            navProfile.setOnClickListener(v -> startActivity(new Intent(this, AdminProfileActivity.class)));
        }

        LinearLayout navFeedback = findViewById(R.id.nav_feedback);
        if (navFeedback != null) {
            navFeedback.setOnClickListener(v -> startActivity(new Intent(this, UserFeedbackActivity.class)));
        }
    }

    private void requestNotificationPermissionIfNeeded() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS)
                    != PackageManager.PERMISSION_GRANTED) {
                ActivityCompat.requestPermissions(this, new String[]{Manifest.permission.POST_NOTIFICATIONS}, 102);
            }
        }
    }

    private void setupBackPress() {
        getOnBackPressedDispatcher().addCallback(this, new OnBackPressedCallback(true) {
            @Override
            public void handleOnBackPressed() {
                if (doubleBackToExitPressedOnce) {
                    finishAffinity();
                    return;
                }
                doubleBackToExitPressedOnce = true;
                Toast.makeText(AdminMainActivity.this, "Please click BACK again to exit", Toast.LENGTH_SHORT).show();
                new Handler(Looper.getMainLooper()).postDelayed(() -> doubleBackToExitPressedOnce = false, 2000);
            }
        });
    }

    @Override
    protected void onResume() {
        super.onResume();
        loadAdminHeader();
        fetchDashboardData();
    }

    private void loadAdminHeader() {
        SessionManager session = new SessionManager(this);
        String name = session.getUserName();
        if (tvAdminWelcomeName != null) {
            tvAdminWelcomeName.setText((name != null && !name.trim().isEmpty()) ? name.trim() : "Admin");
        }
    }

    private void fetchDashboardData() {
        if (apiService == null) {
            apiService = ApiClient.getClient().create(ApiService.class);
        }
        apiService.getAdminDashboard().enqueue(new Callback<DashboardResponse>() {
            @Override
            public void onResponse(Call<DashboardResponse> call, Response<DashboardResponse> response) {
                if (swipeRefresh != null) swipeRefresh.setRefreshing(false);
                if (response.isSuccessful() && response.body() != null
                        && "success".equals(response.body().getStatus())
                        && response.body().getData() != null) {
                    bindDashboardData(response.body().getData());
                }
            }

            @Override
            public void onFailure(Call<DashboardResponse> call, Throwable t) {
                if (swipeRefresh != null) swipeRefresh.setRefreshing(false);
            }
        });
    }

    private void bindDashboardData(DashboardResponse.DashboardData data) {
        int totalMachines = data.getTotalMachines() > 0
                ? data.getTotalMachines()
                : (data.getActiveMachines() + data.getInactiveMachines());

        if (tvKpiMachinesCount != null) {
            tvKpiMachinesCount.setText(String.valueOf(totalMachines));
        }
        if (tvKpiMachinesActive != null) {
            tvKpiMachinesActive.setText("Active: " + data.getActiveMachines());
        }

        if (tvOrdersBadge != null) {
            if (data.getOrdersCount() > 0) {
                tvOrdersBadge.setVisibility(View.VISIBLE);
                tvOrdersBadge.setText(String.valueOf(data.getOrdersCount()));
            } else {
                tvOrdersBadge.setVisibility(View.GONE);
            }
        }

        if (tvNotificationCount != null) {
            if (data.getNotificationCount() > 0) {
                tvNotificationCount.setVisibility(View.VISIBLE);
                tvNotificationCount.setText(String.valueOf(data.getNotificationCount()));
            } else {
                tvNotificationCount.setVisibility(View.GONE);
            }
        }

        List<DashboardResponse.ActivityItem> activity = data.getRecentActivity();
        if (activityAdapter != null) {
            List<DashboardResponse.ActivityItem> safeList = activity != null ? activity : new ArrayList<>();
            activityAdapter.updateList(safeList);
            if (tvEmptyActivity != null) {
                tvEmptyActivity.setVisibility(safeList.isEmpty() ? View.VISIBLE : View.GONE);
            }
        }
    }

    private void confirmDeleteActivity(DashboardResponse.ActivityItem item) {
        new androidx.appcompat.app.AlertDialog.Builder(this)
                .setTitle("Delete Activity")
                .setMessage("Are you sure you want to remove this activity?")
                .setPositiveButton("Delete", (dialog, which) -> performDeleteActivity(item.getActivityId(), false))
                .setNegativeButton("Cancel", null)
                .show();
    }

    private void confirmClearActivityHistory() {
        if (activityAdapter == null || activityAdapter.getItemCount() == 0) {
            Toast.makeText(this, "No recent activity", Toast.LENGTH_SHORT).show();
            return;
        }
        new androidx.appcompat.app.AlertDialog.Builder(this)
                .setTitle("Clear History")
                .setMessage("Are you sure you want to clear all recent activity history?")
                .setPositiveButton("Clear History", (dialog, which) -> performDeleteActivity(0, true))
                .setNegativeButton("Cancel", null)
                .show();
    }

    private void performDeleteActivity(int activityId, boolean clearAll) {
        java.util.Map<String, Object> body = new java.util.HashMap<>();
        if (clearAll) {
            body.put("clear_all", true);
        } else {
            body.put("activity_id", activityId);
        }
        apiService.deleteAdminActivity(body).enqueue(new Callback<okhttp3.ResponseBody>() {
            @Override
            public void onResponse(Call<okhttp3.ResponseBody> call, Response<okhttp3.ResponseBody> response) {
                if (response.isSuccessful()) {
                    Toast.makeText(AdminMainActivity.this,
                            clearAll ? "Activity history cleared" : "Activity removed",
                            Toast.LENGTH_SHORT).show();
                    fetchDashboardData();
                } else {
                    Toast.makeText(AdminMainActivity.this, "Failed to update activity history", Toast.LENGTH_SHORT).show();
                }
            }

            @Override
            public void onFailure(Call<okhttp3.ResponseBody> call, Throwable t) {
                Toast.makeText(AdminMainActivity.this, "Error: " + t.getMessage(), Toast.LENGTH_SHORT).show();
            }
        });
    }
}
