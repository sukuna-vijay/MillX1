package com.example.millx;

import android.content.Intent;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.View;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import androidx.swiperefreshlayout.widget.SwipeRefreshLayout;

import com.google.android.material.button.MaterialButton;
import com.google.android.material.floatingactionbutton.FloatingActionButton;

import java.util.ArrayList;
import java.util.List;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class CustomerProductOrdersActivity extends AppCompatActivity {

    private RecyclerView recyclerView;
    private AdminOrderAdapter adapter;
    private SwipeRefreshLayout swipeRefresh;
    private ProgressBar progressBar;
    private TextView tvError, tvEmpty;
    private LinearLayout layoutError;
    private MaterialButton btnRetry;
    private EditText etSearch;
    private ApiService apiService;
    private List<AdminOrder> fullOrderList = new ArrayList<>();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_customer_product_orders);

        apiService = ApiClient.getClient().create(ApiService.class);

        initViews();
        fetchOrders();
    }

    @Override
    protected void onResume() {
        super.onResume();
        fetchOrders();
    }

    private void initViews() {
        ImageView btnBack = findViewById(R.id.btn_back);
        if (btnBack != null) {
            btnBack.setOnClickListener(v -> finish());
        }

        ImageView btnClearHistory = findViewById(R.id.btn_clear_history);
        if (btnClearHistory != null) {
            btnClearHistory.setOnClickListener(v -> showClearHistoryOptions());
        }

        recyclerView = findViewById(R.id.rv_orders);
        if (recyclerView != null) {
            recyclerView.setLayoutManager(new LinearLayoutManager(this));
            adapter = new AdminOrderAdapter(this, new ArrayList<>());
            recyclerView.setAdapter(adapter);
        }

        swipeRefresh = findViewById(R.id.swipe_refresh);
        if (swipeRefresh != null) {
            swipeRefresh.setOnRefreshListener(this::fetchOrders);
        }

        progressBar = findViewById(R.id.progress_bar);
        tvError = findViewById(R.id.tv_error);
        tvEmpty = findViewById(R.id.tv_empty);
        layoutError = findViewById(R.id.layout_error);
        btnRetry = findViewById(R.id.btn_retry);
        etSearch = findViewById(R.id.et_search);

        if (btnRetry != null) {
            btnRetry.setOnClickListener(v -> fetchOrders());
        }

        if (etSearch != null) {
            etSearch.addTextChangedListener(new TextWatcher() {
                @Override
                public void beforeTextChanged(CharSequence s, int start, int count, int after) {}

                @Override
                public void onTextChanged(CharSequence s, int start, int before, int count) {
                    filterOrders(s != null ? s.toString() : "");
                }

                @Override
                public void afterTextChanged(Editable s) {}
            });
        }
    }

    private void fetchOrders() {
        if (progressBar != null) progressBar.setVisibility(View.VISIBLE);
        if (layoutError != null) layoutError.setVisibility(View.GONE);
        if (tvEmpty != null) tvEmpty.setVisibility(View.GONE);

        apiService.getAdminOrders().enqueue(new Callback<AdminOrderResponse>() {
            @Override
            public void onResponse(Call<AdminOrderResponse> call, Response<AdminOrderResponse> response) {
                if (progressBar != null) progressBar.setVisibility(View.GONE);
                if (swipeRefresh != null) swipeRefresh.setRefreshing(false);

                if (response.isSuccessful() && response.body() != null
                        && "success".equalsIgnoreCase(response.body().getStatus())) {
                    List<AdminOrder> orders = response.body().getOrders();
                    fullOrderList = orders != null ? orders : new ArrayList<>();
                    if (adapter != null) {
                        adapter.updateList(fullOrderList);
                    }
                    if (tvEmpty != null) {
                        tvEmpty.setVisibility(fullOrderList.isEmpty() ? View.VISIBLE : View.GONE);
                    }
                } else {
                    if (fullOrderList.isEmpty() && layoutError != null) {
                        layoutError.setVisibility(View.VISIBLE);
                    }
                    Toast.makeText(CustomerProductOrdersActivity.this, "Failed to load orders", Toast.LENGTH_SHORT).show();
                }
            }

            @Override
            public void onFailure(Call<AdminOrderResponse> call, Throwable t) {
                if (progressBar != null) progressBar.setVisibility(View.GONE);
                if (swipeRefresh != null) swipeRefresh.setRefreshing(false);
                if (fullOrderList.isEmpty() && layoutError != null) {
                    layoutError.setVisibility(View.VISIBLE);
                    if (tvError != null) {
                        tvError.setText("Failed to load orders: " + t.getMessage());
                    }
                }
                Toast.makeText(CustomerProductOrdersActivity.this, "Error: " + t.getMessage(), Toast.LENGTH_SHORT).show();
            }
        });
    }

    private void filterOrders(String query) {
        if (fullOrderList == null) return;
        String q = query != null ? query.trim().toLowerCase() : "";
        List<AdminOrder> filtered = new ArrayList<>();
        for (AdminOrder order : fullOrderList) {
            if (order == null) continue;
            String name = order.getUserName() != null ? order.getUserName().toLowerCase() : "";
            String product = order.getProductName() != null ? order.getProductName().toLowerCase() : "";
            String id = String.valueOf(order.getOrderId());
            if (name.contains(q) || product.contains(q) || id.contains(q)) {
                filtered.add(order);
            }
        }
        if (adapter != null) {
            adapter.updateList(filtered);
        }
        if (tvEmpty != null) {
            tvEmpty.setVisibility(filtered.isEmpty() ? View.VISIBLE : View.GONE);
        }
    }

    private void showClearHistoryOptions() {
        if (fullOrderList == null || fullOrderList.isEmpty()) {
            Toast.makeText(this, "No Orders Found", Toast.LENGTH_SHORT).show();
            return;
        }
        String[] options = {
                "Clear Selected Orders",
                "Clear Completed Orders",
                "Clear All Order History"
        };
        new androidx.appcompat.app.AlertDialog.Builder(this)
                .setTitle("Clear Order History")
                .setItems(options, (dialog, which) -> {
                    if (which == 0) {
                        if (!adapter.isSelectionMode()) {
                            adapter.setSelectionMode(true);
                            Toast.makeText(this, "Select orders and tap Clear History icon again", Toast.LENGTH_LONG).show();
                        } else {
                            List<Integer> selected = adapter.getSelectedOrderIds();
                            if (selected.isEmpty()) {
                                Toast.makeText(this, "Please select at least one order", Toast.LENGTH_SHORT).show();
                            } else {
                                confirmClearHistory("selected", selected);
                            }
                        }
                    } else if (which == 1) {
                        confirmClearHistory("completed", null);
                    } else if (which == 2) {
                        confirmClearHistory("all", null);
                    }
                })
                .show();
    }

    private void confirmClearHistory(String mode, List<Integer> selectedIds) {
        new androidx.appcompat.app.AlertDialog.Builder(this)
                .setTitle("Clear Order History")
                .setMessage("Are you sure you want to clear the selected order history?")
                .setPositiveButton("Clear History", (dialog, which) -> performClearHistory(mode, selectedIds))
                .setNegativeButton("Cancel", null)
                .show();
    }

    private void performClearHistory(String mode, List<Integer> selectedIds) {
        java.util.Map<String, Object> body = new java.util.HashMap<>();
        body.put("mode", mode);
        if (selectedIds != null) {
            body.put("order_ids", selectedIds);
        }

        apiService.clearAdminOrderHistory(body).enqueue(new Callback<okhttp3.ResponseBody>() {
            @Override
            public void onResponse(Call<okhttp3.ResponseBody> call, Response<okhttp3.ResponseBody> response) {
                if (response.isSuccessful()) {
                    if (adapter != null) {
                        adapter.setSelectionMode(false);
                    }
                    Toast.makeText(CustomerProductOrdersActivity.this, "Order history cleared successfully", Toast.LENGTH_SHORT).show();
                    fetchOrders();
                } else {
                    Toast.makeText(CustomerProductOrdersActivity.this, "Failed to clear order history", Toast.LENGTH_SHORT).show();
                }
            }

            @Override
            public void onFailure(Call<okhttp3.ResponseBody> call, Throwable t) {
                Toast.makeText(CustomerProductOrdersActivity.this, "Error: " + t.getMessage(), Toast.LENGTH_SHORT).show();
            }
        });
    }
}
