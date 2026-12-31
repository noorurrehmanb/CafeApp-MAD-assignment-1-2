package com.example.cafeapp;

import android.content.Intent;
import android.database.ContentObserver;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.ContextMenu;
import android.view.MenuItem;
import android.view.View;
import android.widget.PopupMenu;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import java.util.List;

/**
 * Shows menu items from the content provider in a RecyclerView.
 * Used by the Menu tab and, with favouritesOnly = true, by the Favourites screen.
 */
public class MenuFragment extends Fragment implements MenuAdapter.Listener {
    /** Keys used by DashboardActivity to send the search text and sort order. */
    public static final String RESULT_FILTER = "menu_filter";
    public static final String KEY_SEARCH = "search";
    public static final String KEY_SORT = "sort";
    private static final String ARG_FAVOURITES = "favourites_only";

    private MenuRepository repository;
    private MenuAdapter adapter;
    private TextView tvEmpty;
    private CafeItem selectedItem; // the item that was long-pressed
    private boolean favouritesOnly;
    private String search = "";
    private String sort = CafeDbHelper.SORT_CATEGORY;

    /** Called when the provider's data changes, for example after a cloud sync. */
    private final ContentObserver observer = new ContentObserver(new Handler(Looper.getMainLooper())) {
        @Override
        public void onChange(boolean selfChange) {
            loadItems();
        }
    };

    public MenuFragment() {
        super(R.layout.fragment_menu);
    }

    public static MenuFragment newInstance(boolean favouritesOnly) {
        Bundle args = new Bundle();
        args.putBoolean(ARG_FAVOURITES, favouritesOnly);
        MenuFragment fragment = new MenuFragment();
        fragment.setArguments(args);
        return fragment;
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        favouritesOnly = requireArguments().getBoolean(ARG_FAVOURITES);
        repository = new MenuRepository(requireContext());
        tvEmpty = view.findViewById(R.id.tvEmpty);
        tvEmpty.setText(favouritesOnly ? R.string.empty_favourites : R.string.empty_menu);

        // Connect the adapter to the RecyclerView
        adapter = new MenuAdapter(this);
        RecyclerView rvMenu = view.findViewById(R.id.rvMenu);
        rvMenu.setLayoutManager(new LinearLayoutManager(requireContext()));
        rvMenu.setAdapter(adapter);
        registerForContextMenu(rvMenu);

        getParentFragmentManager().setFragmentResultListener(RESULT_FILTER,
                getViewLifecycleOwner(), (key, result) -> {
                    search = result.getString(KEY_SEARCH, "");
                    sort = result.getString(KEY_SORT, CafeDbHelper.SORT_CATEGORY);
                    loadItems();
                });
    }

    @Override
    public void onStart() {
        super.onStart();
        requireContext().getContentResolver()
                .registerContentObserver(CafeProvider.MENU_URI, true, observer);
        loadItems();
    }

    @Override
    public void onStop() {
        super.onStop();
        requireContext().getContentResolver().unregisterContentObserver(observer);
    }

    /** Reads the items and gives them to the adapter. */
    private void loadItems() {
        List<CafeItem> items = repository.getItems(search, sort, favouritesOnly);
        adapter.setItems(items);
        tvEmpty.setVisibility(items.isEmpty() ? View.VISIBLE : View.GONE);
    }

    // ---------- Tap: details ----------

    @Override
    public void onItemClick(CafeItem item) {
        new AlertDialog.Builder(requireContext())
                .setTitle(item.name)
                .setMessage(getString(R.string.item_details,
                        item.description, item.category, item.price))
                .setPositiveButton(R.string.add_to_cart, (dialog, which) -> addToCart(item))
                .setNegativeButton(R.string.close, null)
                .show();
    }

    // ---------- Popup menu: three-dot button of an item ----------

    @Override
    public void onMoreClick(View anchor, CafeItem item) {
        PopupMenu popup = new PopupMenu(requireContext(), anchor);
        popup.inflate(R.menu.popup_item);
        popup.getMenu().findItem(R.id.popup_favourite).setTitle(
                item.favourite ? R.string.remove_favourite : R.string.add_favourite);
        popup.setOnMenuItemClickListener(choice -> {
            int id = choice.getItemId();
            if (id == R.id.popup_add_cart) {
                addToCart(item);
            } else if (id == R.id.popup_favourite) {
                repository.setFavourite(item.id, !item.favourite);
            } else if (id == R.id.popup_share) {
                shareItem(item);
            } else {
                return false;
            }
            return true;
        });
        popup.show();
    }

    // ---------- Context menu: long press on an item ----------

    @Override
    public void onItemLongClick(CafeItem item) {
        selectedItem = item;
    }

    @Override
    public void onCreateContextMenu(@NonNull ContextMenu menu, @NonNull View v,
                                    @Nullable ContextMenu.ContextMenuInfo menuInfo) {
        super.onCreateContextMenu(menu, v, menuInfo);
        if (selectedItem == null) return;
        requireActivity().getMenuInflater().inflate(R.menu.context_item, menu);
        menu.setHeaderTitle(selectedItem.name);
    }

    @Override
    public boolean onContextItemSelected(@NonNull MenuItem choice) {
        if (selectedItem == null) return super.onContextItemSelected(choice);
        if (choice.getItemId() == R.id.context_edit) {
            ItemFormDialog.show(requireContext(), selectedItem,
                    () -> toast(getString(R.string.item_saved)));
            return true;
        } else if (choice.getItemId() == R.id.context_delete) {
            confirmDelete(selectedItem);
            return true;
        }
        return super.onContextItemSelected(choice);
    }

    private void confirmDelete(CafeItem item) {
        new AlertDialog.Builder(requireContext())
                .setTitle(R.string.delete)
                .setMessage(getString(R.string.delete_question, item.name))
                .setPositiveButton(R.string.delete, (dialog, which) -> {
                    repository.delete(item.id);
                    notifyCartChanged();
                })
                .setNegativeButton(R.string.cancel, null)
                .show();
    }

    // ---------- Helpers ----------

    private void addToCart(CafeItem item) {
        CafeDbHelper.get(requireContext()).addToCart(item.id);
        notifyCartChanged();
        toast(getString(R.string.added_to_cart, item.name));
    }

    private void shareItem(CafeItem item) {
        Intent intent = new Intent(Intent.ACTION_SEND); // implicit intent
        intent.setType("text/plain");
        intent.putExtra(Intent.EXTRA_TEXT, getString(R.string.share_text, item.name, item.price));
        startActivity(Intent.createChooser(intent, getString(R.string.share)));
    }

    private void notifyCartChanged() {
        if (requireActivity() instanceof CartHost) {
            ((CartHost) requireActivity()).onCartChanged();
        }
    }

    private void toast(String message) {
        Toast.makeText(requireContext(), message, Toast.LENGTH_SHORT).show();
    }
}
