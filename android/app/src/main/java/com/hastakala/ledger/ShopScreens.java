package com.hastakala.ledger;

import android.app.AlertDialog;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;

import com.hastakala.ledger.data.Product;
import com.hastakala.ledger.data.Sale;
import com.hastakala.ledger.data.SaleLine;

import java.text.DateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

final class ShopScreens {
    private final MainActivity a;
    private final Map<Long, Integer> cart = new LinkedHashMap<>();
    private String requestId = UUID.randomUUID().toString();
    private boolean checkingOut;
    private long receiptId;

    ShopScreens(MainActivity a) { this.a = a; }

    void inventory() {
        LinearLayout page = a.page("Inventory");
        Button add = Ui.button(a, "Add product", true);
        add.setOnClickListener(v -> edit(page, null));
        page.addView(add, -1, -2);
        a.io(() -> a.dao().products(), products -> {
            if (!page.isAttachedToWindow()) return;
            if (products.isEmpty()) {
                empty(page, "Your first product", "Add a product with its selling price and available stock to start billing.");
                return;
            }
            section(page, products.size() + (products.size() == 1 ? " product" : " products"));
            for (Product p : products) {
                LinearLayout card = card(page);
                card.addView(Ui.text(a, p.category, 13, Ui.CLAY));
                Ui.gap(card, 4);
                card.addView(Ui.title(a, p.name, 23));
                Ui.gap(card, 9);
                card.addView(Ui.text(a, a.money(p.pricePaise) + " each   ·   " + stockLabel(p.stock), 15, Ui.INK));
                Ui.gap(card, 12);
                LinearLayout actions = row(card);
                action(actions, "Edit", "Edit " + p.name, false, () -> edit(page, p));
                space(actions);
                action(actions, "Remove", "Remove " + p.name, false, () ->
                        new AlertDialog.Builder(a).setTitle("Remove " + p.name + "?")
                            .setMessage("This removes the product from inventory. Existing receipts keep their item details.")
                            .setNegativeButton("Cancel", null).setPositiveButton("Remove", (d, which) ->
                                a.io(() -> { a.dao().deleteProduct(p); return true; }, result -> {
                                    if (page.isAttachedToWindow()) inventory();
                                })).show());
            }
        });
    }

    private void edit(LinearLayout page, Product product) {
        new ProductEditor(a, product, () -> { if (page.isAttachedToWindow()) inventory(); }).show();
    }

    void billing() {
        LinearLayout page = a.page("Billing");
        final String pending = requestId;
        // Rotation can interrupt the UI callback after the transaction commits.
        a.io(() -> a.dao().receiptForRequest(pending), previous -> {
            if (!page.isAttachedToWindow()) return;
            if (previous != null) {
                complete(previous.id);
                return;
            }
            a.io(() -> a.dao().products(), products -> {
                if (page.isAttachedToWindow()) renderBill(page, products);
            });
        });
    }

