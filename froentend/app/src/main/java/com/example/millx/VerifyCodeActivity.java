package com.example.millx;

import android.content.Intent;
import android.os.Bundle;
import android.os.CountDownTimer;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.KeyEvent;
import android.view.View;
import android.widget.EditText;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.google.android.material.button.MaterialButton;

import org.json.JSONObject;

import java.util.HashMap;
import java.util.Locale;

import okhttp3.ResponseBody;
import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class VerifyCodeActivity extends AppCompatActivity {

    private TextView textResend;
    private MaterialButton btnVerify;
    private ProgressBar progressVerify;
    private CountDownTimer countDownTimer;
    private String role;
    private String email;
    private String type;
    private boolean isVerifying = false;
    private boolean isResending = false;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_verify_code);

        role = getIntent().getStringExtra("role");
        email = getIntent().getStringExtra("email");
        type = getIntent().getStringExtra("type");

        if (type == null) {
            type = "forgot_password";
        }

        btnVerify = findViewById(R.id.btn_verify);
        textResend = findViewById(R.id.text_resend);
        progressVerify = findViewById(R.id.progress_verify);

        EditText code1 = findViewById(R.id.code1);
        EditText code2 = findViewById(R.id.code2);
        EditText code3 = findViewById(R.id.code3);
        EditText code4 = findViewById(R.id.code4);
        EditText code5 = findViewById(R.id.code5);
        EditText code6 = findViewById(R.id.code6);

        setupOtpAutoMove(code1, code2);
        setupOtpAutoMove(code2, code3);
        setupOtpAutoMove(code3, code4);
        setupOtpAutoMove(code4, code5);
        setupOtpAutoMove(code5, code6);
        setupOtpAutoMove(code6, null);

        btnVerify.setOnClickListener(v -> {
            if (isVerifying) return;

            String otp = code1.getText().toString().trim()
                    + code2.getText().toString().trim()
                    + code3.getText().toString().trim()
                    + code4.getText().toString().trim()
                    + code5.getText().toString().trim()
                    + code6.getText().toString().trim();

            if (!otp.matches("^\\d{6}$")) {
                Toast.makeText(VerifyCodeActivity.this, "Please enter 6-digit OTP", Toast.LENGTH_SHORT).show();
                return;
            }

            setVerifyLoading(true);
            ApiService apiService = ApiClient.getClient().create(ApiService.class);
            HashMap<String, String> body = new HashMap<>();
            body.put("email", email != null ? email : "");
            body.put("otp", otp);

            Callback<ResponseBody> callback = new Callback<ResponseBody>() {
                @Override
                public void onResponse(Call<ResponseBody> call, Response<ResponseBody> response) {
                    setVerifyLoading(false);
                    if (response.isSuccessful()) {
                        Toast.makeText(VerifyCodeActivity.this, "OTP Verified Successfully.", Toast.LENGTH_SHORT).show();

                        if ("signup".equals(type)) {
                            Toast.makeText(VerifyCodeActivity.this, "Signup Successful! Please login.", Toast.LENGTH_SHORT).show();
                            Intent intent = new Intent(VerifyCodeActivity.this, UserLoginActivity.class);
                            intent.putExtra("role", role);
                            startActivity(intent);
                            finishAffinity();
                        } else {
                            Intent intent = new Intent(VerifyCodeActivity.this, ResetPasswordActivity.class);
                            intent.putExtra("role", role);
                            intent.putExtra("email", email);
                            intent.putExtra("otp", otp);
                            startActivity(intent);
                        }
                    } else {
                        String msg = extractErrorMessage(response, "Invalid or expired OTP");
                        Toast.makeText(VerifyCodeActivity.this, msg, Toast.LENGTH_LONG).show();
                    }
                }

                @Override
                public void onFailure(Call<ResponseBody> call, Throwable t) {
                    setVerifyLoading(false);
                    Toast.makeText(VerifyCodeActivity.this, "Network error: " + t.getMessage(), Toast.LENGTH_SHORT).show();
                }
            };

            if ("signup".equals(type)) {
                apiService.verifySignupOtp(body).enqueue(callback);
            } else {
                apiService.verifyOtp(body).enqueue(callback);
            }
        });

        startTimer();
    }

    private void setVerifyLoading(boolean loading) {
        isVerifying = loading;
        btnVerify.setEnabled(!loading);
        btnVerify.setText(loading ? "Verifying..." : "Verify");
        if (progressVerify != null) {
            progressVerify.setVisibility(loading ? View.VISIBLE : View.GONE);
        }
    }

    private String extractErrorMessage(Response<ResponseBody> response, String fallback) {
        try {
            if (response.errorBody() != null) {
                String raw = response.errorBody().string();
                JSONObject json = new JSONObject(raw);
                String msg = json.optString("message");
                if (!msg.isEmpty()) return msg;
            }
        } catch (Exception ignored) {}
        return fallback;
    }

    private void startTimer() {
        if (countDownTimer != null) {
            countDownTimer.cancel();
        }
        textResend.setEnabled(false);
        textResend.setOnClickListener(null);
        countDownTimer = new CountDownTimer(30000, 1000) {
            @Override
            public void onTick(long millisUntilFinished) {
                int seconds = (int) (millisUntilFinished / 1000);
                textResend.setText(String.format(Locale.getDefault(), "Resend OTP in %ds", seconds));
            }

            @Override
            public void onFinish() {
                textResend.setText("Resend OTP");
                textResend.setEnabled(true);
                textResend.setOnClickListener(v -> resendOtp());
            }
        }.start();
    }

    private void resendOtp() {
        if (isResending || email == null || email.trim().isEmpty()) return;

        isResending = true;
        textResend.setEnabled(false);
        textResend.setText("Sending...");

        ApiService apiService = ApiClient.getClient().create(ApiService.class);
        HashMap<String, String> body = new HashMap<>();
        body.put("email", email);
        body.put("type", type);

        apiService.resendOtp(body).enqueue(new Callback<ResponseBody>() {
            @Override
            public void onResponse(Call<ResponseBody> call, Response<ResponseBody> response) {
                isResending = false;
                if (response.isSuccessful()) {
                    Toast.makeText(VerifyCodeActivity.this, "New OTP sent to your email.", Toast.LENGTH_SHORT).show();
                    startTimer();
                } else {
                    String msg = extractErrorMessage(response, "Failed to resend OTP");
                    Toast.makeText(VerifyCodeActivity.this, msg, Toast.LENGTH_LONG).show();
                    textResend.setText("Resend OTP");
                    textResend.setEnabled(true);
                }
            }

            @Override
            public void onFailure(Call<ResponseBody> call, Throwable t) {
                isResending = false;
                Toast.makeText(VerifyCodeActivity.this, "Network error: " + t.getMessage(), Toast.LENGTH_SHORT).show();
                textResend.setText("Resend OTP");
                textResend.setEnabled(true);
            }
        });
    }

    private void setupOtpAutoMove(EditText current, EditText next) {
        current.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {}

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                if (s.length() == 1 && next != null) {
                    next.requestFocus();
                }
            }

            @Override
            public void afterTextChanged(Editable s) {}
        });

        current.setOnKeyListener((v, keyCode, event) -> {
            if (keyCode == KeyEvent.KEYCODE_DEL
                    && event.getAction() == KeyEvent.ACTION_DOWN
                    && current.getText().length() == 0) {
                View prev = v.focusSearch(View.FOCUS_LEFT);
                if (prev instanceof EditText) {
                    prev.requestFocus();
                    return true;
                }
            }
            return false;
        });
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (countDownTimer != null) {
            countDownTimer.cancel();
        }
    }
}
