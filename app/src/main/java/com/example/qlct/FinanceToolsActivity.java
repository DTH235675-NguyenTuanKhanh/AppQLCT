package com.example.qlct;

import android.content.Context;
import android.content.Intent;
import android.content.res.ColorStateList;
import android.database.Cursor;
import android.net.Uri;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.AdapterView;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.OnBackPressedCallback;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.view.ContextThemeWrapper;

import com.google.android.material.button.MaterialButton;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;

import java.io.IOException;
import java.io.OutputStream;
import java.io.OutputStreamWriter;
import java.io.Writer;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

public class FinanceToolsActivity extends AppCompatActivity {
    private static final String SECTION = "section";
    private static final String MONTH = "month";
    private static final int MENU = 0, WALLETS = 1, CATEGORIES = 2, BUDGETS = 3, BACKUP = 4, RECURRING = 5, GOALS = 6;
    private static final String[] TITLES = {
            "Quản lý tài chính", "Ví của tôi", "Danh mục", "Ngân sách", "Sao lưu và xuất dữ liệu",
            "Giao dịch định kỳ", "Mục tiêu tiết kiệm"
    };
    private static final int[] MENU_ICONS = {0, R.drawable.ql_wallet, R.drawable.ql_edit,
            R.drawable.ql_chart, R.drawable.ql_archive, R.drawable.ic_history, R.drawable.ql_goal};

    private FinanceStore store;
    private LinearLayout content;
    private TextView title;
    private int section;
    private String month;
    private boolean fileBusy;

    private final ActivityResultLauncher<String> csvPicker =
            registerForActivityResult(new ActivityResultContracts.CreateDocument("text/csv"), uri -> writeFile(uri, false));
    private final ActivityResultLauncher<String> backupPicker =
            registerForActivityResult(new ActivityResultContracts.CreateDocument("application/json"), uri -> writeFile(uri, true));
    private final ActivityResultLauncher<String[]> restorePicker =
            registerForActivityResult(new ActivityResultContracts.OpenDocument(), this::confirmRestore);

    static void open(Context context) {
        context.startActivity(new Intent(context, FinanceToolsActivity.class));
    }

    static void openBudgets(Context context, String month) {
        context.startActivity(new Intent(context, FinanceToolsActivity.class).putExtra(SECTION, BUDGETS).putExtra(MONTH, month));
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (!AppUi.requireSession(this)) {
            return;
        }
        setContentView(R.layout.activity_finance_tools);
        AppUi.applyWindowInsets(this);
        store = AppUi.finance(this);
        content = findViewById(R.id.financeContent);
        title = findViewById(R.id.financeTitle);
        Bundle state = savedInstanceState == null ? getIntent().getExtras() : savedInstanceState;
        if (state != null) {
            section = state.getInt(SECTION, MENU);
            month = state.getString(MONTH);
        }
        if (!FinanceStore.validMonth(month)) {
            month = TransactionDates.monthStart(TransactionDates.today());
        }
        getOnBackPressedDispatcher().addCallback(this, new OnBackPressedCallback(true) {
            @Override
            public void handleOnBackPressed() {
                goBack();
            }
        });
        findViewById(R.id.financeBack).setOnClickListener(view -> goBack());
        render();
    }

    @Override
    protected void onSaveInstanceState(Bundle state) {
        super.onSaveInstanceState(state);
        state.putInt(SECTION, section);
        state.putString(MONTH, month);
    }

    private void goBack() {
        if (fileBusy) {
            return;
        }
        if (section == MENU) {
            finish();
        } else {
            show(MENU);
        }
    }

    private void show(int destination) {
        section = destination;
        findViewById(R.id.financeScroll).scrollTo(0, 0);
        render();
    }

    private void render() {
        content.removeAllViews();
        title.setText(TITLES[section]);
        switch (section) {
            case WALLETS: showWallets(); break;
            case CATEGORIES: showCategories(); break;
            case BUDGETS: showBudgets(); break;
            case BACKUP: showBackup(); break;
            case RECURRING: showRules(); break;
            case GOALS: showGoals(); break;
            default:
                for (int index = WALLETS; index <= GOALS; index++) {
                    int destination = index;
                    MaterialButton button = action(TITLES[index], false, () -> show(destination));
                    button.setGravity(Gravity.START | Gravity.CENTER_VERTICAL);
                    button.setIconResource(MENU_ICONS[index]);
                    button.setIconTint(ColorStateList.valueOf(getColor(R.color.ql_primary)));
                    button.setIconPadding(dp(12));
                }
        }
    }

