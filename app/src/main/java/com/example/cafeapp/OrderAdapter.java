package com.example.cafeapp;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ArrayAdapter;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import java.util.List;

/** Custom ArrayAdapter that shows orders in a ListView. */
public class OrderAdapter extends ArrayAdapter<Order> {

    public OrderAdapter(Context context, List<Order> orders) {
        super(context, R.layout.item_order, orders);
    }

    @NonNull
    @Override
    public View getView(int position, @Nullable View convertView, @NonNull ViewGroup parent) {
        View view = convertView;
        if (view == null) { // reuse old rows when possible
            view = LayoutInflater.from(getContext()).inflate(R.layout.item_order, parent, false);
        }
        Order order = getItem(position);
        ((TextView) view.findViewById(R.id.tvOrderTitle))
                .setText(getContext().getString(R.string.order_number, order.id));
        ((TextView) view.findViewById(R.id.tvOrderStatus))
                .setText(order.completed ? R.string.status_completed : R.string.status_placed);
        ((TextView) view.findViewById(R.id.tvOrderSummary)).setText(order.summary);
        ((TextView) view.findViewById(R.id.tvOrderDate)).setText(order.placedAt);
        ((TextView) view.findViewById(R.id.tvOrderTotal))
                .setText(getContext().getString(R.string.price, order.total));
        return view;
    }
}
