package com.example.qlct;

import android.content.Intent;
import android.database.Cursor;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;

import com.github.mikephil.charting.charts.PieChart;
import com.github.mikephil.charting.data.PieData;
import com.github.mikephil.charting.data.PieDataSet;
import com.github.mikephil.charting.data.PieEntry;
import com.google.android.material.button.MaterialButtonToggleGroup;

import java.text.NumberFormat;
import java.util.ArrayList;
import java.util.List;

public class HomeFragment extends Fragment {
    private static final String STATE_CHART_FILTER = "chartFilter";
    private static final String STATE_REPORT_MONTH = "reportMonth";
    private static final int[] CHART_COLORS = {
            R.color.ql_chart_teal, R.color.ql_chart_blue, R.color.ql_chart_gold,
            R.color.ql_chart_violet, R.color.ql_chart_rose, R.color.ql_chart_slate
    };

    private final List<CategoryAmount> monthlyIncome = new ArrayList<>();
    private final List<CategoryAmount> monthlyExpenses = new ArrayList<>();
    private TextView tvTotalBalance, tvIncome, tvExpense, chartEmptyText, monthLabel, monthlyNet;
    private LinearLayout chartBreakdown;
    private View chartEmpty, undatedNotice;
    private PieChart pieChart;
    private MaterialButtonToggleGroup chartFilter;
    private FinanceStore store;
    private TextView monthlyComparison, budgetNotice, dailyLimitNotice;
    private String selectedMonth;

    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
            @Nullable Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_home, container, false);
        store = AppUi.finance(requireContext());

        tvTotalBalance = view.findViewById(R.id.tvTotalBalance);
        tvIncome = view.findViewById(R.id.tvIncome);
        tvExpense = view.findViewById(R.id.tvExpense);
        monthLabel = view.findViewById(R.id.reportMonth);
        monthlyNet = view.findViewById(R.id.monthlyNet);
        undatedNotice = view.findViewById(R.id.reportUndatedNotice);
        monthlyComparison = view.findViewById(R.id.monthlyComparison);
        budgetNotice = view.findViewById(R.id.monthlyBudgetNotice);
        budgetNotice.setOnClickListener(button -> FinanceToolsActivity.openBudgets(requireContext(), selectedMonth));
        dailyLimitNotice = view.findViewById(R.id.dailyLimitNotice);
        dailyLimitNotice.setOnClickListener(button -> FinanceToolsActivity.openBudgets(requireContext(),
                TransactionDates.monthStart(TransactionDates.today())));
        view.findViewById(R.id.financeTools).setOnClickListener(button -> FinanceToolsActivity.open(requireContext()));
        pieChart = view.findViewById(R.id.pieChart);
        chartBreakdown = view.findViewById(R.id.chartBreakdown);
        chartEmpty = view.findViewById(R.id.chartEmpty);
        chartEmptyText = view.findViewById(R.id.chartEmptyText);
        chartFilter = view.findViewById(R.id.toggleGroup);
        String currentMonth = TransactionDates.monthStart(TransactionDates.today());
        selectedMonth = savedInstanceState == null ? currentMonth
                : savedInstanceState.getString(STATE_REPORT_MONTH, currentMonth);
        if (savedInstanceState != null) {
            chartFilter.check(savedInstanceState.getInt(STATE_CHART_FILTER, R.id.btnShowExpense));
        }

        view.findViewById(R.id.fabAdd).setOnClickListener(button ->
                startActivity(new Intent(requireContext(), ThemGiaoDichActivity.class)));
        view.findViewById(R.id.previousReportMonth).setOnClickListener(button -> changeMonth(-1));
        view.findViewById(R.id.nextReportMonth).setOnClickListener(button -> changeMonth(1));
        chartFilter.addOnButtonCheckedListener((group, checkedId, isChecked) -> {
            if (isChecked) {
                updateChart(checkedId == R.id.btnShowIncome);
            }
        });

        pieChart.getDescription().setEnabled(false);
        pieChart.getLegend().setEnabled(false);
        pieChart.setDrawEntryLabels(false);
        pieChart.setTouchEnabled(false);
        pieChart.setHoleRadius(66f);
        pieChart.setTransparentCircleRadius(66f);
        pieChart.setHoleColor(color(R.color.ql_surface));
        pieChart.setCenterTextColor(color(R.color.ql_text));
        pieChart.setCenterTextSize(14f);
        return view;
    }

    @Override
    public void onResume() {
        super.onResume();
        double balance = store.balance();
        tvTotalBalance.setText(AppUi.money(balance));
        tvTotalBalance.setTextColor(color(balance < 0 ? R.color.ql_hero_negative : R.color.ql_hero_text));
        undatedNotice.setVisibility(store.undatedCount() > 0 ? View.VISIBLE : View.GONE);
        FinanceStore.DailySpending today = store.dailySpending(TransactionDates.today());
        dailyLimitNotice.setVisibility(today == null ? View.GONE : View.VISIBLE);
        if (today != null) {
            dailyLimitNotice.setText(getString(R.string.ql_daily_home, AppUi.money(today.spent),
                    AppUi.money(today.limit), AppUi.money(today.remaining())));
            dailyLimitNotice.setTextColor(color(today.spent >= today.limit ? R.color.ql_expense : R.color.ql_text));
        }
        refreshMonthlyReport();
    }

    @Override
    public void onSaveInstanceState(@NonNull Bundle outState) {
        super.onSaveInstanceState(outState);
        outState.putInt(STATE_CHART_FILTER, chartFilter.getCheckedButtonId());
        outState.putString(STATE_REPORT_MONTH, selectedMonth);
    }

    private void changeMonth(int offset) {
        selectedMonth = TransactionDates.offsetMonth(selectedMonth, offset);
        refreshMonthlyReport();
    }

    private void refreshMonthlyReport() {
        monthLabel.setText(getString(R.string.ql_month_label, selectedMonth.substring(5, 7),
                selectedMonth.substring(0, 4)));
        monthlyIncome.clear();
        monthlyExpenses.clear();
        double income = 0;
        double expense = 0;
        String nextMonth = TransactionDates.offsetMonth(selectedMonth, 1);
        try (Cursor cursor = store.monthlyCategories(selectedMonth, nextMonth)) {
            while (cursor.moveToNext()) {
                double amount = cursor.getDouble(2);
                if (!Double.isFinite(amount)) {
                    continue;
                }
                boolean isIncome = cursor.getInt(0) == 1;
                if (isIncome) {
                    income += amount;
                } else {
                    expense += amount;
                }
                if (amount > 0) {
                    String category = cursor.isNull(1) ? getString(R.string.ql_category_unknown) : cursor.getString(1);
                    (isIncome ? monthlyIncome : monthlyExpenses).add(new CategoryAmount(category, amount));
                }
            }
        }
        tvIncome.setText(AppUi.money(income));
        tvExpense.setText(AppUi.money(expense));
        double net = income - expense;
        monthlyNet.setText(AppUi.money(net));
        monthlyNet.setTextColor(color(net < 0 ? R.color.ql_expense : R.color.ql_text));
        double[] previous = store.monthlyTotals(TransactionDates.offsetMonth(selectedMonth, -1));
        monthlyComparison.setText(getString(R.string.ql_monthly_comparison,
                AppUi.money(previous[1]), AppUi.money(previous[0])));
        int alerts = store.budgetAlertCount(selectedMonth);
        budgetNotice.setVisibility(alerts > 0 ? View.VISIBLE : View.GONE);
        budgetNotice.setText(getResources().getQuantityString(R.plurals.ql_budget_alert, alerts, alerts));
        updateChart(chartFilter.getCheckedButtonId() == R.id.btnShowIncome);
    }

    private void updateChart(boolean showIncome) {
        List<CategoryAmount> categories = showIncome ? monthlyIncome : monthlyExpenses;

        chartBreakdown.removeAllViews();
        boolean hasData = !categories.isEmpty();
        chartEmpty.setVisibility(hasData ? View.GONE : View.VISIBLE);
        pieChart.setVisibility(hasData ? View.VISIBLE : View.GONE);
        if (!hasData) {
            pieChart.clear();
            chartEmptyText.setText(showIncome ? R.string.ql_chart_empty_income : R.string.ql_chart_empty_expense);
            return;
        }

        double total = 0;
        for (CategoryAmount item : categories) {
            total += item.amount;
        }
        List<PieEntry> entries = new ArrayList<>();
        List<Integer> colors = new ArrayList<>();
        NumberFormat percentage = NumberFormat.getPercentInstance(AppUi.VIETNAMESE);
        percentage.setMaximumFractionDigits(1);
        LayoutInflater inflater = getLayoutInflater();
        for (int index = 0; index < categories.size(); index++) {
            CategoryAmount item = categories.get(index);
            double share = item.amount / total;
            entries.add(new PieEntry((float) share, item.name));
            int swatchColor = color(CHART_COLORS[index % CHART_COLORS.length]);
            colors.add(swatchColor);

            View row = inflater.inflate(R.layout.ql_chart_row, chartBreakdown, false);
            row.findViewById(R.id.chartSwatch).setBackgroundColor(swatchColor);
            TextView category = row.findViewById(R.id.chartCategory);
            TextView value = row.findViewById(R.id.chartValue);
            category.setText(item.name);
            value.setText(getString(R.string.ql_chart_value,
                    AppUi.money(item.amount), percentage.format(share)));
            chartBreakdown.addView(row);
        }

        PieDataSet dataSet = new PieDataSet(entries, "");
        dataSet.setColors(colors);
        dataSet.setSliceSpace(2f);
        dataSet.setSelectionShift(0f);
        dataSet.setDrawValues(false);
        pieChart.setCenterText(getString(showIncome ? R.string.ql_income : R.string.ql_expense));
        pieChart.setData(new PieData(dataSet));
        pieChart.invalidate();
    }

    private int color(int resource) {
        return ContextCompat.getColor(requireContext(), resource);
    }

    private static final class CategoryAmount {
        final String name;
        final double amount;

        CategoryAmount(String name, double amount) {
            this.name = name;
            this.amount = amount;
        }
    }
}
