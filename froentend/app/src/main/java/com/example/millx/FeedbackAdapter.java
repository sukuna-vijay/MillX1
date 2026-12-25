package com.example.millx;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;
import java.util.List;

public class FeedbackAdapter extends RecyclerView.Adapter<FeedbackAdapter.ViewHolder> {

    public interface OnFeedbackDeleteListener {
        void onDeleteClick(FeedbackItem item);
    }

    public static class FeedbackItem {
        public int id;
        public String feedbackType;
        public int rating;
        public String category;
        public String machineName;
        public String productName;
        public String message;
        public String createdAt;
        public String userName;
        public String userEmail;
    }

    private final Context context;
    private List<FeedbackItem> items;
    private final OnFeedbackDeleteListener deleteListener;

    public FeedbackAdapter(Context context, List<FeedbackItem> items, OnFeedbackDeleteListener deleteListener) {
        this.context = context;
        this.items = items;
        this.deleteListener = deleteListener;
    }

    public void updateList(List<FeedbackItem> newItems) {
        this.items = newItems;
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(context).inflate(R.layout.item_feedback, parent, false);
        return new ViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        FeedbackItem item = items.get(position);
        holder.tvName.setText(item.userName != null && !item.userName.isEmpty() ? item.userName : "Customer");
        holder.tvEmail.setText(item.userEmail != null && !item.userEmail.isEmpty() ? item.userEmail : "");
        holder.tvRating.setText("★ " + item.rating + "/5");
        holder.tvCategory.setText(item.category != null && !item.category.isEmpty() ? item.category : "App Feedback");
        holder.tvMessage.setText(item.message != null ? item.message : "");
        holder.tvDate.setText(item.createdAt != null ? item.createdAt : "");

        String target = null;
        if ("machine".equalsIgnoreCase(item.feedbackType) && item.machineName != null && !item.machineName.isEmpty()) {
            target = item.machineName;
        } else if ("product".equalsIgnoreCase(item.feedbackType) && item.productName != null && !item.productName.isEmpty()) {
            target = item.productName;
        }
        if (target != null) {
            holder.tvTarget.setVisibility(View.VISIBLE);
            holder.tvTarget.setText("• " + target);
        } else {
            holder.tvTarget.setVisibility(View.GONE);
        }

        holder.btnDelete.setOnClickListener(v -> {
            if (deleteListener != null) {
                deleteListener.onDeleteClick(item);
            }
        });
    }

    @Override
    public int getItemCount() {
        return items != null ? items.size() : 0;
    }

    static class ViewHolder extends RecyclerView.ViewHolder {
        TextView tvName, tvEmail, tvRating, tvCategory, tvTarget, tvMessage, tvDate;
        ImageView btnDelete;

        ViewHolder(@NonNull View itemView) {
            super(itemView);
            tvName = itemView.findViewById(R.id.tv_fb_user_name);
            tvEmail = itemView.findViewById(R.id.tv_fb_user_email);
            tvRating = itemView.findViewById(R.id.tv_fb_rating);
            tvCategory = itemView.findViewById(R.id.tv_fb_category);
            tvTarget = itemView.findViewById(R.id.tv_fb_target);
            tvMessage = itemView.findViewById(R.id.tv_fb_message);
            tvDate = itemView.findViewById(R.id.tv_fb_date);
            btnDelete = itemView.findViewById(R.id.btn_delete_feedback);
        }
    }
}
