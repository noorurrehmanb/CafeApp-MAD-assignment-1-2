package com.example.cafeapp;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.Spinner;

import androidx.appcompat.app.AlertDialog;

import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;

/** Dialog used to add a new menu item or edit an existing one. */
public final class ItemFormDialog {
    private ItemFormDialog() { }

    /** Pass null, or an item without an id to prefill the form, to add a new item. */
    public static void show(Context context, CafeItem existing, Runnable onSaved) {
        View form = LayoutInflater.from(context).inflate(R.layout.dialog_item_form, null);
        TextInputLayout tilName = form.findViewById(R.id.tilItemName);
        TextInputLayout tilPrice = form.findViewById(R.id.tilItemPrice);
        TextInputEditText etName = form.findViewById(R.id.etItemName);
        TextInputEditText etPrice = form.findViewById(R.id.etItemPrice);
        TextInputEditText etDescription = form.findViewById(R.id.etItemDescription);
        Spinner spCategory = form.findViewById(R.id.spCategory);

        // Default adapter filled from the string-array in strings.xml
        ArrayAdapter<CharSequence> categories = ArrayAdapter.createFromResource(context,
                R.array.categories, android.R.layout.simple_spinner_item);
        categories.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spCategory.setAdapter(categories);

        if (existing != null) {
            etName.setText(existing.name);
            if (existing.price > 0) etPrice.setText(String.valueOf(existing.price));
            etDescription.setText(existing.description);
            spCategory.setSelection(Math.max(0, categories.getPosition(existing.category)));
        }

        AlertDialog dialog = new AlertDialog.Builder(context)
                .setTitle(existing == null || existing.id == 0 ? R.string.add_item : R.string.edit_item)
                .setView(form)
                .setPositiveButton(R.string.save, null)
                .setNegativeButton(R.string.cancel, null)
                .create();
        dialog.show();

        // Set after show() so the dialog stays open when validation fails
        dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v -> {
            String name = Validators.text(etName);
            int price = Validators.positiveInt(etPrice);
            tilName.setError(name.isEmpty() ? context.getString(R.string.error_required) : null);
            tilPrice.setError(price <= 0 ? context.getString(R.string.error_invalid_price) : null);
            if (name.isEmpty() || price <= 0) return;

            CafeItem item = existing == null ? new CafeItem() : existing;
            item.name = name;
            item.price = price;
            item.category = spCategory.getSelectedItem().toString();
            item.description = Validators.text(etDescription);
            new MenuRepository(context).save(item);
            dialog.dismiss();
            onSaved.run();
        });
    }
}
