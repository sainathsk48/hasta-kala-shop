package com.hastakala.ledger;

import android.app.AlertDialog;
import android.content.res.ColorStateList;
import android.graphics.Typeface;
import android.graphics.drawable.RippleDrawable;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import androidx.activity.ComponentActivity;
import androidx.activity.OnBackPressedCallback;

import com.hastakala.ledger.data.ShopDao;
import com.hastakala.ledger.data.ShopDatabase;

import java.math.BigDecimal;
import java.text.NumberFormat;
import java.util.Locale;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.function.Consumer;

public final class MainActivity extends ComponentActivity {
    private static final int MATCH = -1;
    private static final int WRAP = -2;
    private static final String[] SCREENS = {"dashboard", "inventory", "billing", "receipts"};
    private static final String[] LABELS = {"Overview", "Inventory", "Billing", "Receipts"};
    private static final int[] ICONS = {R.drawable.ic_overview, R.drawable.ic_inventory,
            R.drawable.ic_billing, R.drawable.ic_receipts};
    private static final ExecutorService DATABASE_THREAD = Executors.newSingleThreadExecutor();

    private final NumberFormat currency = NumberFormat.getCurrencyInstance(Locale.forLanguageTag("en-IN"));
    private Dashboard dashboard;
    private ShopScreens shop;
    private LinearLayout nav;
    private FrameLayout content;
    private String screen;
    private final OnBackPressedCallback shopBack = new OnBackPressedCallback(false) {
        @Override public void handleOnBackPressed() { goBackInShop(); }
    };

    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        getOnBackPressedDispatcher().addCallback(this, shopBack);
        getWindow().getDecorView().setSystemUiVisibility(
                View.SYSTEM_UI_FLAG_LAYOUT_STABLE | View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN |
                View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION | View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR |
                View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR);
        getWindow().setStatusBarColor(android.graphics.Color.TRANSPARENT);
        getWindow().setNavigationBarColor(android.graphics.Color.TRANSPARENT);
        LinearLayout root = vertical();
        root.setBackgroundColor(Ui.CREAM);
        root.setOnApplyWindowInsetsListener((view, insets) -> {
            view.setPadding(insets.getSystemWindowInsetLeft(), insets.getSystemWindowInsetTop(),
                    insets.getSystemWindowInsetRight(), insets.getSystemWindowInsetBottom());
            return insets.consumeSystemWindowInsets();
        });
        setContentView(root);

