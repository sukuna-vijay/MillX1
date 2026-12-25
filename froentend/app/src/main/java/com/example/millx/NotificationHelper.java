package com.example.millx;

import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.os.Build;

import androidx.core.app.NotificationCompat;
import androidx.core.app.NotificationManagerCompat;
import androidx.core.content.ContextCompat;

public class NotificationHelper {

    public static final String CHANNEL_ID = "millx_notifications";
    public static final String CHANNEL_NAME = "MillX Updates & Alerts";

    public static void ensureChannel(Context context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            NotificationChannel channel = new NotificationChannel(
                    CHANNEL_ID,
                    CHANNEL_NAME,
                    NotificationManager.IMPORTANCE_HIGH
            );
            channel.setDescription("Order, machine, product, and feedback notifications for MillX");
            NotificationManager nm = context.getSystemService(NotificationManager.class);
            if (nm != null) {
                nm.createNotificationChannel(channel);
            }
        }
    }

    public static void showNotification(Context context, String title, String message, String targetScreen) {
        ensureChannel(context);

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (ContextCompat.checkSelfPermission(context, android.Manifest.permission.POST_NOTIFICATIONS)
                    != PackageManager.PERMISSION_GRANTED) {
                return;
            }
        }

        Intent intent = resolveTargetIntent(context, targetScreen);
        intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP);
        PendingIntent pendingIntent = PendingIntent.getActivity(
                context,
                (int) (System.currentTimeMillis() & 0x7FFFFFFF),
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE
        );

        NotificationCompat.Builder builder = new NotificationCompat.Builder(context, CHANNEL_ID)
                .setSmallIcon(R.drawable.logo)
                .setContentTitle(title != null ? title : "MillX")
                .setContentText(message != null ? message : "")
                .setStyle(new NotificationCompat.BigTextStyle().bigText(message))
                .setPriority(NotificationCompat.PRIORITY_HIGH)
                .setAutoCancel(true)
                .setContentIntent(pendingIntent);

        NotificationManagerCompat.from(context).notify(
                (int) (System.currentTimeMillis() & 0x7FFFFFFF),
                builder.build()
        );
    }

    public static Intent resolveTargetIntent(Context context, String targetScreen) {
        if ("customer_orders".equalsIgnoreCase(targetScreen)) {
            return new Intent(context, CustomerProductOrdersActivity.class);
        } else if ("admin_feedback".equalsIgnoreCase(targetScreen)) {
            return new Intent(context, UserFeedbackActivity.class);
        } else if ("products".equalsIgnoreCase(targetScreen)) {
            return new Intent(context, ProductsActivity.class);
        } else if ("user_home".equalsIgnoreCase(targetScreen)) {
            return new Intent(context, MainActivity.class);
        }
        SessionManager session = new SessionManager(context);
        if ("admin".equalsIgnoreCase(session.getRole())) {
            return new Intent(context, AdminNotificationActivity.class);
        }
        return new Intent(context, NotificationActivity.class);
    }
}
