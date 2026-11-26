package com.example.qlct;

import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;

import androidx.test.ext.junit.runners.AndroidJUnit4;
import androidx.test.platform.app.InstrumentationRegistry;

import org.json.JSONObject;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;

import static org.junit.Assert.*;

@RunWith(AndroidJUnit4.class)
public class DailySpendingTest {
    private static final String FIRST = "2026-11-26";
    private static final String SECOND = "2026-11-27";
    private final Context context = InstrumentationRegistry.getInstrumentation().getTargetContext();
    private DbHelper db;
    private FinanceStore store, other;
    private long wallet, category, incomeCategory;

    @Before
    public void setup() {
        db = new DbHelper(context, null);
        db.getWritableDatabase().execSQL("INSERT INTO NguoiDung(MaNguoiDung,TenDangNhap,MatKhau) "
                + "VALUES(1,'daily-first','fixture'),(2,'daily-second','fixture')");
        store = new FinanceStore(db, 1);
        other = new FinanceStore(db, 2);
        wallet = store.saveWallet(0, "Cash", 0);
        category = store.saveCategory(0, "Food", 0);
        incomeCategory = store.saveCategory(0, "Salary", 1);
    }

    @After
    public void teardown() {
        db.close();
    }

    @Test
    public void combinesWalletsAndAllowsExactLimitAndSeparateDay() {
        assertNull(store.dailySpending(FIRST));
        store.setDailyLimit(100000.0);
        long bank = store.saveWallet(0, "Bank", 0);
        assertTrue(expense(0, 80000, FIRST));
        assertTrue(store.saveTransaction(0, 20000, "", FIRST, 0, category, bank));
        assertTrue(store.saveTransaction(0, 100000, "Income", FIRST, 1, incomeCategory, wallet));
        assertTrue(store.transfer(wallet, bank, 2000, FIRST, ""));
        assertEquals(100000, store.dailySpending(FIRST).spent, 0);
        assertEquals(0, store.dailySpending(FIRST).remaining(), 0);
        assertBlocked(() -> expense(0, 1, FIRST));
        assertTrue(expense(0, 99999, SECOND));
        assertEquals(1, store.dailySpending(SECOND).remaining(), 0);

        long otherWallet = other.saveWallet(0, "Other wallet", 0);
        long otherCategory = other.saveCategory(0, "Other expense", 0);
        assertNull(other.dailySpending(FIRST));
        assertTrue(other.saveTransaction(0, 200000, "", FIRST, 0, otherCategory, otherWallet));
        store.setDailyLimit(null);
        assertTrue(expense(0, 1, FIRST));
    }

    @Test
    public void grandfatheredExpensesCanDecreaseButNotIncreaseOrMoveToFullDay() {
        assertTrue(expense(0, 101, FIRST));
        long existing = lastExpenseId();
        store.setDailyLimit(100.0);
        assertTrue(expense(existing, 100.01, FIRST));
        assertBlocked(() -> expense(existing, 100.02, FIRST));
        assertTrue(expense(0, 60, SECOND));
        assertBlocked(() -> expense(existing, 50, SECOND));
        assertTrue(expense(existing, 40, SECOND));
        assertEquals(0, store.dailySpending(FIRST).spent, 0);
        assertEquals(100, store.dailySpending(SECOND).spent, 0);
    }

    @Test
    public void legacyUndatedAndDecimalBoundaries() {
        db.getWritableDatabase().execSQL("INSERT INTO GiaoDich(SoTien,Loai,MaDanhMuc,MaVi,MaNguoiDung) VALUES(50,0,?,?,1)",
                new Object[] {category, wallet});
        long dated = lastExpenseId();
        store.setDailyLimit(0.30);
        assertTrue(expense(dated, 50, null));
        assertBlocked(() -> expense(dated, 51, null));
        assertTrue(expense(0, 0.10, FIRST));
        assertTrue(expense(0, 0.20, FIRST));
        assertBlocked(() -> expense(0, 0.01, FIRST));
        assertBlocked(() -> expense(0, 0.001, FIRST));
    }

    @Test
    public void blockedRecurrenceKeepsDueDateAndDoesNotStopOtherRules() {
        store.setDailyLimit(100.0);
        assertTrue(expense(0, 90, FIRST));
        store.createRule("Blocked", 0, 11, wallet, category, FIRST);
        store.createRule("Income", 1, 10, wallet, incomeCategory, FIRST);
        assertEquals(1, store.runDueRules(FIRST));
        FinanceStore.Rule rule = store.rules().get(0);
        assertEquals(FIRST, rule.next);
        assertTrue(store.ruleBlockedByDailyLimit(rule, FIRST));
        assertEquals(0, store.runDueRules(FIRST));
        store.setDailyLimit(101.0);
        assertEquals(1, store.runDueRules(FIRST));
        assertEquals(0, store.runDueRules(FIRST));
        assertEquals(101, store.dailySpending(FIRST).spent, 0);
    }

    @Test
    public void backupNewVersionCarriesLimitAndOldVersionKeepsSetting() throws Exception {
        store.setDailyLimit(120.50);
        JSONObject backup = new FinanceArchive(store).createBackup();
        FinanceArchive target = new FinanceArchive(other);
        other.setDailyLimit(50.0);
        JSONObject legacy = new JSONObject(backup.toString());
        legacy.put("version", 1);
        legacy.remove("daily_limit");
        target.restore(legacy.toString());
        assertEquals(50, other.dailySpending(FIRST).limit, 0);
        target.restore(backup.toString());
        assertEquals(120.50, other.dailySpending(FIRST).limit, 0);
        store.setDailyLimit(null);
        target.restore(new FinanceArchive(store).createBackup().toString());
        assertNull(other.dailySpending(FIRST));
    }

    @Test
    public void upgradesVersionTwoAndKeepsExistingTransactions() {
        String name = "daily-spending-v2-test.db";
        context.deleteDatabase(name);
        try {
            try (DbHelper previous = new DbHelper(context, name)) {
                SQLiteDatabase sqlite = previous.getWritableDatabase();
                sqlite.execSQL("INSERT INTO NguoiDung(MaNguoiDung,TenDangNhap,MatKhau) VALUES(1,'v2','fixture')");
                sqlite.execSQL("INSERT INTO GiaoDich(SoTien,NgayThang,Loai,MaNguoiDung) VALUES(101,'2026-11-26',0,1)");
                sqlite.execSQL("DROP TABLE HanMucNgay");
                sqlite.setVersion(2);
            }
            try (DbHelper upgraded = new DbHelper(context, name)) {
                FinanceStore result = new FinanceStore(upgraded, 1);
                assertNull(result.dailySpending(FIRST));
                result.setDailyLimit(100.0);
                assertEquals(3, upgraded.getReadableDatabase().getVersion());
                assertEquals(101, result.dailySpending(FIRST).spent, 0);
            }
        } finally {
            context.deleteDatabase(name);
        }
    }

    private boolean expense(long id, double amount, String date) {
        return store.saveTransaction(id, amount, "Expense", date, 0, category, wallet);
    }

    private long lastExpenseId() {
        try (Cursor row = store.history(0, 0, 0, "")) {
            assertTrue(row.moveToFirst());
            return row.getLong(4);
        }
    }

    private static void assertBlocked(Runnable operation) {
        try {
            operation.run();
            fail("Expense should have been blocked");
        } catch (FinanceStore.DailyLimitExceeded expected) {
            // Expected rejection by the same policy used for recurring expenses.
        }
    }
}
