package com.example.millx;

import android.Manifest;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.graphics.Bitmap;
import android.net.Uri;
import android.os.Bundle;
import android.provider.MediaStore;
import android.view.View;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;

import com.google.android.material.button.MaterialButton;
import com.google.android.material.card.MaterialCardView;

import java.io.IOException;

import com.bumptech.glide.Glide;
import okhttp3.MediaType;
import okhttp3.MultipartBody;
import okhttp3.RequestBody;
import okhttp3.ResponseBody;
import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;
import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import android.database.Cursor;
import androidx.recyclerview.widget.RecyclerView;
import java.util.ArrayList;
import java.util.List;

public class EditMachineDetailsActivity extends AppCompatActivity {

    private ImageView machineImgPreview;
    private TextView tvCurrentStatus;
    private View statusDot;
    private ActivityResultLauncher<Intent> cameraLauncher;
    private ActivityResultLauncher<Intent> galleryLauncher;
    private ActivityResultLauncher<String[]> permissionLauncher;

    private EditText editName;
    private Machine machine;
    private String currentStatus = "Running";
    private File photoFile;
    private File productPhotoFile;
    private boolean isSelectingMachineImage = true;
    private ImageView productImgPreviewInDialog;
    private RecyclerView rvProducts;
    private MachineProductAdapter productAdapter;
    private java.util.List<Product> products = new java.util.ArrayList<>();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_edit_machine_details);

        machineImgPreview = findViewById(R.id.machine_img_preview);
        tvCurrentStatus = findViewById(R.id.tv_current_status);
        statusDot = findViewById(R.id.status_dot);

        editName = findViewById(R.id.edit_name);

        MaterialCardView btnChangePhoto = findViewById(R.id.btn_change_photo);
        View btnStatusDropdown = findViewById(R.id.btn_status_dropdown);
        MaterialButton btnSave = findViewById(R.id.btn_save);
        ImageView btnBack = findViewById(R.id.btn_back);
        ImageView btnDelete = findViewById(R.id.btn_delete);
        TextView btnCancel = findViewById(R.id.btn_cancel);
        com.google.android.material.floatingactionbutton.FloatingActionButton btnAddProduct = findViewById(R.id.btn_add_product);
        rvProducts = findViewById(R.id.rv_machine_products);

        // Receive Data
        if (getIntent().hasExtra("machine_data")) {
            machine = (Machine) getIntent().getSerializableExtra("machine_data");
            populateFields();
        }

        setupLaunchers();

        if (btnChangePhoto != null) {
            btnChangePhoto.setOnClickListener(v -> {
                isSelectingMachineImage = true;
                showImageSourceDialog();
            });
        }

        if (btnStatusDropdown != null) {
            btnStatusDropdown.setOnClickListener(v -> showStatusSelectionDialog());
        }

        if (btnBack != null) {
            btnBack.setOnClickListener(v -> finish());
        }

        if (btnDelete != null) {
            btnDelete.setOnClickListener(v -> confirmDelete());
        }

        if (btnCancel != null) {
            btnCancel.setOnClickListener(v -> finish());
        }

        if (btnSave != null) {
            btnSave.setOnClickListener(v -> updateMachine());
        }

        if (btnAddProduct != null) {
            btnAddProduct.setOnClickListener(v -> showAddProductDialog());
        }

        setupProductList();
    }

    private void setupProductList() {
        if (rvProducts == null) return;
        productAdapter = new MachineProductAdapter(this, products);
        productAdapter.setOnProductLongClickListener((product, position) -> showProductOptionsDialog(product, position));
        rvProducts.setAdapter(productAdapter);
        fetchMachineProducts();
    }

    private void showProductOptionsDialog(Product product, int position) {
        String[] options = {"Edit", "Delete"};
        new AlertDialog.Builder(this)
                .setTitle("Product Options")
                .setItems(options, (dialog, which) -> {
                    if (which == 0) {
                        showEditProductDialog(product);
                    } else if (which == 1) {
                        confirmDeleteProduct(product, position);
                    }
                })
                .show();
    }

    private Product selectedProductToEdit;

    private void showEditProductDialog(Product product) {
        this.selectedProductToEdit = product;
        AlertDialog.Builder builder = new AlertDialog.Builder(this);
        View dialogView = getLayoutInflater().inflate(R.layout.dialog_add_product, null);
        builder.setView(dialogView);

        EditText editProductName = dialogView.findViewById(R.id.edit_product_name);
        EditText editProductPrice = dialogView.findViewById(R.id.edit_product_price);
        productImgPreviewInDialog = dialogView.findViewById(R.id.img_product_preview);
        android.widget.RadioGroup rgUnit = dialogView.findViewById(R.id.rg_unit);
        View btnSelectImage = dialogView.findViewById(R.id.btn_select_product_image);
        View btnCancel = dialogView.findViewById(R.id.btn_dialog_cancel);
        MaterialButton btnAdd = dialogView.findViewById(R.id.btn_dialog_add);
        TextView tvDialogTitle = dialogView.findViewById(R.id.tv_dialog_title);
        
        if(tvDialogTitle != null) {
            tvDialogTitle.setText("Edit Product");
        }
        btnAdd.setText("Save");

        editProductName.setText(product.getName());
        editProductPrice.setText(String.valueOf(product.getPrice()));

        if ("Bag".equalsIgnoreCase(product.getUnit())) {
            rgUnit.check(R.id.rb_bag);
        } else {
            rgUnit.check(R.id.rb_kg);
        }

        if (product.getImage() != null && !product.getImage().isEmpty()) {
            Glide.with(this)
                .load(ApiClient.BASE_URL + product.getImage().replace("../", ""))
                .into(productImgPreviewInDialog);
        }

        AlertDialog dialog = builder.create();
        dialog.getWindow().setBackgroundDrawableResource(android.R.color.transparent);

        btnSelectImage.setOnClickListener(v -> {
            isSelectingMachineImage = false;
            showImageSourceDialog();
        });

        btnCancel.setOnClickListener(v -> dialog.dismiss());

        btnAdd.setOnClickListener(v -> {
            String name = editProductName.getText().toString().trim();
            String price = editProductPrice.getText().toString().trim();
            String unit = "KG";
            if (rgUnit.getCheckedRadioButtonId() == R.id.rb_bag) {
                unit = "Bag";
            }

            if (name.isEmpty() || price.isEmpty()) {
                Toast.makeText(this, "Name and Price are required", Toast.LENGTH_SHORT).show();
                return;
            }

            saveEditedProduct(product.getId(), name, price, unit, dialog);
        });

        productPhotoFile = null;
        isSelectingMachineImage = true;

        dialog.show();
    }

    private void saveEditedProduct(int productId, String name, String price, String unit, AlertDialog dialog) {
        ApiService apiService = ApiClient.getClient().create(ApiService.class);

        RequestBody idPart = RequestBody.create(MediaType.parse("text/plain"), String.valueOf(productId));
        RequestBody namePart = RequestBody.create(MediaType.parse("text/plain"), name);
        RequestBody pricePart = RequestBody.create(MediaType.parse("text/plain"), price);
        RequestBody unitPart = RequestBody.create(MediaType.parse("text/plain"), unit);
        RequestBody descPart = RequestBody.create(MediaType.parse("text/plain"), "Updated from Admin");

        MultipartBody.Part imagePart = null;
        if (productPhotoFile != null) {
            RequestBody requestFile = RequestBody.create(MediaType.parse("image/*"), productPhotoFile);
            imagePart = MultipartBody.Part.createFormData("image", productPhotoFile.getName(), requestFile);
        }

        apiService.updateProduct(idPart, namePart, pricePart, unitPart, descPart, imagePart)
                .enqueue(new Callback<ResponseBody>() {
                    @Override
                    public void onResponse(Call<ResponseBody> call, Response<ResponseBody> response) {
                        if (response.isSuccessful()) {
                            Toast.makeText(EditMachineDetailsActivity.this, "Product updated successfully", Toast.LENGTH_SHORT).show();
                            fetchMachineProducts();
                            dialog.dismiss();
                        } else {
                            Toast.makeText(EditMachineDetailsActivity.this, "Failed to update product", Toast.LENGTH_SHORT).show();
                        }
                    }

                    @Override
                    public void onFailure(Call<ResponseBody> call, Throwable t) {
                        Toast.makeText(EditMachineDetailsActivity.this, "Error: " + t.getMessage(), Toast.LENGTH_SHORT).show();
                    }
                });
    }

    private void confirmDeleteProduct(Product product, int position) {
        new AlertDialog.Builder(this)
                .setTitle("Delete Product")
                .setMessage("Are you sure you want to delete " + product.getName() + "?")
                .setPositiveButton("Delete", (dialog, which) -> deleteProduct(product, position))
                .setNegativeButton("Cancel", null)
                .show();
    }

    private void deleteProduct(Product product, int position) {
        ApiService apiService = ApiClient.getClient().create(ApiService.class);
        apiService.deleteProduct(new ProductRequest(product.getId())).enqueue(new Callback<ResponseBody>() {
            @Override
            public void onResponse(Call<ResponseBody> call, Response<ResponseBody> response) {
                if (response.isSuccessful()) {
                    Toast.makeText(EditMachineDetailsActivity.this, "Product deleted", Toast.LENGTH_SHORT).show();
                    products.remove(position);
                    if (productAdapter != null) productAdapter.notifyItemRemoved(position);
                } else {
                    Toast.makeText(EditMachineDetailsActivity.this, "Failed to delete product", Toast.LENGTH_SHORT).show();
                }
            }

            @Override
            public void onFailure(Call<ResponseBody> call, Throwable t) {
                Toast.makeText(EditMachineDetailsActivity.this, "Error: " + t.getMessage(), Toast.LENGTH_SHORT).show();
            }
        });
    }

    private void fetchMachineProducts() {
        if (machine == null) return;
        ApiService apiService = ApiClient.getClient().create(ApiService.class);
        apiService.getAdminPrices(machine.getId()).enqueue(new Callback<java.util.List<Product>>() {
            @Override
            public void onResponse(Call<java.util.List<Product>> call, Response<java.util.List<Product>> response) {
                if (response.isSuccessful() && response.body() != null) {
                    products.clear();
                    products.addAll(response.body());
                    if (productAdapter != null) productAdapter.notifyDataSetChanged();
                } else {
                    Toast.makeText(EditMachineDetailsActivity.this, "Server Error: " + response.code(), Toast.LENGTH_SHORT).show();
                }
            }

            @Override
            public void onFailure(Call<java.util.List<Product>> call, Throwable t) {
                android.util.Log.e("EditMachine", "Failed to load products: " + t.getMessage());
                Toast.makeText(EditMachineDetailsActivity.this, "Failed to load products: " + t.getMessage(), Toast.LENGTH_SHORT).show();
            }
        });
    }

    private void populateFields() {
        if (machine == null)
            return;

        if (editName != null)
            editName.setText(machine.getMachineName());

        currentStatus = machine.getMachineStatus();
        if (machine.getImage() != null && !machine.getImage().trim().isEmpty()) {
            String cleanPath = machine.getImage().replace("../", "").trim().replaceAll("^/+", "");
            String fullUrl = (cleanPath.startsWith("http://") || cleanPath.startsWith("https://"))
                    ? cleanPath
                    : ApiClient.BASE_URL + cleanPath;
            Glide.with(this)
                    .load(fullUrl)
                    .placeholder(R.drawable.ic_idly_machine)
                    .error(R.drawable.ic_idly_machine)
                    .into(machineImgPreview);
        }

        updateStatusUI();
    }

    private void updateStatusUI() {
        if ("Available".equalsIgnoreCase(currentStatus) || "Running".equalsIgnoreCase(currentStatus)
                || "active".equalsIgnoreCase(currentStatus)) {
            tvCurrentStatus.setText("Available");
            statusDot.setBackgroundResource(R.drawable.circle_green);
        } else {
            tvCurrentStatus.setText("Not Available");
            statusDot.setBackgroundResource(R.drawable.circle_red);
        }
    }

    private void showStatusSelectionDialog() {
        String[] options = { "Available", "Not Available" };
        AlertDialog.Builder builder = new AlertDialog.Builder(this);
        builder.setTitle("Select Machine Status");
        builder.setItems(options, (dialog, which) -> {
            if (which == 0) {
                currentStatus = "Running";
            } else {
                currentStatus = "Stopped";
            }
            updateStatusUI();
        });
        builder.show();
    }

    private void updateMachine() {
        String name = editName.getText().toString().trim();
        String minCap = (machine != null && machine.getMinCapacity() != null && !machine.getMinCapacity().trim().isEmpty())
                ? machine.getMinCapacity().trim() : "0";
        String maxCap = (machine != null && machine.getMaxCapacity() != null && !machine.getMaxCapacity().trim().isEmpty())
                ? machine.getMaxCapacity().trim() : "0";
        String unit = (machine != null && machine.getUnit() != null) ? machine.getUnit() : "";
        String description = (machine != null && machine.getDescription() != null) ? machine.getDescription() : "";

        if (name.isEmpty()) {
            Toast.makeText(this, "Name is required", Toast.LENGTH_SHORT).show();
            return;
        }

        int id = machine != null ? machine.getId() : -1;
        if (id == -1) {
            Toast.makeText(this, "Invalid machine ID", Toast.LENGTH_SHORT).show();
            return;
        }

        MaterialButton btnSave = findViewById(R.id.btn_save);
        if (btnSave != null) btnSave.setEnabled(false);

        // Prepare RequestBody
        RequestBody idPart = RequestBody.create(MediaType.parse("text/plain"), String.valueOf(id));
        RequestBody namePart = RequestBody.create(MediaType.parse("text/plain"), name);
        RequestBody statusPart = RequestBody.create(MediaType.parse("text/plain"), currentStatus);
        RequestBody minPart = RequestBody.create(MediaType.parse("text/plain"), minCap);
        RequestBody maxPart = RequestBody.create(MediaType.parse("text/plain"), maxCap);
        RequestBody unitPart = RequestBody.create(MediaType.parse("text/plain"), unit);
        RequestBody descPart = RequestBody.create(MediaType.parse("text/plain"), description);

        MultipartBody.Part imagePart = null;
        if (photoFile != null) {
            RequestBody requestFile = RequestBody.create(MediaType.parse("image/*"), photoFile);
            imagePart = MultipartBody.Part.createFormData("image", photoFile.getName(), requestFile);
        }

        ApiService apiService = ApiClient.getClient().create(ApiService.class);
        apiService.updateMachineDetails(
                idPart, namePart, statusPart, minPart, maxPart, unitPart, descPart, imagePart)
                .enqueue(new Callback<ResponseBody>() {
                    @Override
                    public void onResponse(Call<ResponseBody> call, Response<ResponseBody> response) {
                        if (btnSave != null) btnSave.setEnabled(true);
                        if (response.isSuccessful() && response.body() != null) {
                            try {
                                org.json.JSONObject json = new org.json.JSONObject(response.body().string());
                                String st = json.optString("status", "");
                                String msg = json.optString("message", "Machine updated successfully");
                                if ("success".equalsIgnoreCase(st)) {
                                    Toast.makeText(EditMachineDetailsActivity.this, msg, Toast.LENGTH_SHORT).show();
                                    finish();
                                } else {
                                    Toast.makeText(EditMachineDetailsActivity.this, "Update failed: " + msg, Toast.LENGTH_LONG).show();
                                }
                            } catch (Exception e) {
                                Toast.makeText(EditMachineDetailsActivity.this, "Machine updated successfully", Toast.LENGTH_SHORT).show();
                                finish();
                            }
                        } else {
                            Toast.makeText(EditMachineDetailsActivity.this, "Update failed: " + response.code(),
                                    Toast.LENGTH_SHORT).show();
                        }
                    }

                    @Override
                    public void onFailure(Call<ResponseBody> call, Throwable t) {
                        if (btnSave != null) btnSave.setEnabled(true);
                        Toast.makeText(EditMachineDetailsActivity.this, "Error: " + t.getMessage(), Toast.LENGTH_SHORT)
                                .show();
                    }
                });
    }

    private void setupLaunchers() {
        cameraLauncher = registerForActivityResult(
                new ActivityResultContracts.StartActivityForResult(),
                result -> {
                    if (result.getResultCode() == RESULT_OK && result.getData() != null) {
                        Bundle extras = result.getData().getExtras();
                        Bitmap imageBitmap = (Bitmap) extras.get("data");
                        if (isSelectingMachineImage) {
                            machineImgPreview.setImageBitmap(imageBitmap);
                            photoFile = saveBitmapToFile(imageBitmap);
                        } else {
                            if (productImgPreviewInDialog != null) {
                                productImgPreviewInDialog.setImageBitmap(imageBitmap);
                                productImgPreviewInDialog.setPadding(0, 0, 0, 0);
                            }
                            productPhotoFile = saveBitmapToFile(imageBitmap);
                        }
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
                            if (isSelectingMachineImage) {
                                machineImgPreview.setImageBitmap(bitmap);
                                photoFile = saveUriToFile(selectedImageUri);
                            } else {
                                if (productImgPreviewInDialog != null) {
                                    productImgPreviewInDialog.setImageBitmap(bitmap);
                                    productImgPreviewInDialog.setPadding(0, 0, 0, 0);
                                }
                                productPhotoFile = saveUriToFile(selectedImageUri);
                            }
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
                        Toast.makeText(this, "Permissions required", Toast.LENGTH_SHORT).show();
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

    private void showAddProductDialog() {
        AlertDialog.Builder builder = new AlertDialog.Builder(this);
        View dialogView = getLayoutInflater().inflate(R.layout.dialog_add_product, null);
        builder.setView(dialogView);

        EditText editProductName = dialogView.findViewById(R.id.edit_product_name);
        EditText editProductPrice = dialogView.findViewById(R.id.edit_product_price);
        productImgPreviewInDialog = dialogView.findViewById(R.id.img_product_preview);
        android.widget.RadioGroup rgUnit = dialogView.findViewById(R.id.rg_unit);
        View btnSelectImage = dialogView.findViewById(R.id.btn_select_product_image);
        View btnCancel = dialogView.findViewById(R.id.btn_dialog_cancel);
        MaterialButton btnAdd = dialogView.findViewById(R.id.btn_dialog_add);

        AlertDialog dialog = builder.create();
        dialog.getWindow().setBackgroundDrawableResource(android.R.color.transparent);

        btnSelectImage.setOnClickListener(v -> {
            isSelectingMachineImage = false;
            showImageSourceDialog();
        });

        btnCancel.setOnClickListener(v -> dialog.dismiss());

        btnAdd.setOnClickListener(v -> {
            String name = editProductName.getText().toString().trim();
            String price = editProductPrice.getText().toString().trim();
            String unit = "KG";
            if (rgUnit.getCheckedRadioButtonId() == R.id.rb_bag) {
                unit = "Bag";
            }

            if (name.isEmpty() || price.isEmpty()) {
                Toast.makeText(this, "Name and Price are required", Toast.LENGTH_SHORT).show();
                return;
            }

            saveProduct(name, price, unit, dialog);
        });

        // Reset product image state
        productPhotoFile = null;
        isSelectingMachineImage = true; // reset to machine by default when dialog closes or starts

        dialog.show();
    }

    private void saveProduct(String name, String price, String unit, AlertDialog dialog) {
        ApiService apiService = ApiClient.getClient().create(ApiService.class);

        RequestBody namePart = RequestBody.create(MediaType.parse("text/plain"), name);
        RequestBody pricePart = RequestBody.create(MediaType.parse("text/plain"), price);
        RequestBody unitPart = RequestBody.create(MediaType.parse("text/plain"), unit);
        RequestBody descPart = RequestBody.create(MediaType.parse("text/plain"), "Added from Admin");
        RequestBody machineIdPart = RequestBody.create(MediaType.parse("text/plain"), String.valueOf(machine.getId()));

        MultipartBody.Part imagePart = null;
        if (productPhotoFile != null) {
            RequestBody requestFile = RequestBody.create(MediaType.parse("image/*"), productPhotoFile);
            imagePart = MultipartBody.Part.createFormData("image", productPhotoFile.getName(), requestFile);
        }

        apiService.addProduct(namePart, pricePart, unitPart, descPart, machineIdPart, imagePart)
                .enqueue(new Callback<ResponseBody>() {
                    @Override
                    public void onResponse(Call<ResponseBody> call, Response<ResponseBody> response) {
                        if (response.isSuccessful()) {
                            Toast.makeText(EditMachineDetailsActivity.this, "Product added successfully", Toast.LENGTH_SHORT).show();
                            fetchMachineProducts();
                            dialog.dismiss();
                        } else {
                            Toast.makeText(EditMachineDetailsActivity.this, "Failed to add product", Toast.LENGTH_SHORT).show();
                        }
                    }

                    @Override
                    public void onFailure(Call<ResponseBody> call, Throwable t) {
                        Toast.makeText(EditMachineDetailsActivity.this, "Error: " + t.getMessage(), Toast.LENGTH_SHORT).show();
                    }
                });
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

    private File saveBitmapToFile(Bitmap bitmap) {
        File filesDir = getFilesDir();
        File imageFile = new File(filesDir, "machine_upload_" + System.currentTimeMillis() + ".jpg");
        try (FileOutputStream fos = new FileOutputStream(imageFile)) {
            bitmap.compress(Bitmap.CompressFormat.JPEG, 90, fos);
            return imageFile;
        } catch (IOException e) {
            e.printStackTrace();
            return null;
        }
    }

    private File saveUriToFile(Uri uri) {
        try {
            InputStream inputStream = getContentResolver().openInputStream(uri);
            File filesDir = getFilesDir();
            File imageFile = new File(filesDir, "machine_upload_" + System.currentTimeMillis() + ".jpg");
            try (FileOutputStream fos = new FileOutputStream(imageFile)) {
                byte[] buffer = new byte[1024];
                int len;
                while ((len = inputStream.read(buffer)) > 0) {
                    fos.write(buffer, 0, len);
                }
                return imageFile;
            }
        } catch (IOException e) {
            e.printStackTrace();
            return null;
        }
    }

    private void confirmDelete() {
        new AlertDialog.Builder(this)
                .setTitle("Delete Machine")
                .setMessage("Are you sure you want to delete this machine?")
                .setPositiveButton("Delete", (dialog, which) -> deleteMachine())
                .setNegativeButton("Cancel", null)
                .show();
    }

    private boolean isDeleting = false;

    private void deleteMachine() {
        if (isDeleting) {
            return;
        }
        int id = machine != null ? machine.getId() : -1;
        if (id == -1)
            return;

        isDeleting = true;

        ApiService apiService = ApiClient.getClient().create(ApiService.class);
        apiService.deleteMachine(new MachineRequest(id)).enqueue(new Callback<ResponseBody>() {
            @Override
            public void onResponse(Call<ResponseBody> call, Response<ResponseBody> response) {
                isDeleting = false;
                if (response.isSuccessful() && response.body() != null) {
                    try {
                        String resp = response.body().string();
                        org.json.JSONObject json = new org.json.JSONObject(resp);
                        if ("error".equalsIgnoreCase(json.optString("status"))) {
                            Toast.makeText(EditMachineDetailsActivity.this,
                                    json.optString("message", "Delete failed"), Toast.LENGTH_LONG).show();
                            return;
                        }
                    } catch (Exception ignored) {
                    }
                    Toast.makeText(EditMachineDetailsActivity.this, "Machine deleted", Toast.LENGTH_SHORT).show();
                    finish();
                } else {
                    Toast.makeText(EditMachineDetailsActivity.this, "Delete failed: " + response.code(),
                            Toast.LENGTH_SHORT).show();
                }
            }

            @Override
            public void onFailure(Call<ResponseBody> call, Throwable t) {
                isDeleting = false;
                Toast.makeText(EditMachineDetailsActivity.this, "Error: " + t.getMessage(), Toast.LENGTH_SHORT).show();
            }
        });
    }
}
