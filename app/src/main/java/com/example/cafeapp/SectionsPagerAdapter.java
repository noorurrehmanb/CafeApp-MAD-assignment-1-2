package com.example.cafeapp;

import androidx.annotation.NonNull;
import androidx.fragment.app.Fragment;
import androidx.fragment.app.FragmentActivity;
import androidx.viewpager2.adapter.FragmentStateAdapter;

/** Gives ViewPager2 the fragment for each tab. */
public class SectionsPagerAdapter extends FragmentStateAdapter {

    public SectionsPagerAdapter(@NonNull FragmentActivity activity) {
        super(activity);
    }

    @NonNull
    @Override
    public Fragment createFragment(int position) {
        switch (position) {
            case DashboardActivity.TAB_MENU: return MenuFragment.newInstance(false);
            case DashboardActivity.TAB_CART: return new CartFragment();
            case DashboardActivity.TAB_ORDERS: return new OrdersFragment();
            default: return new HomeFragment();
        }
    }

    @Override
    public int getItemCount() {
        return 4;
    }
}
