package com.example.qlct;

import android.app.DatePickerDialog;
import android.os.Build;
import android.text.InputType;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ArrayAdapter;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.Spinner;
import android.widget.TextView;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.view.ContextThemeWrapper;

import com.google.android.material.button.MaterialButton;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;

import java.util.List;
import java.util.Locale;
import java.util.function.Consumer;

final class FinanceForm {
    private final AppCompatActivity activity;
    private final LinearLayout fields;
    private final ScrollView scroll;
    private final TextView feedback;

    FinanceForm(AppCompatActivity activity) {
        this.activity = activity;
        scroll = new ScrollView(activity);
        fields = new LinearLayout(activity);
        fields.setOrientation(LinearLayout.VERTICAL);
        fields.setPadding(dp(24), dp(8), dp(24), dp(12));
        scroll.addView(fields);
        feedback = new TextView(activity);
        feedback.setTextColor(activity.getColor(R.color.ql_error));
        feedback.setVisibility(View.GONE);
        feedback.setAccessibilityLiveRegion(View.ACCESSIBILITY_LIVE_REGION_POLITE);
    }

    EditText text(String label, String value) {
        return field(label, value, InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_CAP_SENTENCES);
    }

    EditText password(String label) {
        EditText input = field(label, "", InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_PASSWORD);
        if (Build.VERSION.SDK_INT >= 26) {
            input.setAutofillHints(View.AUTOFILL_HINT_PASSWORD);
        }
        return input;
    }

    EditText amount(String label, String value, boolean signed) {
        int type = InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_FLAG_DECIMAL;
        return field(label, value, signed ? type | InputType.TYPE_NUMBER_FLAG_SIGNED : type);
    }

    private EditText field(String label, String value, int type) {
        TextInputLayout box = new TextInputLayout(new ContextThemeWrapper(activity, R.style.QLCT_Field));
        box.setHint(label);
        TextInputEditText input = new TextInputEditText(box.getContext());
        input.setSingleLine(true);
        input.setInputType(type);
        input.setText(value);
        box.addView(input, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        add(box);
        return input;
    }

    <T> Spinner choices(String label, List<T> values) {
        Spinner spinner = new Spinner(activity, Spinner.MODE_DROPDOWN);
        spinner.setId(View.generateViewId());
        TextView caption = new TextView(activity);
        caption.setText(label);
        caption.setTextAppearance(R.style.QLCT_Label);
        caption.setLabelFor(spinner.getId());
        add(caption);
        setOptions(spinner, values);
        spinner.setMinimumHeight(dp(48));
        fields.addView(spinner, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        return spinner;
    }

    <T> void setOptions(Spinner spinner, List<T> values) {
        ArrayAdapter<T> adapter = new ArrayAdapter<>(activity, R.layout.ql_spinner_value, values);
        adapter.setDropDownViewResource(R.layout.ql_spinner_value);
        spinner.setAdapter(adapter);
    }

    DateField date(String label, String value, boolean optional) {
        DateField date = new DateField(value);
        MaterialButton button = new MaterialButton(new ContextThemeWrapper(activity, R.style.QLCT_Button_Filter));
        Runnable refresh = () -> button.setText(label + " · "
                + (date.value == null ? activity.getString(R.string.ql_choose_date) : TransactionDates.display(date.value)));
        refresh.run();
        button.setOnClickListener(view -> {
            String selected = date.value == null ? TransactionDates.today() : date.value;
            DatePickerDialog picker = new DatePickerDialog(activity, (input, year, month, day) -> {
                date.value = String.format(Locale.ROOT, "%04d-%02d-%02d", year, month + 1, day);
                refresh.run();
            }, Integer.parseInt(selected.substring(0, 4)), Integer.parseInt(selected.substring(5, 7)) - 1,
                    Integer.parseInt(selected.substring(8)));
            if (optional) {
                picker.setButton(AlertDialog.BUTTON_NEUTRAL, "Bỏ ngày", (dialog, action) -> {
                    date.value = null;
                    refresh.run();
                });
            }
            picker.show();
        });
        add(button);
        return date;
    }

    void show(String title, Consumer<AlertDialog> save) {
        add(feedback);
        AlertDialog dialog = new MaterialAlertDialogBuilder(activity)
                .setTitle(title).setView(scroll).setNegativeButton(R.string.ql_cancel, null)
                .setPositiveButton(R.string.ql_save, null).create();
        dialog.setOnShowListener(ignored ->
                dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(button -> {
                    feedback.setVisibility(View.GONE);
                    try {
                        save.accept(dialog);
                    } catch (IllegalArgumentException error) {
                        showError(error.getMessage());
                    } catch (android.database.sqlite.SQLiteException error) {
                        showError(activity.getString(R.string.ql_operation_failed));
                    }
                }));
        dialog.show();
    }

    private void showError(String message) {
        feedback.setText(message);
        feedback.setVisibility(View.VISIBLE);
        scroll.post(() -> scroll.fullScroll(View.FOCUS_DOWN));
    }

    private void add(View view) {
        LinearLayout.LayoutParams layout = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        layout.topMargin = dp(10);
        fields.addView(view, layout);
    }

    static String value(EditText input) {
        return input.getText().toString().trim();
    }

    static double number(EditText input) {
        try {
            return Double.parseDouble(value(input).replace(',', '.'));
        } catch (NumberFormatException error) {
            throw new IllegalArgumentException("Nhập số tiền hợp lệ.");
        }
    }

    static long choice(Spinner spinner) {
        Object selected = spinner.getSelectedItem();
        if (!(selected instanceof FinanceStore.Choice)) {
            throw new IllegalArgumentException("Vui lòng chọn một mục.");
        }
        return ((FinanceStore.Choice) selected).id;
    }

    static void select(Spinner spinner, long id) {
        for (int index = 0; index < spinner.getCount(); index++) {
            if (((FinanceStore.Choice) spinner.getItemAtPosition(index)).id == id) {
                spinner.setSelection(index);
                return;
            }
        }
    }

    private int dp(int value) {
        return Math.round(value * activity.getResources().getDisplayMetrics().density);
    }

    static final class DateField {
        String value;
        DateField(String value) {
            this.value = value;
        }
    }
}
