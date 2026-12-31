package com.example.cafeapp;

import android.content.pm.PackageManager;
import android.os.Build;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import java.util.List;

/** Cart tab: quantities, offer discount, total and Place Order. */
public class CartFragment extends Fragment {
    private static final String NOTIFICATIONS = "android.permission.POST_NOTIFICATIONS";

    private CafeDbHelper db;
    private OfferStore offers;
    private CartAdapter adapter;
    private TextView tvEmpty, tvDiscount, tvTotal;
    private Button btnPlaceOrder;
    private List<CartLine> lines;
    private int total;

    /** The order continues whether or not the user allows notifications. */
    private final ActivityResultLauncher<String> askNotifications = registerForActivityResult(
            new ActivityResultContracts.RequestPermission(), granted -> confirmOrder());

    public CartFragment() {
        super(R.layout.fragment_cart);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        db = CafeDbHelper.get(requireContext());
        offers = new OfferStore(requireContext());
        tvEmpty = view.findViewById(R.id.tvEmpty);
        tvDiscount = view.findViewById(R.id.tvDiscount);
        tvTotal = view.findViewById(R.id.tvTotal);
        btnPlaceOrder = view.findViewById(R.id.btnPlaceOrder);

        adapter = new CartAdapter((line, newQuantity) -> {
            db.setQuantity(line.itemId, newQuantity);
            loadCart();
        });
        RecyclerView rvCart = view.findViewById(R.id.rvCart);
        rvCart.setLayoutManager(new LinearLayoutManager(requireContext()));
        rvCart.setAdapter(adapter);

        btnPlaceOrder.setOnClickListener(v -> startOrder());
    }

    @Override
    public void onResume() {
        super.onResume();
        loadCart();
    }

    /** Called again by DashboardActivity after "Clear cart". */
    public void loadCart() {
        lines = db.getCart();
        adapter.setLines(lines);

        int subtotal = 0;
        for (CartLine line : lines) {
            subtotal += line.price * line.quantity;
        }
        int percent = offers.getPercent();
        int discount = subtotal * percent / 100;
        total = subtotal - discount;

        tvDiscount.setVisibility(discount > 0 ? View.VISIBLE : View.GONE);
        tvDiscount.setText(getString(R.string.cart_discount, percent, discount));
        tvTotal.setText(getString(R.string.cart_total, total));
        tvEmpty.setVisibility(lines.isEmpty() ? View.VISIBLE : View.GONE);
        btnPlaceOrder.setEnabled(!lines.isEmpty());
        ((CartHost) requireActivity()).onCartChanged();
    }

    /** Android 13 (API 33) and newer ask the user before showing notifications. */
    private void startOrder() {
        boolean mustAsk = Build.VERSION.SDK_INT >= 33 && ContextCompat.checkSelfPermission(
                requireContext(), NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED;
        if (mustAsk) {
            askNotifications.launch(NOTIFICATIONS);
        } else {
            confirmOrder();
        }
    }

    private void confirmOrder() {
        new AlertDialog.Builder(requireContext())
                .setTitle(R.string.place_order)
                .setMessage(getString(R.string.place_order_question, total))
                .setPositiveButton(R.string.place_order, (dialog, which) -> {
                    long orderId = db.placeOrder(lines, total);
                    NotificationHelper.show(requireContext(), (int) orderId,
                            getString(R.string.order_placed),
                            getString(R.string.order_placed_text, orderId, total));
                    NotificationHelper.scheduleOrderReady(requireContext(), orderId);
                    SyncManager.start(requireContext(), null);
                    offers.select(0); // an offer is used once
                    loadCart();
                    Toast.makeText(requireContext(), R.string.order_placed, Toast.LENGTH_SHORT).show();
                    ((DashboardActivity) requireActivity()).openTab(DashboardActivity.TAB_ORDERS);
                })
                .setNegativeButton(R.string.cancel, null)
                .show();
    }
}
