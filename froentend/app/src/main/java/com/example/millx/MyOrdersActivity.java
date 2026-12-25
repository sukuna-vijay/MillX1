package com.example.millx;

import android.content.Intent;
import android.os.Bundle;
import android.widget.ImageView;
import android.widget.Toast;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import androidx.swiperefreshlayout.widget.SwipeRefreshLayout;
import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class MyOrdersActivity extends AppCompatActivity implements OrderAdapter.OnOrderCancelListener {

    private RecyclerView recyclerView;
    private OrderAdapter adapter;
    private ApiService apiService;
    private SwipeRefreshLayout swipeRefresh;
    private android.widget.TextView tvEmpty;
    private java.util.List<Order> currentOrders = new java.util.ArrayList<>();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_my_orders);

        recyclerView = findViewById(R.id.recycler_orders);
        recyclerView.setLayoutManager(new LinearLayoutManager(this));

        ImageView btnBack = findViewById(R.id.btn_back);
        if (btnBack != null) {
            btnBack.setOnClickListener(v -> finish());
        }

        tvEmpty = findViewById(R.id.tv_empty);

        ImageView btnClearHistory = findViewById(R.id.btn_clear_history);
        if (btnClearHistory != null) {
            btnClearHistory.setOnClickListener(v -> confirmClearHistory());
        }

        swipeRefresh = findViewById(R.id.swipe_refresh);
        if (swipeRefresh != null) {
            swipeRefresh.setOnRefreshListener(this::fetchOrders);
        }

        setupRetrofit();
        fetchOrders();
    }

    private void setupRetrofit() {
        apiService = ApiClient.getClient().create(ApiService.class);
    }

    private void fetchOrders() {
        apiService.getOrderStatus().enqueue(new Callback<OrderResponse>() {
            @Override
            public void onResponse(Call<OrderResponse> call, Response<OrderResponse> response) {
                if (swipeRefresh != null) swipeRefresh.setRefreshing(false);
                if (response.isSuccessful() && response.body() != null) {
                    if ("success".equals(response.body().getStatus())) {
                        currentOrders = response.body().getOrders() != null
                                ? response.body().getOrders()
                                : new java.util.ArrayList<>();
                        adapter = new OrderAdapter(MyOrdersActivity.this, currentOrders, MyOrdersActivity.this);
                        recyclerView.setAdapter(adapter);
                        if (tvEmpty != null) {
                            tvEmpty.setVisibility(currentOrders.isEmpty() ? android.view.View.VISIBLE : android.view.View.GONE);
                        }
                    } else {
                        currentOrders.clear();
                        if (adapter != null) adapter.notifyDataSetChanged();
                        if (tvEmpty != null) tvEmpty.setVisibility(android.view.View.VISIBLE);
                        String msg = response.body().getMessage();
                        Toast.makeText(MyOrdersActivity.this, msg != null ? msg : "No orders found", Toast.LENGTH_SHORT).show();
                    }
                } else {
                    Toast.makeText(MyOrdersActivity.this, "Failed to load orders: " + response.code(), Toast.LENGTH_SHORT).show();
                }
            }

            @Override
            public void onFailure(Call<OrderResponse> call, Throwable t) {
                if (swipeRefresh != null) swipeRefresh.setRefreshing(false);
                Toast.makeText(MyOrdersActivity.this, "Error: " + t.getMessage(), Toast.LENGTH_SHORT).show();
            }
        });
    }

    @Override
    public void onCancelClick(Order order) {
        new androidx.appcompat.app.AlertDialog.Builder(this)
                .setTitle("Cancel Order")
                .setMessage("Are you sure you want to cancel this order?")
                .setPositiveButton("Yes, Cancel", (dialog, which) -> {
                    performCancellation(order.getOrderId());
                })
                .setNegativeButton("No", null)
                .show();
    }

    private void performCancellation(int orderId) {
        java.util.Map<String, Integer> body = new java.util.HashMap<>();
        body.put("order_id", orderId);

        apiService.cancelOrder(body).enqueue(new Callback<okhttp3.ResponseBody>() {
            @Override
            public void onResponse(Call<okhttp3.ResponseBody> call, Response<okhttp3.ResponseBody> response) {
                if (response.isSuccessful() && response.body() != null) {
                    try {
                        org.json.JSONObject json = new org.json.JSONObject(response.body().string());
                        String status = json.optString("status");
                        String msg = json.optString("message", "Order cancelled successfully");
                        Toast.makeText(MyOrdersActivity.this, msg, Toast.LENGTH_SHORT).show();
                        if ("success".equalsIgnoreCase(status)) {
                            fetchOrders();
                        }
                    } catch (Exception e) {
                        Toast.makeText(MyOrdersActivity.this, "Order cancelled successfully", Toast.LENGTH_SHORT).show();
                        fetchOrders();
                    }
                } else {
                    Toast.makeText(MyOrdersActivity.this, "Failed to cancel order", Toast.LENGTH_SHORT).show();
                }
            }

            @Override
            public void onFailure(Call<okhttp3.ResponseBody> call, Throwable t) {
                Toast.makeText(MyOrdersActivity.this, "Error: " + t.getMessage(), Toast.LENGTH_SHORT).show();
            }
        });
    }

    private void confirmClearHistory() {
        if (currentOrders == null || currentOrders.isEmpty()) {
            Toast.makeText(this, "No Order History Found", Toast.LENGTH_SHORT).show();
            return;
        }
        new androidx.appcompat.app.AlertDialog.Builder(this)
                .setTitle("Clear History")
                .setMessage("Are you sure you want to clear your order history?")
                .setPositiveButton("Clear History", (dialog, which) -> performClearHistory())
                .setNegativeButton("Cancel", null)
                .show();
    }

    private void performClearHistory() {
        apiService.clearUserOrderHistory().enqueue(new Callback<okhttp3.ResponseBody>() {
            @Override
            public void onResponse(Call<okhttp3.ResponseBody> call, Response<okhttp3.ResponseBody> response) {
                if (response.isSuccessful()) {
                    Toast.makeText(MyOrdersActivity.this, "Order history cleared successfully", Toast.LENGTH_SHORT).show();
                    fetchOrders();
                } else {
                    Toast.makeText(MyOrdersActivity.this, "Failed to clear order history", Toast.LENGTH_SHORT).show();
                }
            }

            @Override
            public void onFailure(Call<okhttp3.ResponseBody> call, Throwable t) {
                Toast.makeText(MyOrdersActivity.this, "Error: " + t.getMessage(), Toast.LENGTH_SHORT).show();
            }
        });
    }
}