    private void showWallets() {
        action("Thêm ví", true, () -> editChoice(null, -1));
        action("Chuyển tiền giữa các ví", false, this::transfer);
        List<FinanceStore.Choice> wallets = store.wallets(false);
        if (wallets.isEmpty()) {
            paragraph("Chưa có ví.");
        }
        for (FinanceStore.Choice wallet : wallets) {
            choiceCard(wallet, AppUi.money(wallet.amount) + " · Đầu kỳ " + AppUi.money(wallet.opening));
        }
    }

    private void showCategories() {
        action("Thêm danh mục", true, () -> menu("Loại danh mục",
                new String[] {"Chi tiêu", "Thu nhập"}, type -> editChoice(null, type)));
        List<FinanceStore.Choice> categories = store.categories(-1, false);
        if (categories.isEmpty()) {
            paragraph("Chưa có danh mục.");
        }
        for (FinanceStore.Choice category : categories) {
            choiceCard(category, category.type == 0 ? "Chi tiêu" : "Thu nhập");
        }
    }

    private void choiceCard(FinanceStore.Choice choice, String description) {
        card(choice.name, description + (choice.archived ? " · Đã lưu trữ" : ""), null, () ->
                menu(choice.name, new String[] {"Chỉnh sửa", choice.archived ? "Kích hoạt lại" : "Lưu trữ"}, selected -> {
                    if (selected == 0) {
                        editChoice(choice, choice.type);
                    } else {
                        store.setArchived(choice, !choice.archived);
                        render();
                    }
                }));
    }

    private void editChoice(FinanceStore.Choice choice, int type) {
        boolean wallet = type == -1;
        FinanceForm form = new FinanceForm(this);
        EditText name = form.text(wallet ? "Tên ví" : "Tên danh mục", choice == null ? "" : choice.name);
        EditText opening = wallet ? form.amount("Số dư đầu kỳ", choice == null ? "0" : decimal(choice.opening), true) : null;
        form.show(choice != null ? "Chỉnh sửa" : wallet ? "Thêm ví" : "Thêm danh mục", dialog -> {
            long id = choice == null ? 0 : choice.id;
            if (wallet) {
                store.saveWallet(id, FinanceForm.value(name), FinanceForm.number(opening));
            } else {
                store.saveCategory(id, FinanceForm.value(name), type);
            }
            saved(dialog);
        });
    }

    private void transfer() {
        List<FinanceStore.Choice> wallets = store.wallets(true);
        if (wallets.size() < 2) {
            message("Cần ít nhất hai ví đang hoạt động.");
            return;
        }
        FinanceForm form = new FinanceForm(this);
        Spinner from = form.choices("Ví nguồn", wallets);
        Spinner to = form.choices("Ví nhận", wallets);
        to.setSelection(1);
        EditText amount = form.amount("Số tiền", "", false);
        FinanceForm.DateField date = form.date("Ngày chuyển", TransactionDates.today(), false);
        EditText note = form.text("Ghi chú", "");
        form.show("Chuyển tiền", dialog -> {
            if (!store.transfer(FinanceForm.choice(from), FinanceForm.choice(to), FinanceForm.number(amount),
                    date.value, FinanceForm.value(note))) {
                throw new IllegalArgumentException("Chọn hai ví khác nhau và nhập số tiền hợp lệ.");
            }
            saved(dialog);
        });
    }

