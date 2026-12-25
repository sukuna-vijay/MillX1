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
import java.util.List;

public class NotificationAdapter extends RecyclerView.Adapter<NotificationAdapter.ViewHolder> {

    public interface OnNotificationClickListener {
        void onNotificationClick(NotificationItem item);
    }

    public interface OnNotificationDeleteListener {
        void onNotificationDelete(NotificationItem item);
    }

    private final Context context;
    private List<NotificationItem> list;
    private final OnNotificationClickListener listener;
    private OnNotificationDeleteListener deleteListener;

    public NotificationAdapter(Context context, List<NotificationItem> list, OnNotificationClickListener listener) {
        this.context = context;
        this.list = list;
        this.listener = listener;
    }

    public void setOnNotificationDeleteListener(OnNotificationDeleteListener deleteListener) {
        this.deleteListener = deleteListener;
    }

    public void updateList(List<NotificationItem> newList) {
        this.list = newList;
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(context).inflate(R.layout.item_notification, parent, false);
        return new ViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        NotificationItem item = list.get(position);
        holder.tvTitle.setText(item.title != null ? item.title : "Notification");
        holder.tvMessage.setText(item.message != null ? item.message : "");
        holder.tvTime.setText(item.createdAt != null ? item.createdAt : "");

        boolean unread = item.isRead == 0;
        holder.unreadDot.setVisibility(unread ? View.VISIBLE : View.GONE);
        holder.itemView.setAlpha(unread ? 1.0f : 0.78f);

        int bg = "alert".equalsIgnoreCase(item.type) ? Color.parseColor("#FEF3C7") : Color.parseColor("#E8F5E5");
        int tint = "alert".equalsIgnoreCase(item.type) ? Color.parseColor("#D97706") : Color.parseColor("#2E7D22");
        holder.cardIcon.setCardBackgroundColor(bg);
        holder.ivIcon.setImageTintList(ColorStateList.valueOf(tint));

        holder.itemView.setOnClickListener(v -> {
            if (listener != null) {
                listener.onNotificationClick(item);
            }
        });

        if (holder.btnDelete != null) {
            holder.btnDelete.setOnClickListener(v -> {
                if (deleteListener != null) {
                    deleteListener.onNotificationDelete(item);
                }
            });
        }
    }

    @Override
    public int getItemCount() {
        return list != null ? list.size() : 0;
    }

    static class ViewHolder extends RecyclerView.ViewHolder {
        MaterialCardView cardIcon;
        ImageView ivIcon;
        TextView tvTitle, tvMessage, tvTime;
        View unreadDot;
        ImageView btnDelete;

        ViewHolder(@NonNull View itemView) {
            super(itemView);
            cardIcon = itemView.findViewById(R.id.card_notif_icon);
            ivIcon = itemView.findViewById(R.id.iv_notif_icon);
            tvTitle = itemView.findViewById(R.id.tv_notif_title);
            tvMessage = itemView.findViewById(R.id.tv_notif_message);
            tvTime = itemView.findViewById(R.id.tv_notif_time);
            unreadDot = itemView.findViewById(R.id.view_unread_dot);
            btnDelete = itemView.findViewById(R.id.btn_delete_notification);
        }
    }
}
