package com.example.millx;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import com.bumptech.glide.Glide;
import java.util.List;
import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class MachineDetailsActivity extends AppCompatActivity {

    private Machine machine;
    private RecyclerView recyclerView;
    private MachineProductAdapter adapter;
    private androidx.swiperefreshlayout.widget.SwipeRefreshLayout swipeRefreshLayout;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_machine_details);

        // Get Machine data from Intent
        machine = (Machine) getIntent().getSerializableExtra("machine_data");
        if (machine == null) {
            Toast.makeText(this, "Data not found", Toast.LENGTH_SHORT).show();
            finish();
            return;
        }

        setupViews();
        refreshData();
    }

    private void setupViews() {
        ImageView ivMachineImage = findViewById(R.id.iv_machine_image);
        TextView tvMachineName = findViewById(R.id.tv_machine_name);
        TextView tvStatusBadge = findViewById(R.id.tv_status_badge);
        TextView tvStatusMain = findViewById(R.id.tv_status_main);
        TextView tvUptime = findViewById(R.id.tv_uptime);
        ImageView btnBack = findViewById(R.id.btn_back);

        btnBack.setOnClickListener(v -> finish());

        // Set Data
        tvMachineName.setText(machine.getMachineName());
        
        String status = machine.getMachineStatus();
        if ("Running".equalsIgnoreCase(status) || "active".equalsIgnoreCase(status) || "Available".equalsIgnoreCase(status)) {
            tvStatusBadge.setText("Available");
            tvStatusMain.setText("Active");
            tvStatusMain.setTextColor(getResources().getColor(R.color.status_available));
            // Badge background handled in XML mostly, but can be dynamic
        } else {
            tvStatusBadge.setText("Not Available");
            tvStatusMain.setText("Inactive");
            tvStatusMain.setTextColor(getResources().getColor(R.color.status_repair));
        }

        // Dynamic Uptime
        int uptimeHours = (machine.getId() * 19) % 240 + 15;
        int uptimeMins = (machine.getId() * 7) % 60;
        tvUptime.setText("Uptime: " + uptimeHours + "h " + uptimeMins + "m");

        // Set specifications dynamically
        TextView tvCapacity = findViewById(R.id.tv_capacity);
        TextView tvDescription = findViewById(R.id.tv_description);
        if (tvCapacity != null) {
            String cap = machine.getMinCapacity() + "-" + machine.getMaxCapacity() + " " + machine.getUnit();
            tvCapacity.setText(cap);
        }
        if (tvDescription != null) {
            String desc = machine.getDescription();
            if (desc == null || desc.trim().isEmpty()) {
                tvDescription.setText("No description available");
            } else {
                tvDescription.setText(desc);
            }
        }

        // Load Image
        String imagePath = machine.getImage();
        if (imagePath != null && !imagePath.trim().isEmpty()) {
            String cleanPath = imagePath.replace("../", "").trim().replaceAll("^/+", "");
            String fullUrl = (cleanPath.startsWith("http://") || cleanPath.startsWith("https://"))
                    ? cleanPath
                    : ApiClient.BASE_URL + cleanPath;
            Glide.with(this)
                    .load(fullUrl)
                    .placeholder(R.drawable.ic_speed)
                    .error(R.drawable.ic_speed)
                    .into(ivMachineImage);
        } else {
            ivMachineImage.setImageResource(R.drawable.ic_speed);
        }

        // RecyclerView
        recyclerView = findViewById(R.id.recycler_view_products);
        recyclerView.setLayoutManager(new LinearLayoutManager(this));

        // Swipe Refresh
        swipeRefreshLayout = findViewById(R.id.swipe_refresh);
        if (swipeRefreshLayout != null) {
            swipeRefreshLayout.setOnRefreshListener(this::refreshData);
        }

        // Give Machine Feedback button
        com.google.android.material.button.MaterialButton btnGiveFeedback = findViewById(R.id.btn_give_feedback);
        if (btnGiveFeedback != null) {
            btnGiveFeedback.setOnClickListener(v -> {
                Intent intent = new Intent(MachineDetailsActivity.this, SendFeedbackActivity.class);
                intent.putExtra("feedback_type", "machine");
                intent.putExtra("machine_id", machine.getId());
                intent.putExtra("machine_name", machine.getMachineName());
                startActivity(intent);
            });
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        refreshData();
    }

    private void refreshData() {
        if (swipeRefreshLayout != null) {
            swipeRefreshLayout.setRefreshing(true);
        }
        fetchMachineStatus();
        fetchProducts();
    }

    private void fetchMachineStatus() {
        ApiService apiService = ApiClient.getClient().create(ApiService.class);
        apiService.getUserMachines().enqueue(new Callback<List<Machine>>() {
            @Override
            public void onResponse(Call<List<Machine>> call, Response<List<Machine>> response) {
                if (response.isSuccessful() && response.body() != null) {
                    for (Machine m : response.body()) {
                        if (m.getId() == machine.getId()) {
                            machine = m;
                            updateMachineUI();
                            break;
                        }
                    }
                }
            }

            @Override
            public void onFailure(Call<List<Machine>> call, Throwable t) {
                // Fail silently or log
            }
        });
    }

    private void updateMachineUI() {
        TextView tvMachineName = findViewById(R.id.tv_machine_name);
        TextView tvStatusBadge = findViewById(R.id.tv_status_badge);
        TextView tvStatusMain = findViewById(R.id.tv_status_main);
        ImageView ivMachineImage = findViewById(R.id.iv_machine_image);

        if (tvMachineName != null) tvMachineName.setText(machine.getMachineName());

        String status = machine.getMachineStatus();
        if ("Running".equalsIgnoreCase(status) || "active".equalsIgnoreCase(status) || "Available".equalsIgnoreCase(status)) {
            if (tvStatusBadge != null) tvStatusBadge.setText("Available");
            if (tvStatusMain != null) {
                tvStatusMain.setText("Active");
                tvStatusMain.setTextColor(getResources().getColor(R.color.status_available));
            }
        } else {
            if (tvStatusBadge != null) tvStatusBadge.setText("Not Available");
            if (tvStatusMain != null) {
                tvStatusMain.setText("Inactive");
                tvStatusMain.setTextColor(getResources().getColor(R.color.status_repair));
            }
        }

        TextView tvCapacity = findViewById(R.id.tv_capacity);
        TextView tvDescription = findViewById(R.id.tv_description);
        TextView tvUptime = findViewById(R.id.tv_uptime);

        if (tvUptime != null) {
            int uptimeHours = (machine.getId() * 19) % 240 + 15;
            int uptimeMins = (machine.getId() * 7) % 60;
            tvUptime.setText("Uptime: " + uptimeHours + "h " + uptimeMins + "m");
        }

        if (tvCapacity != null) {
            String cap = machine.getMinCapacity() + "-" + machine.getMaxCapacity() + " " + machine.getUnit();
            tvCapacity.setText(cap);
        }
        if (tvDescription != null) {
            String desc = machine.getDescription();
            if (desc == null || desc.trim().isEmpty()) {
                tvDescription.setText("No description available");
            } else {
                tvDescription.setText(desc);
            }
        }

        // Load Image
        String imagePath = machine.getImage();
        if (imagePath != null && !imagePath.isEmpty() && ivMachineImage != null) {
            String cleanPath = imagePath.replace("../", "");
            String fullUrl = ApiClient.BASE_URL + cleanPath;
            Glide.with(this)
                    .load(fullUrl)
                    .placeholder(R.drawable.ic_speed)
                    .into(ivMachineImage);
        }
    }

    private void fetchProducts() {
        ApiService apiService = ApiClient.getClient().create(ApiService.class);
        Call<List<Product>> call = apiService.getMachinePrices(machine.getId());

        call.enqueue(new Callback<List<Product>>() {
            @Override
            public void onResponse(Call<List<Product>> call, Response<List<Product>> response) {
                if (swipeRefreshLayout != null) {
                    swipeRefreshLayout.setRefreshing(false);
                }
                if (response.isSuccessful() && response.body() != null) {
                    List<Product> products = response.body();
                    adapter = new MachineProductAdapter(MachineDetailsActivity.this, products);
                    recyclerView.setAdapter(adapter);
                } else {
                    Toast.makeText(MachineDetailsActivity.this, "Server Error: " + response.code(), Toast.LENGTH_SHORT).show();
                }
            }

            @Override
            public void onFailure(Call<List<Product>> call, Throwable t) {
                if (swipeRefreshLayout != null) {
                    swipeRefreshLayout.setRefreshing(false);
                }
                android.util.Log.e("MachineDetails", "Load failed: " + t.getMessage());
                Toast.makeText(MachineDetailsActivity.this, "Load failed: " + t.getMessage(), Toast.LENGTH_LONG).show();
            }
        });
    }
}