    private void renderBill(LinearLayout page, List<Product> products) {
        LinearLayout body = new LinearLayout(a);
        body.setOrientation(LinearLayout.VERTICAL);
        page.addView(body, -1, -2);
        Map<Long, Product> catalog = new LinkedHashMap<>();
        for (Product p : products) catalog.put(p.id, p);
        List<String> changes = new ArrayList<>();
        for (Long id : new ArrayList<>(cart.keySet())) {
            Product p = catalog.get(id);
            if (p == null || p.stock == 0) {
                cart.remove(id);
                changes.add(p == null ? "A removed product" : p.name);
            } else if (cart.get(id) > p.stock) {
                cart.put(id, p.stock);
                changes.add(p.name);
            }
        }
        if (!changes.isEmpty()) body.addView(Ui.text(a, "Stock changed. Review your bill: " +
                android.text.TextUtils.join(", ", changes) + ".", 14, Ui.CLAY));

        LinearLayout summary = card(body);
        summary.setBackground(Ui.round(a, Ui.GREEN, 14, 0));
        summary.addView(Ui.text(a, "CURRENT BILL", 12, 0xFFD6E3D4));
        Long total = total(catalog);
        TextView amount = Ui.title(a, total != null ? a.money(total) : "Total exceeds limit", 34);
        amount.setTextColor(Ui.PAPER);
        Ui.gap(summary, 6);
        summary.addView(amount);
        if (cart.isEmpty()) {
            Ui.gap(summary, 8);
            summary.addView(Ui.text(a, "Add products below to start a bill.", 15, Ui.PAPER));
        } else {
            for (Map.Entry<Long, Integer> entry : cart.entrySet()) {
                Product p = catalog.get(entry.getKey());
                int qty = entry.getValue();
                Ui.gap(summary, 6);
                String price = total != null ? "   ·   " + a.money(p.pricePaise * qty) : "";
                summary.addView(Ui.text(a, qty + " × " + p.name + price, 15, Ui.PAPER));
            }
            Ui.gap(summary, 12);
            Button charge = Ui.button(a, "Create receipt", false);
            charge.setEnabled(!checkingOut && total != null);
            charge.setOnClickListener(v -> checkout(page, charge, catalog));
            summary.addView(charge, -1, -2);
        }

        if (products.isEmpty()) {
            empty(body, "Add stock to start billing", "Create your first product in inventory.");
            Button go = Ui.button(a, "Open inventory", false);
            go.setOnClickListener(v -> a.open("inventory"));
            body.addView(go, -1, -2);
            return;
        }
        section(body, "Products");
        for (Product p : products) {
            LinearLayout tile = card(body);
            tile.addView(Ui.title(a, p.name, 21));
            Ui.gap(tile, 4);
            tile.addView(Ui.text(a, a.money(p.pricePaise) + " each   ·   " + stockLabel(p.stock), 14, Ui.MUTED));
            Ui.gap(tile, 9);
            LinearLayout controls = row(tile);
            int quantity = cart.getOrDefault(p.id, 0);
            Runnable refresh = () -> {
                page.removeView(body);
                renderBill(page, products);
            };
            Button minus = action(controls, "−", "Remove one " + p.name, false, () -> {
                if (checkingOut) return;
                if (quantity == 1) cart.remove(p.id); else cart.put(p.id, quantity - 1);
                refresh.run();
            });
            minus.setEnabled(!checkingOut && quantity > 0);
            TextView count = Ui.text(a, String.valueOf(quantity), 17, Ui.INK);
            count.setGravity(Gravity.CENTER);
            controls.addView(count, a.dp(52), -2);
            Button plus = action(controls, "+", "Add one " + p.name, false, () -> {
                if (checkingOut) return;
                cart.put(p.id, quantity + 1);
                refresh.run();
            });
            plus.setEnabled(!checkingOut && quantity < p.stock);
        }
    }

    private Long total(Map<Long, Product> catalog) {
        long result = 0;
        try {
            for (Map.Entry<Long, Integer> entry : cart.entrySet()) {
                long line = Math.multiplyExact(catalog.get(entry.getKey()).pricePaise, (long) entry.getValue());
                result = Math.addExact(result, line);
            }
        } catch (ArithmeticException overflow) { return null; }
        return result;
    }

    private void checkout(LinearLayout page, Button charge, Map<Long, Product> catalog) {
        if (checkingOut) return;
        checkingOut = true;
        charge.setEnabled(false);
        final Map<Long, Integer> quantities = new LinkedHashMap<>(cart);
        final Map<Long, Long> prices = new LinkedHashMap<>();
        for (Long id : quantities.keySet()) prices.put(id, catalog.get(id).pricePaise);
        final String key = requestId;
        a.io(() -> a.dao().checkoutAtPrices(key, quantities, prices, System.currentTimeMillis()), id -> {
            checkingOut = false;
            if (page.isAttachedToWindow()) complete(id);
            else { clearCart(); receiptId = id; }
        }, error -> {
            checkingOut = false;
            if (page.isAttachedToWindow()) billing();
            a.showError(error);
        });
    }

    private void complete(long id) {
        clearCart();
        receiptId = id;
        a.open("receipts");
    }

    private void clearCart() {
        cart.clear();
        requestId = UUID.randomUUID().toString();
    }

