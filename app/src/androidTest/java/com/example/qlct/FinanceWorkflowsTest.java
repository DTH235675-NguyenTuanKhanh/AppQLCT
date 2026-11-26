package com.example.qlct;

import android.content.Context;
import android.database.Cursor;
import android.database.DatabaseUtils;
import android.database.sqlite.SQLiteDatabase;

import androidx.test.ext.junit.runners.AndroidJUnit4;
import androidx.test.platform.app.InstrumentationRegistry;

import org.json.JSONObject;
import org.junit.Test;
import org.junit.runner.RunWith;

import java.io.StringWriter;

import static org.junit.Assert.*;

@RunWith(AndroidJUnit4.class)
public class FinanceWorkflowsTest {
    private final Context context = InstrumentationRegistry.getInstrumentation().getTargetContext();

    @Test
    public void upgradeKeepsLegacyDataAndReplacesPlaintextPasswords() {
        String name = "finance-migration-test.db";
        context.deleteDatabase(name);
        try {
            try (SQLiteDatabase old = context.openOrCreateDatabase(name, Context.MODE_PRIVATE, null)) {
                old.execSQL("CREATE TABLE NguoiDung (MaNguoiDung INTEGER PRIMARY KEY, TenDangNhap TEXT UNIQUE, MatKhau TEXT, HoTen TEXT)");
                old.execSQL("CREATE TABLE DanhMuc (MaDanhMuc INTEGER PRIMARY KEY, TenDanhMuc TEXT, LoaiDanhMuc INTEGER)");
                old.execSQL("CREATE TABLE Vi (MaVi INTEGER PRIMARY KEY, TenVi TEXT, SoDuHienTai REAL, MaNguoiDung INTEGER)");
                old.execSQL("CREATE TABLE GiaoDich (MaGiaoDich INTEGER PRIMARY KEY, SoTien REAL, GhiChu TEXT, NgayThang TEXT, Loai INTEGER, MaDanhMuc INTEGER, MaVi INTEGER, MaNguoiDung INTEGER)");
                old.execSQL("INSERT INTO NguoiDung VALUES (1,'legacy','pass123','Legacy'), (2,'second','pass456','Second')");
                old.execSQL("INSERT INTO Vi VALUES (1,'Tiền mặt',999,NULL)");
                old.execSQL("INSERT INTO DanhMuc VALUES (1,'Chi tiêu',0)");
                old.execSQL("INSERT INTO GiaoDich VALUES (7,100,'dated','2024-02-29',0,1,1,1), (9,20,'older',NULL,0,1,1,1)");
                old.setVersion(1);
            }
            try (DbHelper db = new DbHelper(context, name)) {
                assertEquals(-1, db.authenticate("legacy", "wrong"));
                assertEquals(1, db.authenticate("legacy", "pass123"));
                assertEquals(2, db.authenticate("second", "pass456"));
                assertNotEquals("pass123", DatabaseUtils.stringForQuery(db.getReadableDatabase(),
                        "SELECT MatKhau FROM NguoiDung WHERE MaNguoiDung=1", null));
                FinanceStore first = new FinanceStore(db, 1);
                FinanceStore second = new FinanceStore(db, 2);
                assertEquals(-120, first.balance(), 0.001);
                assertEquals(0, second.balance(), 0.001);
                assertFalse(second.deleteTransaction(7));
                try (Cursor history = first.history(null, 0, 0, "")) {
                    assertTrue(history.moveToFirst());
                    assertEquals(7, history.getLong(4));
                    assertEquals("2024-02-29", history.getString(6));
                    assertTrue(history.moveToNext());
                    assertNull(history.getString(6));
                }
                assertTrue(first.deleteTransaction(9));
                assertEquals(-100, first.wallets(false).get(0).amount, 0.001);
            }
        } finally {
            context.deleteDatabase(name);
        }
    }

