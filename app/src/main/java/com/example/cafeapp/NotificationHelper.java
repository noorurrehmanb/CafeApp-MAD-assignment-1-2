package com.example.cafeapp;

import android.annotation.SuppressLint;
import android.app.AlarmManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.os.SystemClock;

import androidx.core.app.NotificationChannelCompat;
import androidx.core.app.NotificationCompat;
import androidx.core.app.NotificationManagerCompat;

/** Reusable notifications: call show() from any module. */
public final class NotificationHelper {
    private static final String CHANNEL_ID = "orders";
    private static final long READY_DELAY_MS = 60 * 1000;

    private NotificationHelper() { }

    /** Shows a notification that opens the Orders tab when tapped. */
    @SuppressLint("MissingPermission") // checked with areNotificationsEnabled()
    public static void show(Context context, int id, String title, String text) {
        NotificationManagerCompat manager = NotificationManagerCompat.from(context);
        if (!manager.areNotificationsEnabled()) return;

        // Creating a channel that already exists does nothing
        manager.createNotificationChannel(new NotificationChannelCompat.Builder(
                CHANNEL_ID, NotificationManagerCompat.IMPORTANCE_HIGH)
                .setName(context.getString(R.string.channel_orders))
                .build());

        Intent open = new Intent(context, DashboardActivity.class)
                .putExtra(DashboardActivity.EXTRA_TAB, DashboardActivity.TAB_ORDERS)
                .addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP);
        PendingIntent tap = PendingIntent.getActivity(context, 0, open,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);

        manager.notify(id, new NotificationCompat.Builder(context, CHANNEL_ID)
                .setSmallIcon(R.drawable.ic_logo)
                .setContentTitle(title)
                .setContentText(text)
                .setPriority(NotificationCompat.PRIORITY_HIGH)
                .setContentIntent(tap)
                .setAutoCancel(true)
                .build());
    }

    /** Asks Android to send a broadcast to OrderReadyReceiver after about a minute. */
    public static void scheduleOrderReady(Context context, long orderId) {
        Intent intent = new Intent(context, OrderReadyReceiver.class)
                .putExtra(OrderReadyReceiver.EXTRA_ORDER_ID, orderId);
        PendingIntent broadcast = PendingIntent.getBroadcast(context, (int) orderId, intent,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
        AlarmManager alarms = (AlarmManager) context.getSystemService(Context.ALARM_SERVICE);
        alarms.set(AlarmManager.ELAPSED_REALTIME_WAKEUP,
                SystemClock.elapsedRealtime() + READY_DELAY_MS, broadcast);
    }
}
