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

public class MachineProductAdapter extends RecyclerView.Adapter<MachineProductAdapter.ProductViewHolder> {

    private Context context;
    private List<Product> productList;
    private OnProductLongClickListener longClickListener;

    public interface OnProductLongClickListener {
        void onProductLongClick(Product product, int position);
    }

    public void setOnProductLongClickListener(OnProductLongClickListener listener) {
        this.longClickListener = listener;
    }

    public MachineProductAdapter(Context context, List<Product> productList) {
        this.context = context;
        this.productList = productList;
    }

    @NonNull
    @Override
    public ProductViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(context).inflate(R.layout.item_machine_product, parent, false);
        return new ProductViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ProductViewHolder holder, int position) {
        Product product = productList.get(position);

        holder.tvName.setText(product.getName());
        holder.tvPrice.setText("Rs " + product.getPrice().intValue());
        holder.tvUnit.setText("/ " + product.getUnit());

        // Load image if available, else use placeholder
        String imagePath = product.getImage();
        if (imagePath != null && !imagePath.isEmpty()) {
            String cleanPath = imagePath.replace("../", "");
            String fullUrl = ApiClient.BASE_URL + cleanPath;
            Glide.with(context)
                    .load(fullUrl)
                    .placeholder(android.R.drawable.ic_menu_gallery)
                    .into(holder.ivIcon);
        }
        
        holder.itemView.setOnLongClickListener(v -> {
            if (longClickListener != null) {
                longClickListener.onProductLongClick(product, position);
                return true;
            }
            return false;
        });
    }

    @Override
    public int getItemCount() {
        return productList.size();
    }

    public static class ProductViewHolder extends RecyclerView.ViewHolder {
        ImageView ivIcon;
        TextView tvName, tvPrice, tvUnit;

        public ProductViewHolder(@NonNull View itemView) {
            super(itemView);
            ivIcon = itemView.findViewById(R.id.iv_product_icon);
            tvName = itemView.findViewById(R.id.tv_product_name);
            tvPrice = itemView.findViewById(R.id.tv_product_price);
            tvUnit = itemView.findViewById(R.id.tv_product_unit);
        }
    }
}