    @Test
    public void transfersBudgetsRecurringAndSavingsStayConsistentAcrossRestore() throws Exception {
        try (DbHelper db = new DbHelper(context, null)) {
            assertTrue(db.insertUser("first", "pass123", "First"));
            assertTrue(db.insertUser("second", "pass456", "Second"));
            FinanceStore first = new FinanceStore(db, 1);
            FinanceStore second = new FinanceStore(db, 2);
            long cash = first.saveWallet(0, "A", 1000);
            long bank = first.saveWallet(0, "B", 0);
            long category = first.saveCategory(0, "Custom expense", 0);
            long otherWallet = second.wallets(false).get(0).id;

            assertTrue(first.saveTransaction(0, 80, "Formula = example", "2024-02-01", 0, category, cash));
            assertFalse(first.saveTransaction(0, 80, "", "2024-02-01", 0, category, otherWallet));
            assertTrue(first.transfer(cash, bank, 200, "2024-02-01", "internal"));
            assertFalse(first.transfer(cash, otherWallet, 20, "2024-02-01", "blocked"));
            assertEquals(920, first.balance(), 0.001);
            try (Cursor daily = first.history(0, cash, category, "FORMULA")) {
                assertTrue(daily.moveToFirst());
                long expense = daily.getLong(4);
                assertFalse(second.saveTransaction(expense, 80, "", "2024-02-01", 0,
                        second.categories(0, true).get(0).id, otherWallet));
            }
            try (Cursor transfers = first.history(null, bank, 0, "internal")) {
                assertEquals(1, transfers.getCount());
                assertTrue(transfers.moveToFirst());
                assertEquals(2, transfers.getInt(5));
            }
            first.saveBudget(category, "2024-02-01", 100);
            assertEquals(1, first.budgetAlertCount("2024-02-01"));
            assertEquals(0, first.budgetAlertCount("2024-03-01"));

            first.createRule("Monthly", 0, 10, cash, category, "2024-01-31");
            assertEquals(2, first.runDueRules("2024-02-29"));
            assertEquals(0, first.runDueRules("2024-02-29"));
            assertEquals("2024-03-31", first.rules().get(0).next);
            long goal = first.createGoal("Holiday", 100, null);
            first.contribute(goal, 25, "2024-02-01");
            first.contribute(goal, 75, "2024-02-28");
            assertEquals(100, first.goals().get(0).saved, 0.001);
            assertEquals(900, first.balance(), 0.001);

            assertTrue(first.saveTransaction(0, 5, "=1+1, \"literal\"", "2024-02-15", 1,
                    first.categories(1, true).get(0).id, cash));
            FinanceArchive original = new FinanceArchive(first);
            StringWriter csv = new StringWriter();
            original.writeCsv(csv);
            assertTrue(csv.toString().startsWith("\ufeffNgày,Loại"));
            assertTrue(csv.toString().contains("\"Ghi: =1+1, \"\"literal\"\"\""));
            assertTrue(csv.toString().contains("Chuyển ví"));
            String archive = original.createBackup().toString();
            assertFalse(archive.contains("MatKhau"));
            FinanceArchive target = new FinanceArchive(second);
            target.restore(archive);
            target.restore(archive);
            assertEquals(905, second.balance(), 0.001);
            assertEquals(100, second.goals().get(0).saved, 0.001);
            assertEquals("2024-03-31", second.rules().get(0).next);
            try {
                target.restore(new JSONObject(archive).put("version", 999).toString());
                fail("Unsupported backup should fail");
            } catch (IllegalArgumentException expected) {
                assertEquals(905, second.balance(), 0.001);
            }
            JSONObject invalidReference = new JSONObject(archive);
            invalidReference.getJSONArray("transfers").getJSONObject(0).put("target", Long.MAX_VALUE);
            try {
                target.restore(invalidReference.toString());
                fail("Missing wallet should fail and roll back partial restore");
            } catch (IllegalArgumentException expected) {
                assertEquals(905, second.balance(), 0.001);
                assertEquals(100, second.goals().get(0).saved, 0.001);
            }
        }
    }
}
