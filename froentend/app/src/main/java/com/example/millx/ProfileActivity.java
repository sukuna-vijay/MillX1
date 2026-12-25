package com.example.millx;

import android.content.Intent;
import android.graphics.Color;
import android.os.Bundle;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AppCompatActivity;
import androidx.swiperefreshlayout.widget.SwipeRefreshLayout;

import com.bumptech.glide.Glide;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.card.MaterialCardView;
import com.google.android.material.imageview.ShapeableImageView;

import retrofit2.Call;
import retrofit2.Response;
import retrofit2.Callback;
import com.example.millx.ApiClient;

public class ProfileActivity extends AppCompatActivity {

    private ShapeableImageView profileImg;
    private SwipeRefreshLayout swipeRefresh;
    private EditText etNamePlain, etEmailPlain, etPhonePlain, etAddressPlain;
    private TextView tvHeaderName, tvHeaderPhone;
    private Integer userId;

    private final ActivityResultLauncher<Intent> editProfileLauncher = registerForActivityResult(
            new ActivityResultContracts.StartActivityForResult(),
            result -> {
                if (result.getResultCode() == RESULT_OK) {
                    fetchProfileData();
                }
            });

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_profile);

        userId = new SessionManager(this).getUserId();
        if (userId == -1) {
            Toast.makeText(this, "User not logged in!", Toast.LENGTH_SHORT).show();
            finish();
            return;
        }

        initViews();
        fetchProfileData();
        setupListeners();
    }

    private void initViews() {
        profileImg = findViewById(R.id.profile_img);
        tvHeaderName = findViewById(R.id.tv_header_name);
        tvHeaderPhone = findViewById(R.id.tv_header_phone);

        etNamePlain = findViewById(R.id.et_name);
        etEmailPlain = findViewById(R.id.et_email);
        etPhonePlain = findViewById(R.id.et_phone);
        etAddressPlain = findViewById(R.id.et_address);

        swipeRefresh = findViewById(R.id.swipe_refresh);
        if (swipeRefresh != null) {
            swipeRefresh.setColorSchemeColors(Color.parseColor("#205B36"));
        }
    }

    private void setupListeners() {
        android.view.View btnBack = findViewById(R.id.btn_back);
        android.view.View btnEdit = findViewById(R.id.btn_change_profile_pic);
        android.view.View btnEditHeader = findViewById(R.id.btn_edit_profile_header);
        android.view.View btnHistory = findViewById(R.id.btn_history);
        android.view.View btnFeedback = findViewById(R.id.btn_feedback);
        MaterialButton btnLogout = findViewById(R.id.btn_logout);

        if (btnBack != null) {
            btnBack.setOnClickListener(v -> finish());
        }

        if (swipeRefresh != null) {
            swipeRefresh.setOnRefreshListener(this::fetchProfileData);
        }

        android.view.View.OnClickListener openEditListener = v -> {
            Intent intent = new Intent(ProfileActivity.this, EditProfileActivity.class);
            editProfileLauncher.launch(intent);
        };

        if (btnEdit != null) {
            btnEdit.setOnClickListener(openEditListener);
        }
        if (btnEditHeader != null) {
            btnEditHeader.setOnClickListener(openEditListener);
        }

        if (btnHistory != null) {
            btnHistory.setOnClickListener(v -> {
                Intent intent = new Intent(ProfileActivity.this, MyOrdersActivity.class);
                startActivity(intent);
            });
        }

        if (btnFeedback != null) {
            btnFeedback.setOnClickListener(v -> {
                Intent intent = new Intent(ProfileActivity.this, SendFeedbackActivity.class);
                intent.putExtra("feedback_type", "app");
                startActivity(intent);
            });
        }

        if (btnLogout != null) {
            btnLogout.setOnClickListener(v -> LogoutConfirmDialog.show(ProfileActivity.this, this::logout));
        }
    }

    private void showFeedbackTypeChooser() {
        String[] types = {"Machine Feedback", "Product Feedback", "App Feedback"};
        String[] typeKeys = {"machine", "product", "app"};
        new androidx.appcompat.app.AlertDialog.Builder(this)
                .setTitle("Select Feedback Type")
                .setItems(types, (dialog, which) -> {
                    Intent intent = new Intent(ProfileActivity.this, SendFeedbackActivity.class);
                    intent.putExtra("feedback_type", typeKeys[which]);
                    startActivity(intent);
                })
                .setNegativeButton("Cancel", null)
                .show();
    }

    private void logout() {
        new SessionManager(this).logoutUser();
        Intent intent = new Intent(ProfileActivity.this, RoleSelectionActivity.class);
        intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        startActivity(intent);
        finish();
    }

    private void fetchProfileData() {
        if (swipeRefresh != null) swipeRefresh.setRefreshing(true);
        
        ApiService apiService = ApiClient.getClient().create(ApiService.class);
        apiService.getUserProfile(userId).enqueue(new Callback<ProfileResponse>() {
            @Override
            public void onResponse(Call<ProfileResponse> call, Response<ProfileResponse> response) {
                if (swipeRefresh != null) swipeRefresh.setRefreshing(false);
                if (response.isSuccessful() && response.body() != null && "success".equals(response.body().status)) {
                    ProfileResponse.UserData data = response.body().data;

                    tvHeaderName.setText(data.name);
                    tvHeaderPhone.setText(data.phone);

                    etNamePlain.setText(data.name);
                    etEmailPlain.setText(data.email);
                    etPhonePlain.setText(data.phone);
                    etAddressPlain.setText(data.address);

                        if (data.profileImage != null && !data.profileImage.isEmpty()) {
                            String imageUrl = data.profileImage.startsWith("http")
                                    ? data.profileImage
                                    : ApiClient.BASE_URL + data.profileImage.replace("../", "");
                            new SessionManager(ProfileActivity.this).updateSession(data.name, data.phone, data.profileImage);
                            if (!isFinishing() && !isDestroyed() && profileImg != null) {
                                Glide.with(ProfileActivity.this)
                                    .load(imageUrl)
                                    .circleCrop()
                                    .placeholder(R.drawable.ic_user_profile)
                                    .error(R.drawable.ic_user_profile)
                                    .into(profileImg);
                            } else {
                                // Skip loading image if activity is not in a valid state
                                profileImg.setImageResource(R.drawable.ic_user_profile);
                            }
                        } else {
                            profileImg.setImageResource(R.drawable.ic_user_profile);
                        }
                } else {
                    Toast.makeText(ProfileActivity.this, "Failed to load profile", Toast.LENGTH_SHORT).show();
                }
            }

            @Override
            public void onFailure(Call<ProfileResponse> call, Throwable t) {
                if (swipeRefresh != null) swipeRefresh.setRefreshing(false);
                Toast.makeText(ProfileActivity.this, "Error: " + t.getMessage(), Toast.LENGTH_SHORT).show();
            }
        });
}
}
