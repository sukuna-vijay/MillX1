package com.example.millx;

import android.Manifest;
import android.app.Dialog;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.graphics.Bitmap;
import android.graphics.Color;
import android.graphics.drawable.ColorDrawable;
import android.net.Uri;
import android.os.Bundle;
import android.provider.MediaStore;
import android.view.Window;
import android.widget.ImageView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import retrofit2.Response;
import com.example.millx.ApiClient;

import com.google.android.material.button.MaterialButton;
import com.google.android.material.card.MaterialCardView;
import com.google.android.material.imageview.ShapeableImageView;

import java.io.IOException;

public class MenuActivity extends AppCompatActivity {

    private ShapeableImageView profileImg;
    private ActivityResultLauncher<Intent> cameraLauncher;
    private ActivityResultLauncher<Intent> galleryLauncher;
    private ActivityResultLauncher<String[]> permissionLauncher;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_menu);
        setupLaunchers();
        updateUI();
    }

    @Override
    protected void onResume() {
        super.onResume();
        updateUI();
    }

    private void updateUI() {
        profileImg = findViewById(R.id.img_profile);
        android.widget.TextView tvName = findViewById(R.id.tv_menu_name);
        android.widget.TextView tvPhone = findViewById(R.id.tv_menu_phone);

        SessionManager sessionManager = new SessionManager(this);
        String name = sessionManager.getUserName();
        String phone = sessionManager.getUserPhone();
        String image = sessionManager.getUserImage();

        if (tvName != null)
            tvName.setText(name);
        if (tvPhone != null)
            tvPhone.setText(phone.isEmpty() ? "No Number" : phone);

        if (profileImg != null) {
            if (!image.isEmpty()) {
                String imageUrl = ApiClient.BASE_URL + image;
                com.bumptech.glide.Glide.with(this)
                        .load(imageUrl)
                        .placeholder(R.drawable.ic_user_profile)
                        .error(R.drawable.ic_user_profile)
                        .into(profileImg);
            } else {
                profileImg.setImageResource(R.drawable.ic_user_profile);
            }
        }

        MaterialCardView btnChangePic = findViewById(R.id.btn_change_profile_pic);
        MaterialCardView menuHome = findViewById(R.id.menu_home);
        MaterialCardView menuProfile = findViewById(R.id.menu_profile);
        MaterialCardView menuFeedback = findViewById(R.id.menu_feedback);
        MaterialCardView menuLogout = findViewById(R.id.btn_logout);

        // setupLaunchers(); // REMOVED from here

        if (btnChangePic != null) {
            btnChangePic.setOnClickListener(v -> showImageSourceDialog());
        }

        if (menuHome != null) {
            menuHome.setOnClickListener(v -> finish());
        }

        if (menuProfile != null) {
            menuProfile.setOnClickListener(v -> {
                Intent intent = new Intent(MenuActivity.this, ProfileActivity.class);
                startActivity(intent);
            });
        }

        if (menuFeedback != null) {
            menuFeedback.setOnClickListener(v -> showFeedbackDialog());
        }

        if (menuLogout != null) {
            menuLogout.setOnClickListener(v -> LogoutConfirmDialog.show(MenuActivity.this, () -> {
                new SessionManager(MenuActivity.this).logoutUser();
                Intent intent = new Intent(MenuActivity.this, RoleSelectionActivity.class);
                intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
                startActivity(intent);
                finish();
            }));
        }
    }

    private void setupLaunchers() {
        cameraLauncher = registerForActivityResult(
                new ActivityResultContracts.StartActivityForResult(),
                result -> {
                    if (result.getResultCode() == RESULT_OK && result.getData() != null) {
                        Bundle extras = result.getData().getExtras();
                        Bitmap imageBitmap = (Bitmap) extras.get("data");
                        profileImg.setImageBitmap(imageBitmap);
                    }
                });

        galleryLauncher = registerForActivityResult(
                new ActivityResultContracts.StartActivityForResult(),
                result -> {
                    if (result.getResultCode() == RESULT_OK && result.getData() != null) {
                        Uri selectedImageUri = result.getData().getData();
                        try {
                            Bitmap bitmap = MediaStore.Images.Media.getBitmap(this.getContentResolver(),
                                    selectedImageUri);
                            profileImg.setImageBitmap(bitmap);
                        } catch (IOException e) {
                            e.printStackTrace();
                        }
                    }
                });

        permissionLauncher = registerForActivityResult(
                new ActivityResultContracts.RequestMultiplePermissions(),
                result -> {
                    boolean allGranted = true;
                    for (Boolean granted : result.values()) {
                        if (!granted) {
                            allGranted = false;
                            break;
                        }
                    }
                    if (allGranted) {
                        showImageSourceDialog();
                    } else {
                        Toast.makeText(this, "Permissions required to change profile picture", Toast.LENGTH_SHORT)
                                .show();
                    }
                });
    }

    private void showImageSourceDialog() {
        String[] options = { "Camera", "Gallery" };
        AlertDialog.Builder builder = new AlertDialog.Builder(this);
        builder.setTitle("Select Image Source");
        builder.setItems(options, (dialog, which) -> {
            if (which == 0) {
                checkCameraPermissionAndOpen();
            } else {
                openGallery();
            }
        });
        builder.show();
    }

    private void checkCameraPermissionAndOpen() {
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.CAMERA) != PackageManager.PERMISSION_GRANTED) {
            permissionLauncher.launch(new String[] { Manifest.permission.CAMERA });
        } else {
            openCamera();
        }
    }

    private void openCamera() {
        Intent takePictureIntent = new Intent(MediaStore.ACTION_IMAGE_CAPTURE);
        if (takePictureIntent.resolveActivity(getPackageManager()) != null) {
            cameraLauncher.launch(takePictureIntent);
        }
    }

    private void openGallery() {
        Intent intent = new Intent(Intent.ACTION_PICK, MediaStore.Images.Media.EXTERNAL_CONTENT_URI);
        galleryLauncher.launch(intent);
    }

    private void showFeedbackDialog() {
        final Dialog dialog = new Dialog(this, android.R.style.Theme_Black_NoTitleBar_Fullscreen);
        dialog.requestWindowFeature(Window.FEATURE_NO_TITLE);
        dialog.setContentView(R.layout.dialog_feedback);
        dialog.getWindow().setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
        dialog.setCancelable(true);

        ImageView btnClose = dialog.findViewById(R.id.btn_close);
        MaterialButton btnLater = dialog.findViewById(R.id.btn_later);
        MaterialButton btnSubmit = dialog.findViewById(R.id.btn_submit);
        android.widget.EditText etFeedback = dialog.findViewById(R.id.et_feedback);

        if (btnClose != null)
            btnClose.setOnClickListener(v -> dialog.dismiss());
        if (btnLater != null)
            btnLater.setOnClickListener(v -> dialog.dismiss());
        if (btnSubmit != null) {
            btnSubmit.setOnClickListener(v -> {
                String msg = etFeedback != null ? etFeedback.getText().toString().trim() : "";
                if (msg.isEmpty()) {
                    Toast.makeText(this, "Please enter your feedback", Toast.LENGTH_SHORT).show();
                    return;
                }
                int uid = new SessionManager(this).getUserId();
                ApiService apiService = ApiClient.getClient().create(ApiService.class);
                apiService.submitFeedback(uid, msg).enqueue(new retrofit2.Callback<okhttp3.ResponseBody>() {
                    @Override
                    public void onResponse(retrofit2.Call<okhttp3.ResponseBody> call, Response<okhttp3.ResponseBody> response) {
                        if (response.isSuccessful()) {
                            Toast.makeText(MenuActivity.this, "Feedback submitted. Thank you!", Toast.LENGTH_SHORT).show();
                            dialog.dismiss();
                        } else {
                            Toast.makeText(MenuActivity.this, "Failed to submit feedback", Toast.LENGTH_SHORT).show();
                        }
                    }

                    @Override
                    public void onFailure(retrofit2.Call<okhttp3.ResponseBody> call, Throwable t) {
                        Toast.makeText(MenuActivity.this, "Error: " + t.getMessage(), Toast.LENGTH_SHORT).show();
                    }
                });
            });
        }
        dialog.show();
    }
}
