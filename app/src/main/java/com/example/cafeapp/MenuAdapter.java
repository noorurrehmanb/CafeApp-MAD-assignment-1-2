package com.example.cafeapp;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import java.util.ArrayList;
import java.util.List;

/** Custom RecyclerView adapter: binds each CafeItem to item_menu.xml. */
public class MenuAdapter extends RecyclerView.Adapter<MenuAdapter.ItemHolder> {

    /** Lets the fragment decide what happens on each action. */
    public interface Listener {
        void onItemClick(CafeItem item);
        void onItemLongClick(CafeItem item);
        void onMoreClick(View anchor, CafeItem item);
    }

    private final List<CafeItem> items = new ArrayList<>();
    private final Listener listener;

    public MenuAdapter(Listener listener) {
        this.listener = listener;
    }

    public void setItems(List<CafeItem> newItems) {
        items.clear();
        items.addAll(newItems);
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public ItemHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_menu, parent, false);
        return new ItemHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ItemHolder holder, int position) {
        CafeItem item = items.get(position);
        holder.ivIcon.setImageResource(CafeItem.iconFor(item.category));
        holder.tvName.setText(item.name);
        holder.tvCategory.setText(item.category);
        holder.tvPrice.setText(holder.itemView.getContext().getString(R.string.price, item.price));
        holder.ivFavourite.setVisibility(item.favourite ? View.VISIBLE : View.GONE);

        holder.itemView.setOnClickListener(v -> listener.onItemClick(item));
        holder.btnMore.setOnClickListener(v -> listener.onMoreClick(v, item));
        // Returning false lets Android continue and open the context menu.
        holder.itemView.setOnLongClickListener(v -> {
            listener.onItemLongClick(item);
            return false;
        });
    }

    @Override
    public int getItemCount() {
        return items.size();
    }

    static class ItemHolder extends RecyclerView.ViewHolder {
        final ImageView ivIcon, ivFavourite;
        final TextView tvName, tvCategory, tvPrice;
        final ImageButton btnMore;

        ItemHolder(View view) {
            super(view);
            ivIcon = view.findViewById(R.id.ivIcon);
            ivFavourite = view.findViewById(R.id.ivFavourite);
            tvName = view.findViewById(R.id.tvName);
            tvCategory = view.findViewById(R.id.tvCategory);
            tvPrice = view.findViewById(R.id.tvPrice);
            btnMore = view.findViewById(R.id.btnMore);
        }
    }
}
