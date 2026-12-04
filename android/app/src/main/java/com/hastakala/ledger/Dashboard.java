package com.hastakala.ledger;

import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;

import com.github.mikephil.charting.charts.BarChart;
import com.github.mikephil.charting.charts.PieChart;
import com.github.mikephil.charting.components.XAxis;
import com.github.mikephil.charting.data.BarData;
import com.github.mikephil.charting.data.BarDataSet;
import com.github.mikephil.charting.data.BarEntry;
import com.github.mikephil.charting.data.PieData;
import com.github.mikephil.charting.data.PieDataSet;
import com.github.mikephil.charting.data.PieEntry;
import com.github.mikephil.charting.formatter.IndexAxisValueFormatter;
import com.github.mikephil.charting.formatter.ValueFormatter;
import com.hastakala.ledger.data.CategoryTotal;
import com.hastakala.ledger.data.Sale;
import com.hastakala.ledger.data.SalesReport;

import java.text.NumberFormat;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

final class Dashboard {
    private static final int WRAP = -2;
    private static final int MATCH = -1;
    private static final int[] COLORS = {
            Ui.GREEN, Ui.CLAY, 0xFFC69846, 0xFF779A88, 0xFF736B87, 0xFF8C7763
    };
    private final MainActivity a;
    private boolean monthly;

    Dashboard(MainActivity activity) { a = activity; }

    void save(Bundle state) { state.putBoolean("overview.monthly", monthly); }

    void restore(Bundle state) { monthly = state.getBoolean("overview.monthly", false); }

    void render() {
        LinearLayout page = a.page("Overview");
        LinearLayout toggle = new LinearLayout(a);
        addPeriodButton(toggle, "This week", false);
        toggle.addView(new View(a), a.dp(8), 1);
        addPeriodButton(toggle, "This month", true);
        page.addView(toggle, MATCH, WRAP);
        Ui.gap(page, 12);
        ZoneId zone = ZoneId.systemDefault();
        SalesPeriod period = new SalesPeriod(LocalDate.now(zone), zone, monthly);
        TextView loading = Ui.text(a, "Loading sales…", 14, Ui.MUTED);
        page.addView(loading);
        a.io(() -> a.dao().salesReport(period.startMillis(), period.endMillis()), report -> {
            page.removeView(loading);
            showReport(page, report, period);
        }, error -> {
            loading.setText("Sales could not be loaded.");
            Button retry = Ui.button(a, "Try again", false);
            retry.setOnClickListener(v -> render());
            page.addView(retry);
        });
    }

    private void addPeriodButton(LinearLayout toggle, String label, boolean month) {
        Button button = Ui.button(a, label, monthly == month);
        button.setSelected(monthly == month);
        button.setOnClickListener(v -> {
            if (monthly != month) {
                monthly = month;
                render();
            }
        });
        toggle.addView(button, new LinearLayout.LayoutParams(0, WRAP, 1));
    }

    private void showReport(LinearLayout page, SalesReport report, SalesPeriod period) {
        long[] byDate = new long[period.bucketCount()];
        long income = 0;
        long units = 0;
        for (Sale sale : report.sales) {
            byDate[period.bucketAt(sale.soldAt)] += sale.totalPaise;
            income += sale.totalPaise;
            units += sale.itemCount;
        }
        LinearLayout summary = Ui.card(a);
        summary.setBackground(Ui.round(a, Ui.GREEN, 14, 0));
        summary.addView(Ui.text(a, period.label(), 13, 0xFFDCE8DA));
        Ui.gap(summary, 18);
        summary.addView(Ui.text(a, "Sales income", 15, Ui.PAPER));
        Ui.gap(summary, 4);
        TextView amount = Ui.title(a, a.money(income), 36);
        amount.setTextColor(Ui.PAPER);
        summary.addView(amount);
        Ui.gap(summary, 16);
        View rule = new View(a);
        rule.setBackgroundColor(0x506A927F);
        summary.addView(rule, MATCH, a.dp(1));
        Ui.gap(summary, 12);
        summary.addView(Ui.text(a, report.sales.size() + (report.sales.size() == 1 ? " bill" : " bills")
                + "   ·   " + units + (units == 1 ? " item sold" : " items sold"), 14, Ui.PAPER));
        page.addView(summary);
        Ui.gap(page, 14);
        if (report.sales.isEmpty()) {
            LinearLayout empty = Ui.card(a);
            empty.addView(Ui.title(a, monthly ? "No sales this month" : "No sales this week", 23));
            Ui.gap(empty, 7);
            empty.addView(Ui.text(a, "Record a bill to see your sales trend and income by category.", 15, Ui.MUTED));
            Ui.gap(empty, 16);
            Button bill = Ui.button(a, "Create a bill", true);
            bill.setOnClickListener(v -> a.open("billing"));
            empty.addView(bill, WRAP, WRAP);
            page.addView(empty);
            return;
        }
        showTrend(page, period, byDate);
        Ui.gap(page, 14);
        showCategories(page, report.categories, income);
    }