    private void showBudgets() {
        showDailyLimit();
        TextView monthlyTitle = new TextView(this);
        monthlyTitle.setTextAppearance(R.style.QLCT_Title);
        monthlyTitle.setPadding(0, dp(12), 0, 0);
        monthlyTitle.setText(R.string.ql_monthly_budgets);
        add(monthlyTitle);
        monthSelector();
        action("Đặt ngân sách", true, () -> editBudget(null));
        List<FinanceStore.Budget> budgets = store.budgets(month);
        if (budgets.isEmpty()) {
            paragraph("Chưa đặt hạn mức cho tháng này.");
        }
        for (FinanceStore.Budget budget : budgets) {
            double ratio = budget.spent / budget.limit;
            String status = ratio > 1 ? "Vượt hạn mức" : ratio == 1 ? "Đã chạm hạn mức"
                    : ratio >= 0.8 ? "Gần hạn mức" : "Trong hạn mức";
            String detail = "Đã chi " + AppUi.money(budget.spent) + " / " + AppUi.money(budget.limit)
                    + "\nCòn lại " + AppUi.money(budget.limit - budget.spent) + " · " + status;
            card(budget.name, detail, ratio, () -> menu(budget.name,
                    new String[] {"Đổi hạn mức", "Xóa hạn mức"}, which -> {
                        if (which == 0) {
                            editBudget(budget);
                        } else {
                            confirm("Xóa hạn mức", "Giao dịch của danh mục vẫn được giữ.", () -> {
                                store.deleteBudget(budget.id);
                                render();
                            });
                        }
                    }));
        }
    }

    private void showDailyLimit() {
        FinanceStore.DailySpending daily = store.dailySpending(TransactionDates.today());
        if (daily == null) {
            paragraph(getString(R.string.ql_daily_limit_instructions));
            action(getString(R.string.ql_set_daily_limit), false, () -> editDailyLimit(null));
            return;
        }
        String detail = getString(R.string.ql_daily_spending_status, AppUi.money(daily.spent),
                AppUi.money(daily.limit), AppUi.money(daily.remaining()));
        if (daily.spent >= daily.limit) {
            detail += "\n" + getString(daily.spent > daily.limit
                    ? R.string.ql_daily_limit_over : R.string.ql_daily_limit_reached);
        }
        String heading = getString(R.string.ql_daily_limit);
        card(heading, detail, daily.spent / daily.limit, () -> menu(heading,
                new String[] {getString(R.string.ql_edit_daily_limit), getString(R.string.ql_disable_daily_limit)},
                which -> {
                    if (which == 0) {
                        editDailyLimit(daily.limit);
                    } else {
                        confirm(getString(R.string.ql_disable_daily_limit), getString(R.string.ql_disable_daily_confirm), () -> {
                            store.setDailyLimit(null);
                            render();
                        });
                    }
                }));
    }

    private void editDailyLimit(Double current) {
        FinanceForm form = new FinanceForm(this);
        EditText limit = form.amount(getString(R.string.ql_daily_amount), current == null ? "" : decimal(current), false);
        form.show(getString(R.string.ql_daily_limit), dialog -> {
            store.setDailyLimit(FinanceForm.number(limit));
            saved(dialog);
        });
    }

