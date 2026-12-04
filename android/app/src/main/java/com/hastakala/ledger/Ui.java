package com.hastakala.ledger;

import android.content.Context;
import android.content.res.ColorStateList;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.RippleDrawable;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;

final class Ui {
    static final int INK = 0xFF202D27;
    static final int GREEN = 0xFF214E40;
    static final int CREAM = 0xFFF8F5ED;
    static final int PAPER = 0xFFFFFDF7;
    static final int CLAY = 0xFF9D4D30;
    static final int MUTED = 0xFF5C685F;
    static final int LINE = 0xFFDADBD0;

    private Ui() { }

    static int dp(Context c, int value) {
        return Math.round(value * c.getResources().getDisplayMetrics().density);
    }

    static GradientDrawable round(Context c, int fill, int radiusDp, int strokeColor) {
        GradientDrawable shape = new GradientDrawable();
        shape.setColor(fill);
        shape.setCornerRadius(dp(c, radiusDp));
        if (strokeColor != 0) shape.setStroke(dp(c, 1), strokeColor);
        return shape;
    }

    static TextView text(Context c, String value, float sp, int color) {
        TextView view = new TextView(c);
        view.setText(value);
        view.setTextSize(sp);
        view.setTextColor(color);
        view.setIncludeFontPadding(false);
        return view;
    }

    static TextView title(Context c, String value, float sp) {
        TextView view = text(c, value, sp, INK);
        view.setTypeface(Typeface.SERIF);
        return view;
    }

    static Button button(Context c, String label, boolean primary) {
        Button button = new Button(c);
        button.setText(label);
        button.setAllCaps(false);
        button.setTextSize(15);
        button.setLetterSpacing(0f);
        button.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        int color = primary ? PAPER : GREEN;
        button.setTextColor(new ColorStateList(
                new int[][]{new int[]{-android.R.attr.state_enabled}, new int[0]},
                new int[]{primary ? 0xFFCBD4CF : MUTED, color}));
        button.setMinHeight(dp(c, 48));
        button.setMinimumHeight(dp(c, 48));
        button.setMinWidth(0);
        button.setMinimumWidth(0);
        button.setPadding(dp(c, 12), dp(c, 6), dp(c, 12), dp(c, 6));
        button.setGravity(Gravity.CENTER);
        button.setStateListAnimator(null);
        button.setBackground(new RippleDrawable(ColorStateList.valueOf(0x247F9A83),
                round(c, primary ? GREEN : PAPER, 9, primary ? 0 : LINE), null));
        return button;
    }

    static LinearLayout card(Context c) {
        LinearLayout box = new LinearLayout(c);
        box.setOrientation(LinearLayout.VERTICAL);
        int p = dp(c, 16);
        box.setPadding(p, p, p, p);
        box.setBackground(round(c, PAPER, 14, LINE));
        return box;
    }

    static void gap(LinearLayout parent, int size) {
        parent.addView(new View(parent.getContext()), 1, dp(parent.getContext(), size));
    }
}