    private void showTrend(LinearLayout page, SalesPeriod period, long[] byDate) {
        LinearLayout card = Ui.card(a);
        card.addView(Ui.title(a, "Sales trend", 23));
        Ui.gap(card, 4);
        card.addView(Ui.text(a, monthly ? "Income by date range (₹)" : "Daily income (₹)", 14, Ui.MUTED));
        Ui.gap(card, 12);
        ArrayList<BarEntry> entries = new ArrayList<>();
        String[] labels = new String[byDate.length];
        StringBuilder accessible = new StringBuilder("Sales trend.");
        for (int i = 0; i < byDate.length; i++) {
            entries.add(new BarEntry(i, byDate[i] / 100f));
            labels[i] = period.bucketLabel(i);
            accessible.append(' ').append(labels[i]).append(", ").append(a.money(byDate[i])).append('.');
        }
        BarDataSet set = new BarDataSet(entries, "Income");
        set.setColor(Ui.GREEN);
        set.setDrawValues(false);
        BarData data = new BarData(set);
        data.setBarWidth(0.58f);
        BarChart chart = new BarChart(a);
        chart.setTouchEnabled(false);
        chart.setContentDescription(accessible);
        chart.setFocusable(true);
        chart.getDescription().setEnabled(false);
        chart.getLegend().setEnabled(false);
        chart.getAxisRight().setEnabled(false);
        chart.getAxisLeft().setAxisMinimum(0f);
        chart.getAxisLeft().setGranularity(0.01f);
        chart.getAxisLeft().setLabelCount(4, false);
        chart.getAxisLeft().setGridColor(Ui.LINE);
        chart.getAxisLeft().setDrawAxisLine(false);
        chart.getAxisLeft().setTextColor(Ui.MUTED);
        chart.getAxisLeft().setValueFormatter(new ValueFormatter() {
            @Override public String getFormattedValue(float value) {
                return axisAmount(value);
            }
        });
        chart.getXAxis().setPosition(XAxis.XAxisPosition.BOTTOM);
        chart.getXAxis().setAxisMinimum(-0.5f);
        chart.getXAxis().setAxisMaximum(byDate.length - 0.5f);
        chart.getXAxis().setGranularity(1f);
        chart.getXAxis().setLabelCount(byDate.length, false);
        chart.getXAxis().setTextColor(Ui.MUTED);
        chart.getXAxis().setDrawGridLines(false);
        chart.getXAxis().setAxisLineColor(Ui.LINE);
        chart.getXAxis().setValueFormatter(new IndexAxisValueFormatter(labels));
        chart.setData(data);
        card.addView(chart, MATCH, a.dp(166));
        page.addView(card);
    }

    private static String axisAmount(float value) {
        NumberFormat format = NumberFormat.getNumberInstance(Locale.ENGLISH);
        format.setMaximumFractionDigits(2);
        if (value >= 10_000_000f) return format.format(value / 10_000_000f) + "Cr";
        if (value >= 100_000f) return format.format(value / 100_000f) + "L";
        if (value >= 1000f) return format.format(value / 1000f) + "k";
        return format.format(value);
    }

    private void showCategories(LinearLayout page, List<CategoryTotal> categories, long income) {
        LinearLayout card = Ui.card(a);
        card.addView(Ui.title(a, "Income by category", 23));
        Ui.gap(card, 8);
        if (income == 0) {
            card.addView(Ui.text(a, "Recorded bills total " + a.money(0) + ".", 14, Ui.MUTED));
            page.addView(card);
            return;
        }
        List<PieEntry> slices = new ArrayList<>();
        List<Long> values = new ArrayList<>();
        int named = categories.size() <= COLORS.length ? categories.size() : COLORS.length - 1;
        long remainder = income;
        for (int i = 0; i < named; i++) {
            CategoryTotal row = categories.get(i);
            slices.add(new PieEntry(row.totalPaise / 100f, row.category));
            values.add(row.totalPaise);
            remainder -= row.totalPaise;
        }
        if (named < categories.size()) {
            slices.add(new PieEntry(remainder / 100f, "Remaining categories (" + (categories.size() - named) + ")"));
            values.add(remainder);
        }
        PieDataSet set = new PieDataSet(slices, "Categories");
        set.setColors(COLORS);
        set.setDrawValues(false);
        set.setSliceSpace(2);
        set.setSelectionShift(0);
        PieChart pie = new PieChart(a);
        pie.setData(new PieData(set));
        pie.getDescription().setEnabled(false);
        pie.getLegend().setEnabled(false);
        pie.setDrawEntryLabels(false);
        pie.setCenterText("Income");
        pie.setCenterTextColor(Ui.GREEN);
        pie.setHoleRadius(69);
        pie.setTransparentCircleRadius(69);
        pie.setHoleColor(Ui.PAPER);
        pie.setTouchEnabled(false);
        pie.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        card.addView(pie, MATCH, a.dp(155));
        for (int i = 0; i < slices.size(); i++) {
            Ui.gap(card, 8);
            LinearLayout row = new LinearLayout(a);
            row.setGravity(Gravity.CENTER_VERTICAL);
            View swatch = new View(a);
            swatch.setBackground(Ui.round(a, COLORS[i], 3, 0));
            row.addView(swatch, a.dp(10), a.dp(10));
            TextView category = Ui.text(a, slices.get(i).getLabel(), 14, Ui.INK);
            category.setPadding(a.dp(8), 0, a.dp(8), 0);
            row.addView(category, new LinearLayout.LayoutParams(0, WRAP, 1));
            row.addView(Ui.text(a, a.money(values.get(i)), 14, Ui.INK));
            card.addView(row, MATCH, WRAP);
        }
        page.addView(card);
    }
}
