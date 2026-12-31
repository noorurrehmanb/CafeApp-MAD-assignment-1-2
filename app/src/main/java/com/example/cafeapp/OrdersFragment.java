package com.example.cafeapp;

import android.os.Bundle;
import android.view.ContextMenu;
import android.view.MenuItem;
import android.view.View;
import android.widget.AdapterView;
import android.widget.ListView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

/** Orders tab: order history in a ListView, with a context menu on each order. */
public class OrdersFragment extends Fragment {
    private CafeDbHelper db;
    private ListView lvOrders;

    public OrdersFragment() {
        super(R.layout.fragment_orders);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        db = CafeDbHelper.get(requireContext());
        lvOrders = view.findViewById(R.id.lvOrders);
        lvOrders.setEmptyView(view.findViewById(R.id.tvEmpty));
        registerForContextMenu(lvOrders);
    }

    @Override
    public void onResume() {
        super.onResume();
        loadOrders();
    }

    private void loadOrders() {
        lvOrders.setAdapter(new OrderAdapter(requireContext(), db.getOrders()));
    }

    @Override
    public void onCreateContextMenu(@NonNull ContextMenu menu, @NonNull View v,
                                    @Nullable ContextMenu.ContextMenuInfo menuInfo) {
        super.onCreateContextMenu(menu, v, menuInfo);
        requireActivity().getMenuInflater().inflate(R.menu.context_order, menu);
        Order order = orderAt(menuInfo);
        menu.setHeaderTitle(getString(R.string.order_number, order.id));
        menu.findItem(R.id.context_complete).setVisible(!order.completed);
    }

    @Override
    public boolean onContextItemSelected(@NonNull MenuItem choice) {
        if (choice.getItemId() == R.id.context_complete) {
            db.completeOrder(orderAt(choice.getMenuInfo()).id);
        } else if (choice.getItemId() == R.id.context_delete_order) {
            db.deleteOrder(orderAt(choice.getMenuInfo()).id);
        } else {
            return super.onContextItemSelected(choice);
        }
        SyncManager.start(requireContext(), null);
        loadOrders();
        return true;
    }

    private Order orderAt(ContextMenu.ContextMenuInfo info) {
        int position = ((AdapterView.AdapterContextMenuInfo) info).position;
        return (Order) lvOrders.getItemAtPosition(position);
    }
}
