package com.example.cafeapp;

import android.content.Intent;
import android.net.ConnectivityManager;
import android.net.Network;
import android.net.NetworkCapabilities;
import android.net.NetworkRequest;
import android.os.Bundle;
import android.view.Menu;
import android.view.MenuItem;
import android.view.View;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.OnBackPressedCallback;
import androidx.annotation.NonNull;
import androidx.appcompat.app.ActionBarDrawerToggle;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.SearchView;
import androidx.appcompat.widget.Toolbar;
import androidx.core.view.GravityCompat;
import androidx.drawerlayout.widget.DrawerLayout;
import androidx.fragment.app.Fragment;
import androidx.viewpager2.widget.ViewPager2;

import com.google.android.material.navigation.NavigationView;
import com.google.android.material.tabs.TabLayout;
import com.google.android.material.tabs.TabLayoutMediator;

/** Main screen: toolbar with options menu, navigation drawer and four tabs. */
public class DashboardActivity extends AppCompatActivity implements CartHost {
    public static final int TAB_HOME = 0;
    public static final int TAB_MENU = 1;
    public static final int TAB_CART = 2;
    public static final int TAB_ORDERS = 3;
    /** Intent extra: the tab to open, used by notifications. */
    public static final String EXTRA_TAB = "tab";

    private static final int[] TAB_TITLES = {R.string.tab_home, R.string.module_menu,
            R.string.tab_cart, R.string.tab_orders};
    private static final int[] DRAWER_IDS = {R.id.nav_home, R.id.nav_menu,
            R.id.nav_cart, R.id.nav_orders};

    private AuthStore store;
    private DrawerLayout drawerLayout;
    private NavigationView navigationView;
    private ViewPager2 viewPager;
    private TabLayout tabLayout;
    private MenuItem searchItem;
    private String search = "";
    private String sort = CafeDbHelper.SORT_CATEGORY;

    /** Uploads offline changes as soon as the phone is connected again. */
    private final ConnectivityManager.NetworkCallback networkCallback =
            new ConnectivityManager.NetworkCallback() {
                @Override
                public void onAvailable(@NonNull Network network) {
                    SyncManager.start(DashboardActivity.this, null);
                }
            };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        store = new AuthStore(this);
        if (!store.isLoggedIn()) {
            startActivity(new Intent(this, LoginActivity.class));
            finish();
            return;
        }
        setContentView(R.layout.activity_dashboard);
        Toolbar toolbar = findViewById(R.id.toolbar);
        setSupportActionBar(toolbar);

