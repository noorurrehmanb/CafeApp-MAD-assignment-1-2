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

/** Custom RecyclerView adapter for the cart, with quantity buttons. */
public class CartAdapter extends RecyclerView.Adapter<CartAdapter.LineHolder> {

    public interface Listener {
        void onQuantityChange(CartLine line, int newQuantity);
    }

    private final List<CartLine> lines = new ArrayList<>();
    private final Listener listener;

    public CartAdapter(Listener listener) {
        this.listener = listener;
    }

    public void setLines(List<CartLine> newLines) {
        lines.clear();
        lines.addAll(newLines);
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public LineHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        return new LineHolder(LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_cart, parent, false));
    }

    @Override
    public void onBindViewHolder(@NonNull LineHolder holder, int position) {
        CartLine line = lines.get(position);
        holder.ivIcon.setImageResource(CafeItem.iconFor(line.category));
        holder.tvName.setText(line.name);
        holder.tvPrice.setText(holder.itemView.getContext()
                .getString(R.string.price, line.price * line.quantity));
        holder.tvQuantity.setText(String.valueOf(line.quantity));
        holder.btnMinus.setOnClickListener(v -> listener.onQuantityChange(line, line.quantity - 1));
        holder.btnPlus.setOnClickListener(v -> listener.onQuantityChange(line, line.quantity + 1));
    }

    @Override
    public int getItemCount() {
        return lines.size();
    }

    static class LineHolder extends RecyclerView.ViewHolder {
        final ImageView ivIcon;
        final TextView tvName, tvPrice, tvQuantity;
        final ImageButton btnMinus, btnPlus;

        LineHolder(View view) {
            super(view);
            ivIcon = view.findViewById(R.id.ivIcon);
            tvName = view.findViewById(R.id.tvName);
            tvPrice = view.findViewById(R.id.tvPrice);
            tvQuantity = view.findViewById(R.id.tvQuantity);
            btnMinus = view.findViewById(R.id.btnMinus);
            btnPlus = view.findViewById(R.id.btnPlus);
        }
    }
}