    void receipts() {
        if (receiptId > 0) {
            showReceipt(receiptId);
            return;
        }
        LinearLayout page = a.page("Receipts");
        a.io(() -> a.dao().receipts(), receipts -> {
            if (!page.isAttachedToWindow()) return;
            if (receipts.isEmpty()) {
                empty(page, "Your sales history", "Complete a bill to see its receipt here.");
                Button bill = Ui.button(a, "Open billing", true);
                bill.setOnClickListener(v -> a.open("billing"));
                page.addView(bill, -1, -2);
            }
            for (Sale sale : receipts) {
                LinearLayout tile = card(page);
                tile.addView(Ui.text(a, date(sale.soldAt), 13, Ui.MUTED));
                Ui.gap(tile, 5);
                tile.addView(Ui.title(a, "Receipt #" + sale.id, 22));
                Ui.gap(tile, 5);
                tile.addView(Ui.text(a, a.money(sale.totalPaise) + "   ·   " + units(sale.itemCount), 16, Ui.GREEN));
                tile.setFocusable(true);
                tile.setOnClickListener(v -> { receiptId = sale.id; showReceipt(sale.id); });
            }
        });
    }

    private void showReceipt(long id) {
        LinearLayout page = a.page("Receipt #" + id);
        Button back = Ui.button(a, "All receipts", false);
        back.setOnClickListener(v -> { resetReceipt(); receipts(); });
        page.addView(back, -1, -2);
        a.io(() -> a.dao().receipt(id), sale -> {
            if (!page.isAttachedToWindow()) return;
            if (sale == null) { resetReceipt(); receipts(); return; }
            LinearLayout detail = card(page);
            detail.addView(Ui.text(a, date(sale.soldAt), 15, Ui.MUTED));
            a.io(() -> a.dao().lines(id), lines -> {
                if (!detail.isAttachedToWindow()) return;
                for (SaleLine line : lines) {
                    Ui.gap(detail, 16);
                    detail.addView(Ui.title(a, line.productName, 22));
                    Ui.gap(detail, 4);
                    detail.addView(Ui.text(a, line.quantity + " × " + a.money(line.unitPricePaise)
                            + "   ·   " + a.money(line.lineTotalPaise), 15, Ui.INK));
                }
                section(detail, "Total");
                detail.addView(Ui.title(a, a.money(sale.totalPaise), 30));
            });
        });
    }

    boolean back() {
        if (receiptId == 0) return false;
        resetReceipt();
        receipts();
        return true;
    }

    void resetReceipt() { receiptId = 0; }

    void save(Bundle state) {
        state.putString("shop.request", requestId);
        state.putLong("shop.receipt", receiptId);
        Bundle lines = new Bundle();
        for (Map.Entry<Long, Integer> item : cart.entrySet()) lines.putInt(item.getKey().toString(), item.getValue());
        state.putBundle("shop.cart", lines);
    }

    void restore(Bundle state) {
        requestId = state.getString("shop.request", requestId);
        receiptId = state.getLong("shop.receipt");
        Bundle lines = state.getBundle("shop.cart");
        if (lines != null) for (String id : lines.keySet()) cart.put(Long.parseLong(id), lines.getInt(id));
    }

    private LinearLayout card(LinearLayout parent) {
        Ui.gap(parent, 9);
        LinearLayout card = Ui.card(a);
        parent.addView(card, -1, -2);
        return card;
    }

    private void empty(LinearLayout parent, String title, String help) {
        LinearLayout box = card(parent);
        box.addView(Ui.title(a, title, 23));
        Ui.gap(box, 8);
        box.addView(Ui.text(a, help, 15, Ui.MUTED));
        Ui.gap(parent, 10);
    }

    private void section(LinearLayout parent, String title) {
        Ui.gap(parent, 18);
        parent.addView(Ui.title(a, title, 23));
    }

    private LinearLayout row(LinearLayout parent) {
        LinearLayout row = new LinearLayout(a);
        row.setGravity(Gravity.CENTER_VERTICAL);
        parent.addView(row, -1, -2);
        return row;
    }

    private void space(LinearLayout row) { row.addView(new View(a), a.dp(8), 1); }

    private Button action(LinearLayout row, String text, String description, boolean primary, Runnable clicked) {
        Button button = Ui.button(a, text, primary);
        button.setContentDescription(description);
        button.setOnClickListener(v -> clicked.run());
        row.addView(button, new LinearLayout.LayoutParams(0, -2, 1));
        return button;
    }

    private String stockLabel(int stock) { return stock == 0 ? "Out of stock" : stock + " in stock"; }
    private String units(long count) { return count == 1 ? "1 item" : count + " items"; }
    private String date(long millis) {
        return DateFormat.getDateTimeInstance(DateFormat.MEDIUM, DateFormat.SHORT).format(new Date(millis));
    }
}
