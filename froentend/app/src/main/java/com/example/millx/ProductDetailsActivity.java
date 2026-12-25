package com.example.millx;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;
import androidx.appcompat.app.AppCompatActivity;
import com.bumptech.glide.Glide;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.card.MaterialCardView;
import com.google.android.material.textfield.TextInputLayout;
import android.widget.EditText;
import okhttp3.ResponseBody;
import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class ProductDetailsActivity extends AppCompatActivity {

    private Product product;
    private int quantity = 1;
    private boolean isHomeDelivery = false;
    
    private TextView tvQuantity, tvTotalValue;
    private MaterialCardView cardSelfPickup, cardHomeDelivery;
    private MaterialButton btnConfirm;
private TextInputLayout tilAddress;
private EditText etAddress;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_product_details);

        product = (Product) getIntent().getSerializableExtra("product_data");
        if (product == null) {
            Toast.makeText(this, "Product data not found", Toast.LENGTH_SHORT).show();
            finish();
            return;
        }

        setupViews();
        updateTotal();
    }

    private void setupViews() {
        ImageView ivProductImage = findViewById(R.id.iv_product_image);
        TextView tvName = findViewById(R.id.tv_product_name);
        TextView tvPrice = findViewById(R.id.tv_product_price);
        TextView tvUnit = findViewById(R.id.tv_product_unit);
        tvQuantity = findViewById(R.id.tv_quantity);
        tvTotalValue = findViewById(R.id.tv_total_value);
        
        cardSelfPickup = findViewById(R.id.card_self_pickup);
        cardHomeDelivery = findViewById(R.id.card_home_delivery);
        btnConfirm = findViewById(R.id.btn_confirm);
tilAddress = findViewById(R.id.til_address);
etAddress = findViewById(R.id.et_address);

        findViewById(R.id.btn_back).setOnClickListener(v -> finish());

        // Set Basic Data
        tvName.setText(product.getName());
        tvPrice.setText("₹ " + product.getPrice());
        tvUnit.setText("/ " + product.getUnit());

        // Load Image
        String imagePath = product.getImage();
        if (imagePath != null && !imagePath.isEmpty()) {
            String cleanPath = imagePath.replace("../", "");
            String fullUrl = ApiClient.BASE_URL + cleanPath;
            Glide.with(this)
                    .load(fullUrl)
                    .placeholder(android.R.drawable.ic_menu_gallery)
                    .into(ivProductImage);
        }

        // Quantity Listeners
        findViewById(R.id.btn_plus).setOnClickListener(v -> {
            quantity++;
            tvQuantity.setText(String.valueOf(quantity));
            updateTotal();
        });

        findViewById(R.id.btn_minus).setOnClickListener(v -> {
            if (quantity > 1) {
                quantity--;
                tvQuantity.setText(String.valueOf(quantity));
                updateTotal();
            }
        });

        // Delivery Method Listeners
        cardSelfPickup.setOnClickListener(v -> {
            isHomeDelivery = false;
            updateDeliveryUI();
        });

        cardHomeDelivery.setOnClickListener(v -> {
            isHomeDelivery = true;
            updateDeliveryUI();
        });

        // Confirm Button
        btnConfirm.setOnClickListener(v -> placeOrder());

        MaterialButton btnWriteReview = findViewById(R.id.btn_write_review);
        if (btnWriteReview != null) {
            btnWriteReview.setOnClickListener(v -> {
                Intent intent = new Intent(ProductDetailsActivity.this, SendFeedbackActivity.class);
                intent.putExtra("feedback_type", "product");
                intent.putExtra("product_id", product.getId());
                intent.putExtra("product_name", product.getName());
                startActivity(intent);
            });
        }
    }

    private void updateDeliveryUI() {
        if (!isHomeDelivery) {
            // Self Pickup Selected
            cardSelfPickup.setStrokeWidth(4);
            cardSelfPickup.setCardBackgroundColor(getResources().getColor(R.color.nav_bg_active));
            cardHomeDelivery.setStrokeWidth(0);
            cardHomeDelivery.setCardBackgroundColor(getResources().getColor(R.color.white));
        } else {
            // Home Delivery Selected
            cardHomeDelivery.setStrokeWidth(4);
            cardHomeDelivery.setCardBackgroundColor(getResources().getColor(R.color.nav_bg_active));
            cardSelfPickup.setStrokeWidth(0);
            cardSelfPickup.setCardBackgroundColor(getResources().getColor(R.color.white));
        }
    }

    private void updateTotal() {
        double total = product.getPrice() * quantity;
        tvTotalValue.setText("₹ " + total);

        // Adjust delivery options based on quantity thresholds
        if (quantity <= 4) {
            // Only Self‑Pickup available, hide Home Delivery option
            isHomeDelivery = false;
            cardHomeDelivery.setVisibility(View.GONE);
            cardSelfPickup.setVisibility(View.VISIBLE);
            // Hide address input for low quantity
            tilAddress.setVisibility(View.GONE);
        } else { // quantity >= 5
            // Both options visible, default to Home Delivery
            isHomeDelivery = true;
            cardHomeDelivery.setVisibility(View.VISIBLE);
            cardSelfPickup.setVisibility(View.VISIBLE);
            // Show address input for high quantity
            tilAddress.setVisibility(View.VISIBLE);
        }
        updateDeliveryUI();
    }

    private void placeOrder() {
        double totalPrice = product.getPrice() * quantity;
        Intent intent = new Intent(ProductDetailsActivity.this, PaymentActivity.class);
        intent.putExtra("product_id", product.getId());
        intent.putExtra("product_name", product.getName());
        intent.putExtra("quantity", quantity);
        intent.putExtra("total_price", totalPrice);
        // Include address if visible (quantity >= 5)
        if (tilAddress.getVisibility() == View.VISIBLE) {
            intent.putExtra("address", etAddress.getText().toString());
        } else {
            intent.putExtra("address", "");
        }
        startActivity(intent);
    }
}
