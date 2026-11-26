package com.example.qlct;

import android.database.sqlite.SQLiteException;
import android.os.Bundle;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.RadioGroup;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;
import androidx.appcompat.app.AppCompatActivity;
import androidx.fragment.app.Fragment;

import com.google.android.material.datepicker.MaterialDatePicker;
import com.google.android.material.textfield.TextInputLayout;

import java.util.ArrayList;
import java.util.List;

public class ThemGiaoDichActivity extends AppCompatActivity {
    static final String EXTRA_DATE = "NGAY_GIAO_DICH";
    static final String EXTRA_CATEGORY = "CATEGORY_ID";
    static final String EXTRA_WALLET = "WALLET_ID";
    private static final String DATE_PICKER_TAG = "transactionDatePicker";
    private static final String STATE_DATE = "transactionDate";
    private static final String STATE_INCOME = "income";
    private static final String STATE_CATEGORY = "category";
    private static final String STATE_WALLET = "wallet";

    EditText etSoTien, etGhiChu;
    RadioGroup rgLoai;
    Button btnLuu;
    Spinner spDanhMuc, spVi;
    private FinanceStore store;
    boolean isEdit = false;
    String ghiChuGoc = "";
    TextView tvTieuDe;
    long maGiaoDichSua = -1;
    private TextInputLayout amountField;
    private TextView dateError;
    private Button dateButton;
    private String selectedDate;
    private long originalCategory, originalWallet;
    private int originalType;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (!AppUi.requireSession(this)) {
            return;
        }
        setContentView(R.layout.activity_them_giao_dich);
        AppUi.applyWindowInsets(this);
        findViewById(R.id.transactionBack).setOnClickListener(view -> finish());

        store = AppUi.finance(this);

        // Ánh xạ View
        tvTieuDe = findViewById(R.id.tvTieuDeManHinh);
        amountField = findViewById(R.id.transactionAmountField);
        dateButton = findViewById(R.id.transactionDateButton);
        dateError = findViewById(R.id.transactionDateError);
        etSoTien = findViewById(R.id.etSoTien);
        etGhiChu = findViewById(R.id.etGhiChu);
        rgLoai = findViewById(R.id.rgLoai);
        btnLuu = findViewById(R.id.btnLuuGiaoDich);
        spDanhMuc = findViewById(R.id.spDanhMuc);
        spVi = findViewById(R.id.spVi);

        // Nhận dữ liệu từ Intent
        isEdit = getIntent().getBooleanExtra("IS_EDIT", false);
        Bundle extras = getIntent().getExtras();
        Object transactionId = extras == null ? null : extras.get("MA_GD");
        maGiaoDichSua = transactionId instanceof Number ? ((Number) transactionId).longValue() : -1L;
        ghiChuGoc = getIntent().getStringExtra("GHI_CHU_CU");
        originalCategory = getIntent().getLongExtra(EXTRA_CATEGORY, 0);
        originalWallet = getIntent().getLongExtra(EXTRA_WALLET, 0);
        originalType = getIntent().getBooleanExtra("IS_INCOME", false) ? 1 : 0;
        selectedDate = isEdit ? TransactionDates.validDate(getIntent().getStringExtra(EXTRA_DATE))
                : TransactionDates.today();
        if (savedInstanceState != null && savedInstanceState.containsKey(STATE_DATE)) {
            selectedDate = savedInstanceState.getString(STATE_DATE);
        }
        renderSelectedDate();
        dateButton.setOnClickListener(view -> showDatePicker());
        Fragment restoredPicker = getSupportFragmentManager().findFragmentByTag(DATE_PICKER_TAG);
        if (restoredPicker instanceof MaterialDatePicker<?>) {
            bindDatePicker((MaterialDatePicker<?>) restoredPicker);
        }

        boolean income = savedInstanceState == null
                ? getIntent().getBooleanExtra("IS_INCOME", false)
                : savedInstanceState.getBoolean(STATE_INCOME);
        long category = savedInstanceState == null ? originalCategory : savedInstanceState.getLong(STATE_CATEGORY);
        long wallet = savedInstanceState == null ? originalWallet : savedInstanceState.getLong(STATE_WALLET);
        rgLoai.check(income ? R.id.rbThuNhap : R.id.rbChiTieu);
        loadSpinnerData(income ? 1 : 0, category, wallet);

        if (isEdit) {
            setupEditMode();
        }

        // Sự kiện đổi loại Thu/Chi để cập nhật danh mục tương ứng
        rgLoai.setOnCheckedChangeListener((group, checkedId) ->
                loadSpinnerData(checkedId == R.id.rbThuNhap ? 1 : 0, 0, selectedId(spVi)));

