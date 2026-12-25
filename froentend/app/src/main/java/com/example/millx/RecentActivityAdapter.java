package com.example.millx;

import android.content.Context;
import android.content.res.ColorStateList;
import android.graphics.Color;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;
import com.google.android.material.card.MaterialCardView;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.List;
import java.util.Locale;

public class RecentActivityAdapter extends RecyclerView.Adapter<RecentActivityAdapter.ViewHolder> {

    public interface OnActivityDeleteListener {
        void onDeleteActivity(DashboardResponse.ActivityItem item);
    }

    private final Context context;
    private List<DashboardResponse.ActivityItem> items;
    private OnActivityDeleteListener deleteListener;

    public RecentActivityAdapter(Context context, List<DashboardResponse.ActivityItem> items) {
        this.context = context;
        this.items = items;
    }

    public void setOnActivityDeleteListener(OnActivityDeleteListener deleteListener) {
        this.deleteListener = deleteListener;
    }

    public void updateList(List<DashboardResponse.ActivityItem> newItems) {
        this.items = newItems;
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(context).inflate(R.layout.item_recent_activity, parent, false);
        return new ViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        DashboardResponse.ActivityItem item = items.get(position);
        holder.tvTitle.setText(item.getTitle() != null ? item.getTitle() : "Activity");
        String desc = item.getDescription();
        if (desc != null && !desc.trim().isEmpty()) {
            holder.tvDesc.setVisibility(View.VISIBLE);
            holder.tvDesc.setText(desc.trim());
        } else {
            holder.tvDesc.setVisibility(View.GONE);
        }
        holder.tvTime.setText(formatTimeAgo(item.getCreatedAt()));

        String type = item.getType() != null ? item.getType() : "";
        int bgColor;
        int tintColor;
        int iconRes;

        if ("stock_updated".equalsIgnoreCase(type)) {
            bgColor = Color.parseColor("#FEF3C7");
            tintColor = Color.parseColor("#D97706");
            iconRes = android.R.drawable.ic_menu_sort_by_size;
        } else if ("product_added".equalsIgnoreCase(type) || "product_updated".equalsIgnoreCase(type)) {
            bgColor = Color.parseColor("#DBEAFE");
            tintColor = Color.parseColor("#1D4ED8");
            iconRes = android.R.drawable.ic_menu_agenda;
        } else if ("machine_updated".equalsIgnoreCase(type)) {
            bgColor = Color.parseColor("#E8F5E5");
            tintColor = Color.parseColor("#2E7D22");
            iconRes = android.R.drawable.ic_menu_preferences;
        } else if ("new_feedback".equalsIgnoreCase(type)) {
            bgColor = Color.parseColor("#F3E8FF");
            tintColor = Color.parseColor("#7C3AED");
            iconRes = android.R.drawable.ic_dialog_email;
        } else {
            bgColor = Color.parseColor("#E8F5E5");
            tintColor = Color.parseColor("#2E7D22");
            iconRes = android.R.drawable.ic_menu_today;
        }

        holder.cardIcon.setCardBackgroundColor(bgColor);
        holder.ivIcon.setImageResource(iconRes);
        holder.ivIcon.setImageTintList(ColorStateList.valueOf(tintColor));

        if (holder.btnDelete != null) {
            holder.btnDelete.setOnClickListener(v -> {
                if (deleteListener != null) {
                    deleteListener.onDeleteActivity(item);
                }
            });
        }
    }

    @Override
    public int getItemCount() {
        return items != null ? items.size() : 0;
    }

    private String formatTimeAgo(String createdAt) {
        if (createdAt == null || createdAt.trim().isEmpty()) {
            return "Recent";
        }
        try {
            SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault());
            Date date = sdf.parse(createdAt);
            if (date == null) return createdAt;
            long diffMs = System.currentTimeMillis() - date.getTime();
            if (diffMs < 0) return createdAt.substring(5, 16);
            long mins = diffMs / 60000;
            if (mins < 1) return "Just now";
            if (mins < 60) return mins + "m ago";
            long hours = mins / 60;
            if (hours < 24) return hours + "h ago";
            long days = hours / 24;
            if (days < 7) return days + "d ago";
            return new SimpleDateFormat("dd MMM, HH:mm", Locale.getDefault()).format(date);
        } catch (Exception e) {
            return createdAt.length() >= 10 ? createdAt.substring(5, 10) : createdAt;
        }
    }

    static class ViewHolder extends RecyclerView.ViewHolder {
        MaterialCardView cardIcon;
        ImageView ivIcon, btnDelete;
        TextView tvTitle, tvDesc, tvTime;

        ViewHolder(@NonNull View itemView) {
            super(itemView);
            cardIcon = itemView.findViewById(R.id.card_activity_icon);
            ivIcon = itemView.findViewById(R.id.iv_activity_icon);
            btnDelete = itemView.findViewById(R.id.btn_delete_activity);
            tvTitle = itemView.findViewById(R.id.tv_activity_title);
            tvDesc = itemView.findViewById(R.id.tv_activity_desc);
            tvTime = itemView.findViewById(R.id.tv_activity_time);
        }
    }
}
