package com.example.millx;

import com.google.gson.annotations.SerializedName;
import java.io.Serializable;
import java.util.List;

public class DashboardResponse implements Serializable {
    @SerializedName("status")
    private String status;

    @SerializedName("data")
    private DashboardData data;

    public String getStatus() {
        return status;
    }

    public DashboardData getData() {
        return data;
    }

    public static class DashboardData implements Serializable {
        @SerializedName("active_machines")
        private int activeMachines;

        @SerializedName("inactive_machines")
        private int inactiveMachines;

        @SerializedName("total_machines")
        private int totalMachines;

        @SerializedName("total_stock")
        private double totalStock;

        @SerializedName("latest_price")
        private double latestPrice;

        @SerializedName("price_unit")
        private String priceUnit;

        @SerializedName("orders_count")
        private int ordersCount;

        @SerializedName("notification_count")
        private int notificationCount;

        @SerializedName("recent_activity")
        private List<ActivityItem> recentActivity;

        public int getActiveMachines() {
            return activeMachines;
        }

        public int getInactiveMachines() {
            return inactiveMachines;
        }

        public int getTotalMachines() {
            return totalMachines;
        }

        public double getTotalStock() {
            return totalStock;
        }

        public double getLatestPrice() {
            return latestPrice;
        }

        public String getPriceUnit() {
            return priceUnit;
        }

        public int getOrdersCount() {
            return ordersCount;
        }

        public int getNotificationCount() {
            return notificationCount;
        }

        public List<ActivityItem> getRecentActivity() {
            return recentActivity;
        }
    }

    public static class ActivityItem implements Serializable {
        @SerializedName("activity_id")
        private int activityId;

        @SerializedName("type")
        private String type;

        @SerializedName("title")
        private String title;

        @SerializedName("description")
        private String description;

        @SerializedName("created_at")
        private String createdAt;

        public int getActivityId() {
            return activityId;
        }

        public String getType() {
            return type;
        }

        public String getTitle() {
            return title;
        }

        public String getDescription() {
            return description;
        }

        public String getCreatedAt() {
            return createdAt;
        }
    }
}
