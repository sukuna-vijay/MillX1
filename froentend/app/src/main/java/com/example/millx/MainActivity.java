package com.example.millx;

import android.content.Intent;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.View;
import android.widget.ImageView;
import android.widget.Toast;
import androidx.activity.OnBackPressedCallback;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.RecyclerView;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.card.MaterialCardView;
import com.bumptech.glide.Glide;
import java.util.ArrayList;
import java.util.List;
import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class MainActivity extends AppCompatActivity {

    private boolean doubleBackToExitPressedOnce = false;
    private RecyclerView recyclerView;
    private MachineAdapter adapter;
    private List<Machine> machineList = new ArrayList<>();
    private androidx.swiperefreshlayout.widget.SwipeRefreshLayout swipeRefreshLayout;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        SessionManager sessionManager = new SessionManager(this);

        // Header Avatar
        ImageView ivAvatar = findViewById(R.id.iv_user_avatar);
        if (ivAvatar != null) {
            String userImage = sessionManager.getUserImage();
            if (userImage != null && !userImage.isEmpty()) {
                String fullUrl = ApiClient.BASE_URL + userImage.replace("../", "");
                Glide.with(this)
                        .load(fullUrl)
                        .placeholder(R.drawable.ic_user_profile)
                        .error(R.drawable.ic_user_profile)
                        .into(ivAvatar);
            }
            ivAvatar.setOnClickListener(v -> startActivity(new Intent(MainActivity.this, ProfileActivity.class)));
        }

        // Notification Button
        ImageView btnNotification = findViewById(R.id.btn_notification);
        if (btnNotification != null) {
            btnNotification.setOnClickListener(v -> startActivity(new Intent(MainActivity.this, NotificationActivity.class)));
        }

        // RecyclerView Setup
        recyclerView = findViewById(R.id.recycler_view_machines);
        if (recyclerView != null) {
            recyclerView.setLayoutManager(new androidx.recyclerview.widget.GridLayoutManager(this, 2));
            adapter = new MachineAdapter(this, machineList, machine -> {
                Intent intent = new Intent(MainActivity.this, MachineDetailsActivity.class);
                intent.putExtra("machine_data", machine);
                startActivity(intent);
            }, false);
            recyclerView.setAdapter(adapter);
            fetchMachines();

            // Swipe Refresh
            swipeRefreshLayout = findViewById(R.id.swipe_refresh);
            if (swipeRefreshLayout != null) {
                swipeRefreshLayout.setOnRefreshListener(this::fetchMachines);
            }
        }

        // Bottom Navigation
        findViewById(R.id.nav_home).setOnClickListener(v -> {
            fetchMachines();
        });

        View btnProducts = findViewById(R.id.nav_products);
        if (btnProducts != null) {
            btnProducts.setOnClickListener(v -> startActivity(new Intent(MainActivity.this, ProductsActivity.class)));
        }

        findViewById(R.id.nav_orders).setOnClickListener(v -> startActivity(new Intent(MainActivity.this, MyOrdersActivity.class)));

        findViewById(R.id.nav_profile).setOnClickListener(v -> startActivity(new Intent(MainActivity.this, ProfileActivity.class)));

        // Handle back press
        getOnBackPressedDispatcher().addCallback(this, new OnBackPressedCallback(true) {
            @Override
            public void handleOnBackPressed() {
                if (doubleBackToExitPressedOnce) {
                    finishAffinity();
                    return;
                }

                doubleBackToExitPressedOnce = true;
                Toast.makeText(MainActivity.this, "Please click BACK again to exit", Toast.LENGTH_SHORT).show();

                new Handler(Looper.getMainLooper()).postDelayed(() -> {
                    doubleBackToExitPressedOnce = false;
                }, 2000);
            }
        });
    }

    @Override
    protected void onResume() {
        super.onResume();
        fetchMachines();
    }

    private void fetchMachines() {
        ApiService apiService = ApiClient.getClient().create(ApiService.class);
        Call<List<Machine>> call = apiService.getUserMachines();

        call.enqueue(new Callback<List<Machine>>() {
            @Override
            public void onResponse(Call<List<Machine>> call, Response<List<Machine>> response) {
                if (swipeRefreshLayout != null) {
                    swipeRefreshLayout.setRefreshing(false);
                }
                if (response.isSuccessful() && response.body() != null) {
                    machineList = response.body();
                    adapter.updateList(machineList);
                } else {
                    Toast.makeText(MainActivity.this, "Failed to load machines", Toast.LENGTH_SHORT).show();
                }
            }

            @Override
            public void onFailure(Call<List<Machine>> call, Throwable t) {
                if (swipeRefreshLayout != null) {
                    swipeRefreshLayout.setRefreshing(false);
                }
                Toast.makeText(MainActivity.this, "Error: " + t.getMessage(), Toast.LENGTH_SHORT).show();
            }
        });
    }
}