        setUpDrawer(toolbar);
        setUpTabs();
        setUpBackButton();
        if (savedInstanceState == null) openTabFrom(getIntent());
    }

    @Override
    protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        openTabFrom(intent);
    }

    private void openTabFrom(Intent intent) {
        openTab(intent.getIntExtra(EXTRA_TAB, TAB_HOME));
    }

    @Override
    protected void onStart() {
        super.onStart();
        connectivity().registerNetworkCallback(new NetworkRequest.Builder()
                .addCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET).build(), networkCallback);
    }

    @Override
    protected void onStop() {
        super.onStop();
        connectivity().unregisterNetworkCallback(networkCallback);
    }

    private ConnectivityManager connectivity() {
        return (ConnectivityManager) getSystemService(CONNECTIVITY_SERVICE);
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (tabLayout != null) onCartChanged();
    }

    // ---------- Tabs ----------

    private void setUpTabs() {
        viewPager = findViewById(R.id.viewPager);
        tabLayout = findViewById(R.id.tabLayout);
        viewPager.setAdapter(new SectionsPagerAdapter(this));
        new TabLayoutMediator(tabLayout, viewPager,
                (tab, position) -> tab.setText(TAB_TITLES[position])).attach();

        viewPager.registerOnPageChangeCallback(new ViewPager2.OnPageChangeCallback() {
            @Override
            public void onPageSelected(int position) {
                navigationView.setCheckedItem(DRAWER_IDS[position]);
                if (position != TAB_MENU && searchItem != null) {
                    searchItem.collapseActionView();
                }
            }
        });
    }

    public void openTab(int position) {
        viewPager.setCurrentItem(position);
    }

    /** Shows the number of cart items as a badge on the Cart tab. */
    @Override
    public void onCartChanged() {
        TabLayout.Tab cartTab = tabLayout.getTabAt(TAB_CART);
        if (cartTab == null) return;
        int count = CafeDbHelper.get(this).getCartCount();
        if (count == 0) {
            cartTab.removeBadge();
        } else {
            cartTab.getOrCreateBadge().setNumber(count);
        }
    }

    // ---------- Navigation drawer ----------

    private void setUpDrawer(Toolbar toolbar) {
        drawerLayout = findViewById(R.id.drawerLayout);
        navigationView = findViewById(R.id.navigationView);
        ActionBarDrawerToggle toggle = new ActionBarDrawerToggle(this, drawerLayout, toolbar,
                R.string.drawer_open, R.string.drawer_close);
        drawerLayout.addDrawerListener(toggle);
        toggle.syncState();

        View header = navigationView.getHeaderView(0);
        ((TextView) header.findViewById(R.id.tvDrawerName)).setText(store.getName());
        ((TextView) header.findViewById(R.id.tvDrawerEmail)).setText(store.getEmail());

        navigationView.setNavigationItemSelectedListener(this::onDrawerItemSelected);
    }

    private boolean onDrawerItemSelected(@NonNull MenuItem item) {
        drawerLayout.closeDrawer(GravityCompat.START);
        int id = item.getItemId();
        for (int tab = 0; tab < DRAWER_IDS.length; tab++) {
            if (DRAWER_IDS[tab] == id) {
                openTab(tab);
                return true; // highlight this drawer item
            }
        }
        if (id == R.id.nav_offers) {
            open(OffersActivity.class);
        } else if (id == R.id.nav_favourites) {
            open(FavouritesActivity.class);
        } else if (id == R.id.nav_sync) {
            open(CloudSyncActivity.class);
        } else if (id == R.id.nav_recipes) {
            open(RecipesActivity.class);
        } else if (id == R.id.nav_browser) {
            open(BrowserActivity.class);
        } else if (id == R.id.nav_map) {
            open(MapActivity.class);
        } else if (id == R.id.nav_scan) {
            open(ScanMenuActivity.class);
        } else if (id == R.id.nav_profile) {
            open(ProfileActivity.class);
        } else if (id == R.id.nav_logout) {
            store.logout(this);
        }
        return false;
    }

    private void open(Class<?> screen) {
        startActivity(new Intent(this, screen));
    }

    // ---------- Options menu ----------

    @Override
    public boolean onCreateOptionsMenu(Menu menu) {
        getMenuInflater().inflate(R.menu.options_dashboard, menu);
        searchItem = menu.findItem(R.id.action_search);
        searchItem.setOnActionExpandListener(new MenuItem.OnActionExpandListener() {
            @Override
            public boolean onMenuItemActionExpand(@NonNull MenuItem item) {
                openTab(TAB_MENU);
                return true;
            }

            @Override
            public boolean onMenuItemActionCollapse(@NonNull MenuItem item) {
                filterMenu("", sort);
                return true;
            }
        });
        SearchView searchView = (SearchView) searchItem.getActionView();
        searchView.setQueryHint(getString(R.string.search_hint));
        searchView.setOnQueryTextListener(new SearchView.OnQueryTextListener() {
            @Override
            public boolean onQueryTextSubmit(String query) {
                return false;
            }

            @Override
            public boolean onQueryTextChange(String text) {
                filterMenu(text, sort);
                return true;
            }
        });
        return true;
    }

    @Override
    public boolean onOptionsItemSelected(@NonNull MenuItem item) {
        int id = item.getItemId();
        if (id == R.id.sort_category) {
            sortMenu(item, CafeDbHelper.SORT_CATEGORY);
        } else if (id == R.id.sort_name) {
            sortMenu(item, CafeDbHelper.SORT_NAME);
        } else if (id == R.id.sort_price_low) {
            sortMenu(item, CafeDbHelper.SORT_PRICE_LOW);
        } else if (id == R.id.sort_price_high) {
            sortMenu(item, CafeDbHelper.SORT_PRICE_HIGH);
        } else if (id == R.id.action_add_item) {
            ItemFormDialog.show(this, null, () -> {
                Toast.makeText(this, R.string.item_saved, Toast.LENGTH_SHORT).show();
                openTab(TAB_MENU);
                filterMenu(search, sort); // reload the list
            });
        } else if (id == R.id.action_clear_cart) {
            clearCart();
        } else if (id == R.id.action_about) {
            new AlertDialog.Builder(this)
                    .setTitle(R.string.app_name)
                    .setMessage(R.string.about_text)
                    .setPositiveButton(R.string.close, null)
                    .show();
        } else if (id == R.id.action_logout) {
            store.logout(this);
        } else {
            return super.onOptionsItemSelected(item);
        }
        return true;
    }

    private void sortMenu(MenuItem item, String newSort) {
        item.setChecked(true);
        openTab(TAB_MENU);
        filterMenu(search, newSort);
    }

    /** Sends the search text and sort order to MenuFragment, which reloads its list. */
    private void filterMenu(String newSearch, String newSort) {
        search = newSearch;
        sort = newSort;
        Bundle result = new Bundle();
        result.putString(MenuFragment.KEY_SEARCH, search);
        result.putString(MenuFragment.KEY_SORT, sort);
        getSupportFragmentManager().setFragmentResult(MenuFragment.RESULT_FILTER, result);
    }

    private void clearCart() {
        CafeDbHelper.get(this).clearCart();
        onCartChanged();
        for (Fragment fragment : getSupportFragmentManager().getFragments()) {
            if (fragment instanceof CartFragment && fragment.isResumed()) {
                ((CartFragment) fragment).loadCart();
            }
        }
        Toast.makeText(this, R.string.cart_cleared, Toast.LENGTH_SHORT).show();
    }

    // ---------- Back button ----------

    /** Back closes the drawer or search first, then returns to Home, then exits. */
    private void setUpBackButton() {
        getOnBackPressedDispatcher().addCallback(this, new OnBackPressedCallback(true) {
            @Override
            public void handleOnBackPressed() {
                if (drawerLayout.isDrawerOpen(GravityCompat.START)) {
                    drawerLayout.closeDrawer(GravityCompat.START);
                } else if (searchItem != null && searchItem.isActionViewExpanded()) {
                    searchItem.collapseActionView();
                } else if (viewPager.getCurrentItem() != TAB_HOME) {
                    openTab(TAB_HOME);
                } else {
                    finish();
                }
            }
        });
    }
}
