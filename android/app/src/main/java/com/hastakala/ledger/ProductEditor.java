package com.hastakala.ledger;

import android.app.AlertDialog;
import android.text.InputType;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import com.hastakala.ledger.data.Product;

import java.math.BigDecimal;

final class ProductEditor {
    private final MainActivity activity;
    private final Product original;
    private final Runnable saved;
    private final LinearLayout fields;

    ProductEditor(MainActivity activity, Product original, Runnable saved) {
        this.activity = activity;
        this.original = original;
        this.saved = saved;
        fields = new LinearLayout(activity);
        fields.setOrientation(LinearLayout.VERTICAL);
        int gutter = activity.dp(22);
        fields.setPadding(gutter, gutter / 2, gutter, gutter / 2);
    }

    void show() {
        EditText name = field("Product name", InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_CAP_SENTENCES,
                original == null ? "" : original.name);
        EditText category = field("Category", InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_CAP_SENTENCES,
                original == null ? "" : original.category);
        EditText price = field("Unit price in rupees", InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_FLAG_DECIMAL,
                original == null ? "" : BigDecimal.valueOf(original.pricePaise, 2).toPlainString());
        EditText stock = field("Stock quantity", InputType.TYPE_CLASS_NUMBER,
                original == null ? "" : Integer.toString(original.stock));
        ScrollView scroll = new ScrollView(activity);
        scroll.addView(fields);
        AlertDialog dialog = new AlertDialog.Builder(activity)
                .setTitle(original == null ? "Add product" : "Edit product")
                .setView(scroll).setNegativeButton("Cancel", null)
                .setPositiveButton("Save product", null).create();
        dialog.show();
        Button save = dialog.getButton(AlertDialog.BUTTON_POSITIVE);
        save.setOnClickListener(v -> {
            String productName = name.getText().toString().trim();
            String productCategory = category.getText().toString().trim();
            if (productName.isEmpty()) { invalid(name, "Enter a product name"); return; }
            if (productCategory.isEmpty()) { invalid(category, "Enter a category"); return; }
            final long pricePaise;
            try {
                pricePaise = new BigDecimal(price.getText().toString().trim()).movePointRight(2).longValueExact();
                if (pricePaise <= 0) throw new ArithmeticException();
            } catch (ArithmeticException | NumberFormatException invalidPrice) {
                invalid(price, "Enter a positive price with up to two decimal places"); return;
            }
            final int count;
            try {
                count = Integer.parseInt(stock.getText().toString().trim());
                if (count < 0) throw new NumberFormatException();
            } catch (NumberFormatException invalidStock) {
                invalid(stock, "Enter a whole number of units, zero or greater"); return;
            }
            save.setEnabled(false);
            activity.io(() -> {
                if (original == null) activity.dao().addProduct(productName, productCategory, pricePaise, count);
                else activity.dao().updateProduct(original, productName, productCategory, pricePaise, count);
                return true;
            }, ok -> { dialog.dismiss(); saved.run(); }, e -> {
                save.setEnabled(true);
                activity.showError(e);
            });
        });
    }

    private EditText field(String label, int type, String value) {
        TextView caption = Ui.text(activity, label, 13, Ui.MUTED);
        fields.addView(caption);
        EditText input = new EditText(activity);
        input.setId(View.generateViewId());
        caption.setLabelFor(input.getId());
        input.setContentDescription(label);
        input.setInputType(type);
        input.setSingleLine(true);
        input.setSelectAllOnFocus(true);
        input.setText(value);
        fields.addView(input, -1, -2);
        Ui.gap(fields, 8);
        return input;
    }

    private void invalid(EditText field, String reason) {
        field.requestFocus();
        field.setError(reason);
    }
}
