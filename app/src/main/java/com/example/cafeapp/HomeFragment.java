package com.example.cafeapp;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

/** Home tab: the Assignment 2 dashboard cards, now linked to working sections. */
public class HomeFragment extends Fragment {

    public HomeFragment() {
        super(R.layout.fragment_home);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        TextView tvWelcome = view.findViewById(R.id.tvWelcome);
        tvWelcome.setText(getString(R.string.dashboard_welcome,
                new AuthStore(requireContext()).getName()));

        // Cards that open a tab
        openTab(view, R.id.cardMenu, DashboardActivity.TAB_MENU);
        openTab(view, R.id.cardCart, DashboardActivity.TAB_CART);
        openTab(view, R.id.cardOrders, DashboardActivity.TAB_ORDERS);
        // Cards that open another screen
        openScreen(view, R.id.cardOffers, OffersActivity.class);
        openScreen(view, R.id.cardFavourites, FavouritesActivity.class);
        openScreen(view, R.id.cardProfile, ProfileActivity.class);
    }

    private void openTab(View root, int cardId, int tab) {
        root.findViewById(cardId).setOnClickListener(v ->
                ((DashboardActivity) requireActivity()).openTab(tab));
    }

    private void openScreen(View root, int cardId, Class<?> screen) {
        root.findViewById(cardId).setOnClickListener(v ->
                startActivity(new Intent(requireContext(), screen)));
    }
}
