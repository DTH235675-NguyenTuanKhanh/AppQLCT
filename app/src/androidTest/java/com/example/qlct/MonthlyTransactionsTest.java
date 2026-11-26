package com.example.qlct;

import android.content.ContentValues;
import android.database.Cursor;
import android.database.DatabaseUtils;
import android.database.sqlite.SQLiteDatabase;

import androidx.test.ext.junit.runners.AndroidJUnit4;
import androidx.test.platform.app.InstrumentationRegistry;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

@RunWith(AndroidJUnit4.class)
public class MonthlyTransactionsTest {
    private DbHelper helper;
    private FinanceStore store;
    private SQLiteDatabase database;

    @Before
    public void openDatabase() {
        helper = new DbHelper(InstrumentationRegistry.getInstrumentation().getTargetContext(), null);
        database = helper.getWritableDatabase();
        database.execSQL("INSERT INTO NguoiDung(MaNguoiDung,TenDangNhap,MatKhau) VALUES(1,'monthly-test','fixture')");
        store = new FinanceStore(helper, 1);
        store.saveWallet(0, "Tiền mặt", 0);
        store.saveCategory(0, "Ăn uống", 0);
    }

    @After
    public void closeDatabase() {
        helper.close();
    }

    @Test
    public void monthQueryRespectsBoundariesAndKeepsUndatedHistory() {
        rawInsert("2024-01-31", 10, 0, 1);
        rawInsert("2024-02-01", 20, 0, 1);
        rawInsert("2024-02-29", 30, 0, 1);
        rawInsert("2024-02-20", 100, 1, null);
        rawInsert("2024-03-01", 40, 0, 1);
        rawInsert("2024-02-30", 80, 0, 1);
        rawInsert("2024-02-05 00:00:00", 90, 0, 1);
        rawInsert(null, 70, 0, 1);
        rawInsert("2024-12-31", 11, 0, 1);
        rawInsert("2025-01-01", 12, 0, 1);

        assertEquals(DbHelper.PHIEN_BAN, database.getVersion());
        assertTotals("2024-02-01", 100, 50);
        assertTotals("2024-01-01", 0, 10);
        assertTotals("2024-03-01", 0, 40);
        assertTotals("2024-12-01", 0, 11);
        assertTotals("2025-01-01", 0, 12);
        assertTotals("2025-02-01", 0, 0);
        assertEquals(3L, store.undatedCount());
        assertEquals(-263, store.balance(), 0.001);

        try (Cursor history = store.history(0, 0, 0, "")) {
            assertEquals(9, history.getCount());
            assertTrue(history.moveToFirst());
            assertEquals("2025-01-01", history.getString(6));
            assertTrue(history.moveToLast());
            assertNull(history.getString(6));
        }
    }

    @Test
    public void assigningOrMovingDateDoesNotApplyAmountToWalletTwice() {
        rawInsert(null, 125, 0, 1);
        long id = DatabaseUtils.longForQuery(database, "SELECT MaGiaoDich FROM GiaoDich", null);

        assertTrue(store.saveTransaction(id, 125, "Ghi chú đã sửa", null, 0, 1, 1));
        assertEquals(1L, store.undatedCount());
        assertTotals("2024-02-01", 0, 0);

        assertTrue(store.saveTransaction(id, 125, "Ghi chú đã sửa", "2024-02-29", 0, 1, 1));
        assertTotals("2024-02-01", 0, 125);
        assertTrue(store.saveTransaction(id, 125, "Ghi chú đã sửa", "2024-03-01", 0, 1, 1));
        assertTotals("2024-02-01", 0, 0);
        assertTotals("2024-03-01", 0, 125);
        assertEquals(0L, store.undatedCount());
        assertEquals(-125, store.balance(), 0.001);
        assertEquals(-125, store.wallets(false).get(0).amount, 0.001);
    }

    private void assertTotals(String month, double income, double expense) {
        double[] sums = new double[2];
        try (Cursor rows = store.monthlyCategories(month, TransactionDates.offsetMonth(month, 1))) {
            while (rows.moveToNext()) {
                sums[rows.getInt(0)] += rows.getDouble(2);
            }
        }
        assertEquals(income, sums[1], 0.001);
        assertEquals(expense, sums[0], 0.001);
    }

    private void rawInsert(String date, double amount, int type, Integer category) {
        database.insertOrThrow("GiaoDich", null, values(date, amount, type, category));
    }

    private ContentValues values(String date, double amount, int type, Integer category) {
        ContentValues values = new ContentValues();
        values.put("NgayThang", date);
        values.put("SoTien", amount);
        values.put("Loai", type);
        values.put("MaDanhMuc", category);
        values.put("MaVi", 1);
        values.put("MaNguoiDung", 1);
        return values;
    }
}
