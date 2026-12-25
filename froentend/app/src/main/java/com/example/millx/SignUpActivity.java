package com.example.millx;

import android.content.Intent;
import android.os.Bundle;
import android.util.Patterns;
import android.view.View;
import android.widget.ProgressBar;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.google.android.material.button.MaterialButton;
import com.google.android.material.textfield.TextInputEditText;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class SignUpActivity extends AppCompatActivity {

    private TextInputEditText etName, etEmail, etPhone, etPassword, etConfirmPassword;
    private MaterialButton btnSignUp;
    private ProgressBar progressSignup;
    private boolean isSubmitting = false;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_sign_up);

        etName = findViewById(R.id.edit_name);
        etEmail = findViewById(R.id.edit_email);
        etPhone = findViewById(R.id.edit_phone);
        etPassword = findViewById(R.id.edit_password);
        etConfirmPassword = findViewById(R.id.edit_confirm_password);
        btnSignUp = findViewById(R.id.btn_sign_up);
        progressSignup = findViewById(R.id.progress_signup);

        btnSignUp.setOnClickListener(v -> registerUser());
    }

    private void setLoading(boolean loading) {
        isSubmitting = loading;
        btnSignUp.setEnabled(!loading);
        btnSignUp.setText(loading ? "Sending OTP..." : "Sign Up");
        if (progressSignup != null) {
            progressSignup.setVisibility(loading ? View.VISIBLE : View.GONE);
        }
    }

    private void registerUser() {
        if (isSubmitting) return;

        String name = etName.getText() != null ? etName.getText().toString().trim() : "";
        String email = etEmail.getText() != null ? etEmail.getText().toString().trim() : "";
        String phone = etPhone.getText() != null ? etPhone.getText().toString().trim() : "";
        String password = etPassword.getText() != null ? etPassword.getText().toString().trim() : "";
        String confirm = etConfirmPassword.getText() != null ? etConfirmPassword.getText().toString().trim() : "";

        if (name.isEmpty() || email.isEmpty() || phone.isEmpty() || password.isEmpty() || confirm.isEmpty()) {
            Toast.makeText(this, "All fields required", Toast.LENGTH_SHORT).show();
            return;
        }

        if (!Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
            etEmail.setError("Enter a valid email address");
            etEmail.requestFocus();
            return;
        }

        String cleanPhone = phone.replaceAll("\\s+", "");
        if (!cleanPhone.matches("^[0-9+\\-]{8,15}$")) {
            etPhone.setError("Enter a valid phone number");
            etPhone.requestFocus();
            return;
        }

        if (password.length() < 6) {
            etPassword.setError("Password must be at least 6 characters");
            etPassword.requestFocus();
            return;
        }

        if (!password.equals(confirm)) {
            etConfirmPassword.setError("Passwords do not match");
            etConfirmPassword.requestFocus();
            return;
        }

        setLoading(true);
        ApiService apiService = ApiClient.getClient().create(ApiService.class);
        SignupRequest request = new SignupRequest(name, email, cleanPhone, password);

        apiService.signup(request).enqueue(new Callback<ApiResponse>() {
            @Override
            public void onResponse(Call<ApiResponse> call, Response<ApiResponse> response) {
                setLoading(false);
                if (response.isSuccessful()
                        && response.body() != null
                        && "success".equalsIgnoreCase(response.body().status)) {

                    Toast.makeText(SignUpActivity.this,
                            response.body().message,
                            Toast.LENGTH_SHORT).show();

                    Intent intent = new Intent(SignUpActivity.this, VerifyCodeActivity.class);
                    intent.putExtra("role", "user");
                    intent.putExtra("email", email);
                    intent.putExtra("type", "signup");
                    startActivity(intent);
                    finish();
                } else {
                    String err = (response.body() != null && response.body().message != null)
                            ? response.body().message
                            : "Signup failed";
                    Toast.makeText(SignUpActivity.this, err, Toast.LENGTH_LONG).show();
                }
            }

            @Override
            public void onFailure(Call<ApiResponse> call, Throwable t) {
                setLoading(false);
                Toast.makeText(SignUpActivity.this,
                        "Network error: " + t.getMessage(),
                        Toast.LENGTH_LONG).show();
            }
        });
    }
}