        btnLuu.setOnClickListener(v -> xuLyLuuGiaoDich());
    }

    private void setupEditMode() {
        btnLuu.setText(R.string.ql_update_transaction);
        tvTieuDe.setText(R.string.ql_edit_transaction);
        etGhiChu.setText(ghiChuGoc);
        String soTienCu = getIntent().getStringExtra("SO_TIEN_CU");
        etSoTien.setText(soTienCu);
    }

    private void showDatePicker() {
        String initialDate = selectedDate == null ? TransactionDates.today() : selectedDate;
        MaterialDatePicker<Long> picker = MaterialDatePicker.Builder.datePicker()
                .setTitleText(R.string.ql_choose_transaction_date)
                .setSelection(TransactionDates.toPickerSelection(initialDate))
                .setPositiveButtonText(R.string.ql_confirm_date)
                .setNegativeButtonText(R.string.ql_cancel)
                .build();
        bindDatePicker(picker);
        picker.showNow(getSupportFragmentManager(), DATE_PICKER_TAG);
    }

    private void bindDatePicker(MaterialDatePicker<?> picker) {
        picker.addOnPositiveButtonClickListener(selection -> {
            if (selection instanceof Long) {
                selectedDate = TransactionDates.fromPickerSelection((Long) selection);
                renderSelectedDate();
                dateError.setVisibility(View.GONE);
                amountField.setError(null);
            }
        });
    }

    private void renderSelectedDate() {
        String date = TransactionDates.display(selectedDate);
        dateButton.setText(date == null ? getString(R.string.ql_choose_date) : date);
    }

    @Override
    protected void onSaveInstanceState(Bundle outState) {
        super.onSaveInstanceState(outState);
        if (store == null) {
            return;
        }
        outState.putBoolean(STATE_INCOME, rgLoai.getCheckedRadioButtonId() == R.id.rbThuNhap);
        outState.putLong(STATE_CATEGORY, selectedId(spDanhMuc));
        outState.putLong(STATE_WALLET, selectedId(spVi));
        outState.putString(STATE_DATE, selectedDate);
    }

    private void xuLyLuuGiaoDich() {
        dateError.setVisibility(View.GONE);
        String soTienStr = etSoTien.getText().toString().trim().replace(',', '.');
        String ghiChu = etGhiChu.getText().toString();

        double soTien;
        try {
            soTien = Double.parseDouble(soTienStr);
        } catch (NumberFormatException invalidAmount) {
            soTien = 0;
        }
        if (!FinanceStore.validAmount(soTien)) {
            amountField.setError(getString(R.string.ql_invalid_amount));
            etSoTien.requestFocus();
            return;
        }
        amountField.setError(null);
        if (spDanhMuc.getSelectedItem() == null || spVi.getSelectedItem() == null) {
            Toast.makeText(this, R.string.ql_please_select, Toast.LENGTH_SHORT).show();
            return;
        }

        int loaiValue = (rgLoai.getCheckedRadioButtonId() == R.id.rbThuNhap) ? 1 : 0;
        if (isEdit && maGiaoDichSua < 0) {
            Toast.makeText(this, R.string.ql_save_transaction_failed, Toast.LENGTH_SHORT).show();
            return;
        }
        try {
            if (store.saveTransaction(isEdit ? maGiaoDichSua : 0, soTien, ghiChu, selectedDate,
                    loaiValue, selectedId(spDanhMuc), selectedId(spVi))) {
                Toast.makeText(this, isEdit ? "Cập nhật thành công!" : "Lưu thành công!", Toast.LENGTH_SHORT).show();
                finish();
            } else {
                Toast.makeText(this, R.string.ql_save_transaction_failed, Toast.LENGTH_SHORT).show();
            }
        } catch (FinanceStore.DailyLimitExceeded limit) {
            if (limit.date == null) {
                dateError.setVisibility(View.VISIBLE);
                dateButton.requestFocus();
                dateButton.requestRectangleOnScreen(new android.graphics.Rect(0, 0, dateButton.getWidth(), dateButton.getHeight()));
            } else {
                amountField.setError(getString(R.string.ql_daily_amount_blocked,
                        TransactionDates.display(limit.date), AppUi.money(limit.remaining)));
                etSoTien.requestFocus();
            }
        } catch (SQLiteException error) {
            Toast.makeText(this, R.string.ql_save_transaction_failed, Toast.LENGTH_SHORT).show();
        }
    }

    private void loadSpinnerData(int type, long category, long wallet) {
        List<FinanceStore.Choice> categories = choices(store.categories(type, false),
                type == originalType ? originalCategory : -1, R.string.ql_category_unknown, type);
        bindSpinner(spDanhMuc, categories, category);
        bindSpinner(spVi, choices(store.wallets(false), originalWallet, R.string.ql_wallet_unknown, -1), wallet);
    }

    private List<FinanceStore.Choice> choices(List<FinanceStore.Choice> all, long original, int missingLabel, int type) {
        List<FinanceStore.Choice> choices = new ArrayList<>();
        if (isEdit && original == 0) {
            choices.add(new FinanceStore.Choice(0, getString(missingLabel), type, false, 0, 0));
        }
        for (FinanceStore.Choice choice : all) {
            if (!choice.archived || (isEdit && choice.id == original)) {
                choices.add(choice);
            }
        }
        return choices;
    }

    private void bindSpinner(Spinner spinner, List<FinanceStore.Choice> values, long selectedValue) {
        ArrayAdapter<FinanceStore.Choice> adapter = new ArrayAdapter<>(this, R.layout.ql_spinner_value, values);
        adapter.setDropDownViewResource(R.layout.ql_spinner_value);
        spinner.setAdapter(adapter);
        for (int index = 0; index < values.size(); index++) {
            if (values.get(index).id == selectedValue) {
                spinner.setSelection(index);
                return;
            }
        }
    }

    private long selectedId(Spinner spinner) {
        Object selected = spinner.getSelectedItem();
        return selected instanceof FinanceStore.Choice ? ((FinanceStore.Choice) selected).id : 0;
    }
}
