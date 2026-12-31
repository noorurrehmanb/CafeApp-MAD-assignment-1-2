package com.example.cafeapp;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

/** Receives the scheduled broadcast and tells the user that the order is ready. */
public class OrderReadyReceiver extends BroadcastReceiver {
    public static final String EXTRA_ORDER_ID = "order_id";

    @Override
    public void onReceive(Context context, Intent intent) {
        long orderId = intent.getLongExtra(EXTRA_ORDER_ID, 0);
        // The order may have been completed or deleted in the meantime
        if (!CafeDbHelper.get(context).isOrderOpen(orderId)) return;
        NotificationHelper.show(context, (int) orderId,
                context.getString(R.string.order_ready_title),
                context.getString(R.string.order_ready_text, orderId));
    }
}
