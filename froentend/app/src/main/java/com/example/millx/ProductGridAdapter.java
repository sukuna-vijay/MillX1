package com.example.millx;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;
import com.bumptech.glide.Glide;
import java.util.List;

public class ProductGridAdapter extends RecyclerView.Adapter<ProductGridAdapter.ProductViewHolder> {

    private Context context;
    private List<Product> productList;

    public ProductGridAdapter(Context context, List<Product> productList) {
        this.context = context;
        this.productList = productList;
    }

    @NonNull
    @Override
    public ProductViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(context).inflate(R.layout.item_product_card, parent, false);
        return new ProductViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ProductViewHolder holder, int position) {
        Product product = productList.get(position);

        holder.tvName.setText(product.getName());
        holder.tvPrice.setText("₹ " + product.getPrice());
        holder.tvUnit.setText("/ " + product.getUnit());

        // Load image as circular
        String imagePath = product.getImage();
        if (imagePath != null && !imagePath.isEmpty()) {
            String cleanPath = imagePath.replace("../", "");
            String fullUrl = ApiClient.BASE_URL + cleanPath;
            Glide.with(context)
                    .load(fullUrl)
                    .placeholder(android.R.drawable.ic_menu_gallery)
                    .error(android.R.drawable.ic_menu_gallery)
                    .into(holder.ivImage);
        }

        holder.itemView.setOnClickListener(v -> {
            android.content.Intent intent = new android.content.Intent(context, ProductDetailsActivity.class);
            intent.putExtra("product_data", product);
            context.startActivity(intent);
        });

        if (holder.btnWriteReview != null) {
            holder.btnWriteReview.setOnClickListener(v -> {
                android.content.Intent intent = new android.content.Intent(context, SendFeedbackActivity.class);
                intent.putExtra("feedback_type", "product");
                intent.putExtra("product_id", product.getId());
                intent.putExtra("product_name", product.getName());
                context.startActivity(intent);
            });
        }
    }

    @Override
    public int getItemCount() {
        return productList.size();
    }

    public void updateList(List<Product> list) {
        this.productList = list;
        notifyDataSetChanged();
    }

    public static class ProductViewHolder extends RecyclerView.ViewHolder {
        ImageView ivImage;
        TextView tvName, tvPrice, tvUnit;
        com.google.android.material.button.MaterialButton btnWriteReview;

        public ProductViewHolder(@NonNull View itemView) {
            super(itemView);
            ivImage = itemView.findViewById(R.id.iv_product_image);
            tvName = itemView.findViewById(R.id.tv_product_name);
            tvPrice = itemView.findViewById(R.id.tv_product_price);
            tvUnit = itemView.findViewById(R.id.tv_product_unit);
            btnWriteReview = itemView.findViewById(R.id.btn_write_review);
        }
    }
}