    private void monthSelector() {
        LinearLayout row = new LinearLayout(this);
        row.setGravity(Gravity.CENTER_VERTICAL);
        MaterialButton previous = monthButton("‹", R.string.ql_previous_month, -1);
        MaterialButton next = monthButton("›", R.string.ql_next_month, 1);
        TextView period = new TextView(this);
        period.setText(getString(R.string.ql_month_label, month.substring(5, 7), month.substring(0, 4)));
        period.setGravity(Gravity.CENTER);
        period.setTextAppearance(R.style.QLCT_Title);
        row.addView(previous, new LinearLayout.LayoutParams(dp(56), ViewGroup.LayoutParams.WRAP_CONTENT));
        row.addView(period, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1));
        row.addView(next, new LinearLayout.LayoutParams(dp(56), ViewGroup.LayoutParams.WRAP_CONTENT));
        add(row);
    }

    private MaterialButton monthButton(String icon, int description, int offset) {
        MaterialButton button = linkButton();
        button.setText(icon);
        button.setContentDescription(getString(description));
        button.setOnClickListener(view -> {
            month = TransactionDates.offsetMonth(month, offset);
            render();
        });
        return button;
    }

    private void editBudget(FinanceStore.Budget budget) {
        List<FinanceStore.Choice> categories = store.categories(0, budget == null);
        if (categories.isEmpty()) {
            message("Hãy tạo danh mục chi trước.");
            return;
        }
        FinanceForm form = new FinanceForm(this);
        Spinner category = form.choices("Danh mục chi", categories);
        if (budget != null) {
            FinanceForm.select(category, budget.category);
            category.setEnabled(false);
        }
        EditText amount = form.amount("Hạn mức chi", budget == null ? "" : decimal(budget.limit), false);
        form.show("Ngân sách tháng", dialog -> {
            store.saveBudget(FinanceForm.choice(category), month, FinanceForm.number(amount));
            saved(dialog);
        });
    }

    private void showBackup() {
        paragraph("CSV mở được trong Excel. Dùng bản sao JSON để khôi phục dữ liệu tài chính.");
        action("Xuất giao dịch CSV", false, () -> csvPicker.launch("giao-dich-" + TransactionDates.today() + ".csv"));
        action("Tạo bản sao lưu JSON", true, () -> backupPicker.launch("qlct-sao-luu-" + TransactionDates.today() + ".json"));
        action("Khôi phục từ bản sao lưu", false, () -> restorePicker.launch(new String[] {"application/json", "application/octet-stream", "text/plain"}));
        if (fileBusy) {
            for (int index = 0; index < content.getChildCount(); index++) {
                content.getChildAt(index).setEnabled(false);
            }
            paragraph("Đang xử lý tệp…");
        }
    }

    private void writeFile(Uri uri, boolean backup) {
        if (uri == null || fileBusy || store == null) {
            return;
        }
        fileBusy = true;
        render();
        AppUi.runIo(this, () -> {
            FinanceArchive archive = new FinanceArchive(store);
            String payload = backup ? archive.createBackup().toString() : null;
            OutputStream output = getContentResolver().openOutputStream(uri, "wt");
            if (output == null) {
                throw new IOException("No writable stream");
            }
            try (Writer writer = new OutputStreamWriter(output, StandardCharsets.UTF_8)) {
                if (backup) {
                    writer.write(payload);
                } else {
                    archive.writeCsv(writer);
                }
            }
            return true;
        }, done -> finishFile("Đã lưu tệp."), error -> finishFile("Không thể ghi tệp."));
    }

    private void confirmRestore(Uri uri) {
        if (uri == null || fileBusy || store == null) {
            return;
        }
        String username = getSharedPreferences(AppUi.USER_PREFS, MODE_PRIVATE).getString(AppUi.USERNAME, "");
        confirm("Khôi phục dữ liệu", "Thay thế toàn bộ dữ liệu tài chính của " + username + " bằng dữ liệu trong tệp?", () -> {
            fileBusy = true;
            render();
            AppUi.runIo(this, () -> {
                String json = FinanceArchive.readBackup(getContentResolver().openInputStream(uri));
                new FinanceArchive(store).restore(json);
                return true;
            }, done -> finishFile("Đã khôi phục dữ liệu."), error -> finishFile("Tệp không hợp lệ hoặc không thể đọc. Dữ liệu hiện tại vẫn còn."));
        });
    }

    private void finishFile(String text) {
        fileBusy = false;
        render();
        message(text);
    }

    private void showRules() {
        paragraph("Khoản đến hạn được ghi khi mở Trang chủ. Các kỳ đã qua khi tạm dừng sẽ được bỏ qua.");
        action("Thêm giao dịch định kỳ", true, this::createRule);
        List<FinanceStore.Rule> rules = store.rules();
        if (rules.isEmpty()) {
            paragraph("Chưa có lịch định kỳ.");
        }
        for (FinanceStore.Rule rule : rules) {
            String date = TransactionDates.display(rule.next);
            boolean dailyBlocked = store.ruleBlockedByDailyLimit(rule, TransactionDates.today());
            String detail = AppUi.money(rule.amount) + " · " + (rule.type == 1 ? "Thu nhập" : "Chi tiêu")
                    + "\n" + (dailyBlocked ? getString(R.string.ql_daily_rule_blocked, date)
                    : (rule.active ? "Kỳ tới " : "Đã tạm dừng · Kỳ chưa ghi ") + date);
            card(rule.title, detail, null, () -> menu(rule.title,
                    new String[] {rule.active ? "Tạm dừng" : "Tiếp tục ghi", "Xóa lịch"}, which -> {
                        if (which == 0) {
                            try {
                                store.resumeOrPauseRule(rule, !rule.active, TransactionDates.today());
                                render();
                            } catch (IllegalArgumentException error) {
                                message("Hãy kích hoạt lại ví và danh mục của lịch.");
                            }
                        } else {
                            confirm("Xóa lịch", "Các giao dịch đã ghi vẫn được giữ.", () -> {
                                store.deleteRule(rule.id);
                                render();
                            });
                        }
                    }));
        }
    }

    private void createRule() {
        List<FinanceStore.Choice> wallets = store.wallets(true);
        if (wallets.isEmpty() || store.categories(-1, true).isEmpty()) {
            message("Cần có ví và danh mục đang hoạt động.");
            return;
        }
        FinanceForm form = new FinanceForm(this);
        EditText name = form.text("Tên khoản thu hoặc chi", "");
        EditText amount = form.amount("Số tiền", "", false);
        Spinner kind = form.choices("Loại giao dịch", Arrays.asList("Chi tiêu", "Thu nhập"));
        Spinner wallet = form.choices("Ví", wallets);
        Spinner category = form.choices("Danh mục", store.categories(0, true));
        kind.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override public void onItemSelected(AdapterView<?> view, View item, int selected, long id) {
                form.setOptions(category, store.categories(selected, true));
            }
            @Override public void onNothingSelected(AdapterView<?> view) { }
        });
        FinanceForm.DateField date = form.date("Ngày bắt đầu", TransactionDates.today(), false);
        form.show("Lặp hằng tháng", dialog -> {
            store.createRule(FinanceForm.value(name), kind.getSelectedItemPosition(), FinanceForm.number(amount),
                    FinanceForm.choice(wallet), FinanceForm.choice(category), date.value);
            saved(dialog);
        });
    }

    private void showGoals() {
        action("Thêm mục tiêu tiết kiệm", true, this::createGoal);
        List<FinanceStore.Goal> goals = store.goals();
        if (goals.isEmpty()) {
            paragraph("Chưa có mục tiêu tiết kiệm.");
        }
        for (FinanceStore.Goal goal : goals) {
            double ratio = goal.saved / goal.target;
            String detail = AppUi.money(goal.saved) + " / " + AppUi.money(goal.target)
                    + (ratio >= 1 ? " · Hoàn thành" : "\nCòn " + AppUi.money(goal.target - goal.saved))
                    + (goal.deadline == null ? "" : "\nHạn " + TransactionDates.display(goal.deadline));
            card(goal.title, detail, ratio, () -> menu(goal.title,
                    new String[] {"Ghi khoản tiết kiệm", "Xem lịch sử đóng góp"}, which -> {
                        if (which == 0) {
                            contribute(goal);
                        } else {
                            showContributions(goal);
                        }
                    }));
        }
    }

    private void createGoal() {
        FinanceForm form = new FinanceForm(this);
        EditText name = form.text("Tên mục tiêu", "");
        EditText amount = form.amount("Số tiền mục tiêu", "", false);
        FinanceForm.DateField deadline = form.date("Ngày đích", null, true);
        form.show("Thêm mục tiêu", dialog -> {
            store.createGoal(FinanceForm.value(name), FinanceForm.number(amount), deadline.value);
            saved(dialog);
        });
    }

    private void contribute(FinanceStore.Goal goal) {
        FinanceForm form = new FinanceForm(this);
        EditText amount = form.amount("Số tiền tiết kiệm", "", false);
        FinanceForm.DateField date = form.date("Ngày đóng góp", TransactionDates.today(), false);
        form.show(goal.title, dialog -> {
            store.contribute(goal.id, FinanceForm.number(amount), date.value);
            saved(dialog);
        });
    }

    private void showContributions(FinanceStore.Goal goal) {
        List<String> contributions = new ArrayList<>();
        try (Cursor rows = store.contributions(goal.id)) {
            while (rows.moveToNext()) {
                contributions.add(TransactionDates.display(rows.getString(1)) + " · " + AppUi.money(rows.getDouble(0)));
            }
        }
        MaterialAlertDialogBuilder dialog = new MaterialAlertDialogBuilder(this)
                .setTitle("Lịch sử đóng góp").setPositiveButton("Đóng", null);
        if (contributions.isEmpty()) {
            dialog.setMessage("Chưa có khoản đóng góp.");
        } else {
            dialog.setItems(contributions.toArray(new String[0]), null);
        }
        dialog.show();
    }

    private void menu(String heading, String[] actions, java.util.function.IntConsumer onChoice) {
        new MaterialAlertDialogBuilder(this).setTitle(heading)
                .setItems(actions, (dialog, which) -> onChoice.accept(which))
                .setNegativeButton(R.string.ql_cancel, null).show();
    }

    private void confirm(String heading, String detail, Runnable apply) {
        new MaterialAlertDialogBuilder(this).setTitle(heading).setMessage(detail)
                .setNegativeButton(R.string.ql_cancel, null).setPositiveButton(R.string.ql_confirm_date, (dialog, button) -> apply.run())
                .show();
    }

    private void saved(AlertDialog dialog) {
        dialog.dismiss();
        render();
        message("Đã lưu.");
    }

    private void message(String text) {
        Toast.makeText(this, text, Toast.LENGTH_SHORT).show();
    }

    private static String decimal(double value) {
        return BigDecimal.valueOf(value).stripTrailingZeros().toPlainString();
    }

    private MaterialButton action(String text, boolean primary, Runnable onClick) {
        MaterialButton button = new MaterialButton(this);
        button.setMinimumHeight(dp(52));
        button.setInsetTop(0);
        button.setInsetBottom(0);
        button.setCornerRadius(dp(16));
        button.setAllCaps(false);
        button.setBackgroundTintList(ColorStateList.valueOf(getColor(primary ? R.color.ql_primary : R.color.ql_surface)));
        button.setTextColor(getColor(primary ? R.color.ql_on_primary : R.color.ql_text));
        button.setStrokeWidth(primary ? 0 : dp(1));
        button.setStrokeColor(ColorStateList.valueOf(getColor(R.color.ql_border)));
        button.setPaddingRelative(dp(16), dp(8), dp(16), dp(8));
        button.setText(text);
        button.setOnClickListener(view -> onClick.run());
        add(button);
        return button;
    }

    private MaterialButton linkButton() {
        MaterialButton button = new MaterialButton(new ContextThemeWrapper(this, R.style.QLCT_Button_Link));
        button.setMinimumHeight(dp(48));
        button.setElevation(0);
        button.setStateListAnimator(null);
        button.setBackgroundTintList(ColorStateList.valueOf(android.graphics.Color.TRANSPARENT));
        button.setTextColor(getColor(R.color.ql_primary));
        button.setAllCaps(false);
        return button;
    }

    private void paragraph(String detail) {
        TextView body = new TextView(this);
        body.setTextAppearance(R.style.QLCT_Body);
        body.setText(detail);
        add(body);
    }

    private void card(String heading, String description, Double ratio, Runnable action) {
        LinearLayout tile = new LinearLayout(this);
        tile.setOrientation(LinearLayout.VERTICAL);
        tile.setBackgroundResource(R.drawable.ql_icon_tile);
        tile.setBackgroundTintList(ColorStateList.valueOf(getColor(R.color.ql_surface)));
        tile.setPadding(dp(16), dp(14), dp(16), dp(14));
        TextView text = new TextView(this);
        text.setTextAppearance(R.style.QLCT_Title);
        text.setText(heading);
        tile.addView(text);
        TextView detail = new TextView(this);
        detail.setTextAppearance(R.style.QLCT_Body);
        detail.setText(description);
        tile.addView(detail);
        if (ratio != null) {
            ProgressBar progress = new ProgressBar(this, null, android.R.attr.progressBarStyleHorizontal);
            progress.setProgress((int) Math.max(0, Math.min(100, Math.round(ratio * 100))));
            progress.setProgressTintList(ColorStateList.valueOf(getColor(R.color.ql_primary)));
            tile.addView(progress);
        }
        MaterialButton edit = linkButton();
        edit.setText("Thao tác");
        edit.setContentDescription("Thao tác cho " + heading);
        edit.setOnClickListener(view -> action.run());
        tile.addView(edit, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        add(tile);
    }

    private void add(View view) {
        LinearLayout.LayoutParams layout = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        layout.topMargin = dp(8);
        content.addView(view, layout);
    }

    private int dp(int value) {
        return Math.round(value * getResources().getDisplayMetrics().density);
    }
}
