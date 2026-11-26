package com.example.qlct;

import android.content.Intent;
import android.content.res.ColorStateList;
import android.database.Cursor;
import android.os.Bundle;
import android.text.TextUtils;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ArrayAdapter;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ListView;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;

import com.google.android.material.button.MaterialButtonToggleGroup;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

public class HistoryFragment extends Fragment {
    private static final String STATE_FILTER = "historyFilter";
    private static final String STATE_SEARCH = "search";
    private static final String STATE_WALLET = "wallet";
    private static final String STATE_CATEGORY = "category";

    private FinanceStore store;
    private MaterialButtonToggleGroup filters;
    private ListView list;
    private View emptyState;
    private TextView emptyMessage;
    private TextView filterButton;
    private long walletFilter, categoryFilter;
    private String search = "";

    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
            @Nullable Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.activity_man_hinh_chinh, container, false);
        store = AppUi.finance(requireContext());
        filters = view.findViewById(R.id.historyFilters);
        list = view.findViewById(R.id.lvGiaoDich);
        emptyState = view.findViewById(R.id.historyEmpty);
        emptyMessage = view.findViewById(R.id.historyEmptyText);
        filterButton = view.findViewById(R.id.historyAdvancedFilters);
        filterButton.setOnClickListener(button -> showAdvancedFilters());
        list.setItemsCanFocus(true);
        if (savedInstanceState != null) {
            filters.check(savedInstanceState.getInt(STATE_FILTER, R.id.btnAll));
            walletFilter = savedInstanceState.getLong(STATE_WALLET);
            categoryFilter = savedInstanceState.getLong(STATE_CATEGORY);
            search = savedInstanceState.getString(STATE_SEARCH, "");
        }
        filters.addOnButtonCheckedListener((group, checkedId, isChecked) -> {
            if (isChecked) {
                loadTransactions();
            }
        });
        view.findViewById(R.id.historyAdd).setOnClickListener(button -> {
            Intent intent = new Intent(requireContext(), ThemGiaoDichActivity.class);
            intent.putExtra("IS_INCOME", filters.getCheckedButtonId() == R.id.btnFilterThu);
            startActivity(intent);
        });
        return view;
    }

    @Override
    public void onResume() {
        super.onResume();
        loadTransactions();
    }

    @Override
    public void onSaveInstanceState(@NonNull Bundle outState) {
        super.onSaveInstanceState(outState);
        outState.putInt(STATE_FILTER, filters.getCheckedButtonId());
        outState.putLong(STATE_WALLET, walletFilter);
        outState.putLong(STATE_CATEGORY, categoryFilter);
        outState.putString(STATE_SEARCH, search);
    }

    private void showAdvancedFilters() {
        int padding = Math.round(24 * getResources().getDisplayMetrics().density);
        LinearLayout fields = new LinearLayout(requireContext());
        fields.setOrientation(LinearLayout.VERTICAL);
        fields.setPadding(padding, 0, padding, 0);
        EditText note = new EditText(requireContext());
        note.setSingleLine(true);
        note.setHint(R.string.ql_find_note);
        note.setText(search);
        fields.addView(note);

        Spinner wallets = filterSpinner(fields, R.string.ql_all_wallets, store.wallets(false), walletFilter);
        Spinner categories = filterSpinner(fields, R.string.ql_all_categories, store.categories(-1, false), categoryFilter);
        new MaterialAlertDialogBuilder(requireContext())
                .setTitle(R.string.ql_history_filters)
                .setView(fields)
                .setNeutralButton(R.string.ql_clear_filters, (dialog, which) -> {
                    walletFilter = 0;
                    categoryFilter = 0;
                    search = "";
                    loadTransactions();
                })
                .setNegativeButton(R.string.ql_cancel, null)
                .setPositiveButton(R.string.ql_confirm_date, (dialog, which) -> {
                    walletFilter = ((FinanceStore.Choice) wallets.getSelectedItem()).id;
                    categoryFilter = ((FinanceStore.Choice) categories.getSelectedItem()).id;
                    search = note.getText().toString().trim();
                    loadTransactions();
                })
                .show();
    }

    private Spinner filterSpinner(LinearLayout fields, int allLabel, List<FinanceStore.Choice> choices, long selected) {
        choices.add(0, new FinanceStore.Choice(0, getString(allLabel), -1, false, 0, 0));
        Spinner spinner = new Spinner(requireContext(), Spinner.MODE_DROPDOWN);
        spinner.setContentDescription(getString(allLabel));
        ArrayAdapter<FinanceStore.Choice> adapter = new ArrayAdapter<>(requireContext(), R.layout.ql_spinner_value, choices);
        adapter.setDropDownViewResource(R.layout.ql_spinner_value);
        spinner.setAdapter(adapter);
        fields.addView(spinner);
        for (int index = 0; index < choices.size(); index++) {
            if (choices.get(index).id == selected) {
                spinner.setSelection(index);
                break;
            }
        }
        return spinner;
    }

    private void loadTransactions() {
        int checkedButton = filters.getCheckedButtonId();
        Integer type = null;
        int emptyText = R.string.ql_history_empty;
        if (checkedButton == R.id.btnFilterThu) {
            type = 1;
            emptyText = R.string.ql_history_empty_income;
        } else if (checkedButton == R.id.btnFilterChi) {
            type = 0;
            emptyText = R.string.ql_history_empty_expense;
        }

        boolean filtered = walletFilter > 0 || categoryFilter > 0 || !search.isEmpty();
        filterButton.setText(filtered ? R.string.ql_history_filtered : R.string.ql_history_filters);
        if (filtered) {
            emptyText = R.string.ql_no_matching_transactions;
        }
        List<Transaction> transactions = new ArrayList<>();
        try (Cursor cursor = store.history(type, walletFilter, categoryFilter, search)) {
            while (cursor.moveToNext()) {
                transactions.add(new Transaction(cursor.getLong(4), cursor.getDouble(0),
                        cursor.getString(1), cursor.getString(2), cursor.getString(3),
                        cursor.getInt(5), cursor.getString(6), cursor.getLong(7), cursor.getLong(8), cursor.getString(9)));
            }
        }
        list.setAdapter(new TransactionAdapter(transactions));
        list.setVisibility(transactions.isEmpty() ? View.GONE : View.VISIBLE);
        emptyState.setVisibility(transactions.isEmpty() ? View.VISIBLE : View.GONE);
        emptyMessage.setText(emptyText);
    }

    private void edit(Transaction transaction) {
        Intent intent = new Intent(requireContext(), ThemGiaoDichActivity.class);
        intent.putExtra("IS_EDIT", true);
        intent.putExtra("MA_GD", transaction.id);
        if (Double.isFinite(transaction.amount)) {
            intent.putExtra("SO_TIEN_CU", BigDecimal.valueOf(transaction.amount).stripTrailingZeros().toPlainString());
        }
        intent.putExtra("GHI_CHU_CU", transaction.note);
        intent.putExtra(ThemGiaoDichActivity.EXTRA_CATEGORY, transaction.categoryId);
        intent.putExtra(ThemGiaoDichActivity.EXTRA_WALLET, transaction.walletId);
        intent.putExtra("IS_INCOME", transaction.type == 1);
        intent.putExtra(ThemGiaoDichActivity.EXTRA_DATE, transaction.date);
        startActivity(intent);
    }

    private void showActions(Transaction transaction, CharSequence title) {
        if (transaction.type == 2) {
            confirmDelete(transaction);
            return;
        }
        new MaterialAlertDialogBuilder(requireContext())
                .setTitle(title)
                .setItems(new CharSequence[] {
                        getString(R.string.ql_edit_transaction), getString(R.string.ql_delete_transaction)
                }, (dialog, selected) -> {
                    if (selected == 0) {
                        edit(transaction);
                    } else {
                        confirmDelete(transaction);
                    }
                })
                .setNegativeButton(R.string.ql_cancel, null)
                .show();
    }

    private void confirmDelete(Transaction transaction) {
        new MaterialAlertDialogBuilder(requireContext())
                .setTitle(R.string.ql_delete_transaction)
                .setMessage(R.string.ql_delete_confirmation)
                .setNegativeButton(R.string.ql_cancel, null)
                .setPositiveButton(R.string.ql_delete, (dialog, button) -> {
                    boolean deleted = transaction.type == 2 ? store.deleteTransfer(transaction.id)
                            : store.deleteTransaction(transaction.id);
                    Toast.makeText(requireContext(), deleted ? R.string.ql_delete_success
                            : R.string.ql_delete_failed, Toast.LENGTH_SHORT).show();
                    loadTransactions();
                })
                .show();
    }

    private static final class Transaction {
        final long id;
        final double amount;
        final String note;
        final String category;
        final String wallet;
        final int type;
        final String date, targetWallet;
        final long categoryId, walletId;

        Transaction(long id, double amount, String note, String category, String wallet, int type,
                String date, long categoryId, long walletId, String targetWallet) {
            this.id = id;
            this.amount = amount;
            this.note = note;
            this.category = category;
            this.wallet = wallet;
            this.type = type;
            this.date = date;
            this.categoryId = categoryId;
            this.walletId = walletId;
            this.targetWallet = targetWallet;
        }
    }

    private final class TransactionAdapter extends ArrayAdapter<Transaction> {
        TransactionAdapter(List<Transaction> transactions) {
            super(requireContext(), R.layout.ql_transaction_row, transactions);
        }

        @NonNull
        @Override
        public View getView(int position, @Nullable View reusableRow, @NonNull ViewGroup parent) {
            View row = reusableRow != null ? reusableRow
                    : LayoutInflater.from(getContext()).inflate(R.layout.ql_transaction_row, parent, false);
            Transaction transaction = getItem(position);
            if (transaction == null) {
                return row;
            }

            ImageView icon = row.findViewById(R.id.transactionIcon);
            TextView title = row.findViewById(R.id.transactionTitle);
            TextView details = row.findViewById(R.id.transactionDetail);
            TextView dateView = row.findViewById(R.id.transactionDate);
            TextView amount = row.findViewById(R.id.transactionAmount);

            String category = TextUtils.isEmpty(transaction.category)
                    ? getString(R.string.ql_category_unknown) : transaction.category;
            String wallet = TextUtils.isEmpty(transaction.wallet)
                    ? getString(R.string.ql_wallet_unknown) : transaction.wallet;
            boolean transfer = transaction.type == 2;
            boolean income = transaction.type == 1;
            if (transfer) {
                category = getString(R.string.ql_transfer);
            }
            String rowTitle = TextUtils.isEmpty(transaction.note) ? category : transaction.note;
            title.setText(rowTitle);
            details.setText(transfer ? getString(R.string.ql_transfer_wallets, wallet, transaction.targetWallet)
                    : TextUtils.isEmpty(transaction.note) ? wallet
                    : getString(R.string.ql_transaction_details, category, wallet));
            String date = TransactionDates.display(transaction.date);
            dateView.setText(date == null ? getString(R.string.ql_undated_transaction) : date);

            int accent = ContextCompat.getColor(getContext(),
                    transfer ? R.color.ql_on_accent : income ? R.color.ql_income : R.color.ql_expense);
            int accentSurface = ContextCompat.getColor(getContext(),
                    transfer ? R.color.ql_accent_surface : income ? R.color.ql_income_bg : R.color.ql_expense_bg);
            icon.setImageResource(transfer ? R.drawable.ql_wallet : income ? R.drawable.ql_income : R.drawable.ql_expense);
            icon.setImageTintList(ColorStateList.valueOf(accent));
            icon.setBackgroundTintList(ColorStateList.valueOf(accentSurface));
            amount.setTextColor(accent);
            String formatted = AppUi.money(transaction.amount);
            amount.setText(transfer ? formatted
                    : getString(income ? R.string.ql_signed_income : R.string.ql_signed_expense, formatted));

            row.setOnClickListener(view -> {
                if (transfer) {
                    showActions(transaction, rowTitle);
                } else {
                    edit(transaction);
                }
            });
            row.setOnLongClickListener(view -> {
                confirmDelete(transaction);
                return true;
            });
            row.findViewById(R.id.transactionActions).setOnClickListener(view -> showActions(transaction, rowTitle));
            return row;
        }
    }
}