        LinearLayout header = new LinearLayout(this);
        header.setPadding(dp(22), dp(10), dp(22), dp(10));
        header.setGravity(Gravity.CENTER_VERTICAL);
        ImageView mark = new ImageView(this);
        mark.setImageResource(R.drawable.ic_hasta);
        mark.setBackground(Ui.round(this, Ui.GREEN, 7, 0));
        mark.setClipToOutline(true);
        header.addView(mark, dp(32), dp(32));
        TextView name = Ui.title(this, "Hasta Kala", 23);
        name.setPadding(dp(10), 0, 0, 0);
        header.addView(name);
        root.addView(header, MATCH, WRAP);
        rule(root);
        content = new FrameLayout(this);
        root.addView(content, new LinearLayout.LayoutParams(MATCH, 0, 1));
        rule(root);
        nav = new LinearLayout(this);
        nav.setPadding(dp(4), dp(4), dp(4), dp(4));
        root.addView(nav, MATCH, WRAP);
        shop = new ShopScreens(this);
        dashboard = new Dashboard(this);
        if (state != null) {
            shop.restore(state);
            dashboard.restore(state);
        }
        open(state == null ? "dashboard" : state.getString("screen", "dashboard"));
    }

    private LinearLayout vertical() {
        LinearLayout layout = new LinearLayout(this);
        layout.setOrientation(LinearLayout.VERTICAL);
        return layout;
    }

    private void rule(LinearLayout parent) {
        View line = new View(this);
        line.setBackgroundColor(Ui.LINE);
        parent.addView(line, MATCH, dp(1));
    }

    LinearLayout page(String heading) {
        content.removeAllViews();
        ScrollView scroll = new ScrollView(this) {
            @Override protected void onMeasure(int widthSpec, int heightSpec) {
                int width = Math.min(MeasureSpec.getSize(widthSpec), dp(720));
                super.onMeasure(MeasureSpec.makeMeasureSpec(width, MeasureSpec.EXACTLY), heightSpec);
            }
        };
        scroll.setFillViewport(true);
        scroll.setVerticalScrollBarEnabled(false);
        content.addView(scroll, new FrameLayout.LayoutParams(MATCH, MATCH, Gravity.CENTER_HORIZONTAL));
        LinearLayout page = vertical();
        scroll.addView(page, MATCH, WRAP);
        page.setPadding(dp(18), dp(18), dp(18), dp(24));
        TextView title = Ui.title(this, heading, 36);
        if (android.os.Build.VERSION.SDK_INT >= 28) title.setAccessibilityHeading(true);
        page.addView(title, MATCH, WRAP);
        Ui.gap(page, 14);
        return page;
    }

    void open(String destination) {
        screen = destination;
        switch (destination) {
            case "inventory": shop.inventory(); break;
            case "billing": shop.billing(); break;
            case "receipts": shop.receipts(); break;
            default:
                screen = "dashboard";
                dashboard.render();
        }
        renderNavigation();
        shopBack.setEnabled(!"dashboard".equals(screen));
    }

    private void renderNavigation() {
        nav.removeAllViews();
        for (int i = 0; i < SCREENS.length; i++) {
            String destination = SCREENS[i];
            boolean selected = destination.equals(screen);
            LinearLayout item = vertical();
            item.setGravity(Gravity.CENTER);
            item.setMinimumHeight(dp(52));
            item.setFocusable(true);
            item.setSelected(selected);
            item.setContentDescription(LABELS[i]);
            item.setBackground(new RippleDrawable(ColorStateList.valueOf(0x22677565),
                    Ui.round(this, selected ? 0xFFE5EBDF : Ui.CREAM, 10, 0), null));
            item.setOnClickListener(v -> {
                if ("receipts".equals(destination)) shop.resetReceipt();
                open(destination);
            });
            ImageView icon = new ImageView(this);
            icon.setImageResource(ICONS[i]);
            icon.setColorFilter(selected ? Ui.GREEN : Ui.MUTED);
            item.addView(icon, dp(20), dp(20));
            Ui.gap(item, 3);
            TextView label = Ui.text(this, LABELS[i], 12, selected ? Ui.GREEN : Ui.MUTED);
            label.setTypeface(Typeface.create(selected ? "sans-serif-medium" : "sans-serif", Typeface.NORMAL));
            label.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
            item.addView(label, WRAP, WRAP);
            nav.addView(item, new LinearLayout.LayoutParams(0, WRAP, 1));
        }
    }

    ShopDao dao() { return ShopDatabase.get(getApplicationContext()).dao(); }

    <T> void io(Callable<T> task, Consumer<T> success) {
        io(task, success, this::showError);
    }

    <T> void io(Callable<T> task, Consumer<T> success, Consumer<Exception> failure) {
        DATABASE_THREAD.execute(() -> {
            try {
                T result = task.call();
                runOnUiThread(() -> { if (canUpdate()) success.accept(result); });
            } catch (Exception error) {
                runOnUiThread(() -> { if (canUpdate()) failure.accept(error); });
            }
        });
    }

    void showError(Exception error) {
        String message = error instanceof IllegalArgumentException || error instanceof IllegalStateException
                ? error.getMessage() : "The shop database could not complete this action. Please try again.";
        new AlertDialog.Builder(this).setTitle("Couldn’t complete action")
                .setMessage(message).setPositiveButton("OK", null).show();
    }

    private boolean canUpdate() { return !isFinishing() && !isDestroyed(); }

    String money(long paise) {
        return currency.format(BigDecimal.valueOf(paise, 2));
    }

    int dp(int size) { return Ui.dp(this, size); }

    @Override protected void onSaveInstanceState(Bundle state) {
        super.onSaveInstanceState(state);
        state.putString("screen", screen);
        shop.save(state);
        dashboard.save(state);
    }

    private void goBackInShop() {
        if ("receipts".equals(screen) && shop.back()) return;
        open("dashboard");
    }
}
