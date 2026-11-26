package com.example.qlct;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.DatabaseUtils;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;

import java.util.ArrayList;
import java.util.List;

public class DbHelper extends SQLiteOpenHelper {
    public static final String TEN_FILE_CSDL = "QuanLyChiTieu.db";
    public static final int PHIEN_BAN = 3;
    private final Context context;

    public DbHelper(Context context) {
        this(context, TEN_FILE_CSDL);
    }

    DbHelper(Context context, String databaseName) {
        super(context, databaseName, null, PHIEN_BAN);
        this.context = context.getApplicationContext();
    }

    @Override
    public void onConfigure(SQLiteDatabase db) {
        DatabaseUtils.longForQuery(db, "PRAGMA secure_delete = ON", null);
    }

    @Override
    public void onCreate(SQLiteDatabase db) {
        db.execSQL("CREATE TABLE NguoiDung (MaNguoiDung INTEGER PRIMARY KEY AUTOINCREMENT, "
                + "TenDangNhap TEXT NOT NULL UNIQUE, MatKhau TEXT NOT NULL, HoTen TEXT)");
        db.execSQL("CREATE TABLE DanhMuc (MaDanhMuc INTEGER PRIMARY KEY AUTOINCREMENT, "
                + "TenDanhMuc TEXT NOT NULL, LoaiDanhMuc INTEGER, MaNguoiDung INTEGER, An INTEGER NOT NULL DEFAULT 0)");
        db.execSQL("CREATE TABLE Vi (MaVi INTEGER PRIMARY KEY AUTOINCREMENT, TenVi TEXT NOT NULL, "
                + "SoDuHienTai REAL DEFAULT 0, MaNguoiDung INTEGER, SoDuDauKy REAL NOT NULL DEFAULT 0, An INTEGER NOT NULL DEFAULT 0)");
        db.execSQL("CREATE TABLE GiaoDich (MaGiaoDich INTEGER PRIMARY KEY AUTOINCREMENT, SoTien REAL NOT NULL, "
                + "GhiChu TEXT, NgayThang TEXT, Loai INTEGER, MaDanhMuc INTEGER, MaVi INTEGER, MaNguoiDung INTEGER)");
        createFinanceTables(db);
        createDailyLimitTable(db);
    }

    private void createDailyLimitTable(SQLiteDatabase db) {
        db.execSQL("CREATE TABLE HanMucNgay (owner INTEGER PRIMARY KEY REFERENCES NguoiDung(MaNguoiDung), "
                + "limit_amount REAL NOT NULL CHECK(limit_amount>0))");
    }

    private void createFinanceTables(SQLiteDatabase db) {
        db.execSQL("CREATE TABLE ChuyenVi (id INTEGER PRIMARY KEY AUTOINCREMENT, owner INTEGER NOT NULL, "
                + "source INTEGER NOT NULL, target INTEGER NOT NULL, amount REAL NOT NULL, date TEXT NOT NULL, note TEXT NOT NULL)");
        db.execSQL("CREATE TABLE NganSach (id INTEGER PRIMARY KEY AUTOINCREMENT, owner INTEGER NOT NULL, "
                + "category INTEGER NOT NULL, month TEXT NOT NULL, amount REAL NOT NULL, UNIQUE(owner, category, month))");
        db.execSQL("CREATE TABLE DinhKy (id INTEGER PRIMARY KEY AUTOINCREMENT, owner INTEGER NOT NULL, "
                + "title TEXT NOT NULL, type INTEGER NOT NULL, amount REAL NOT NULL, wallet INTEGER NOT NULL, "
                + "category INTEGER NOT NULL, anchor INTEGER NOT NULL, next_due TEXT NOT NULL, active INTEGER NOT NULL)");
        db.execSQL("CREATE TABLE MucTieu (id INTEGER PRIMARY KEY AUTOINCREMENT, owner INTEGER NOT NULL, "
                + "title TEXT NOT NULL, amount REAL NOT NULL, deadline TEXT)");
        db.execSQL("CREATE TABLE DongGop (id INTEGER PRIMARY KEY AUTOINCREMENT, owner INTEGER NOT NULL, "
                + "goal INTEGER NOT NULL, amount REAL NOT NULL, date TEXT NOT NULL)");
        db.execSQL("CREATE INDEX finance_transactions_date ON GiaoDich(MaNguoiDung, NgayThang, Loai)");
        db.execSQL("CREATE INDEX finance_transactions_wallet ON GiaoDich(MaNguoiDung, MaVi)");
        db.execSQL("CREATE INDEX finance_transfers_owner ON ChuyenVi(owner)");
        db.execSQL("CREATE INDEX finance_rules_due ON DinhKy(owner, active, next_due)");
        db.execSQL("CREATE INDEX finance_contributions_goal ON DongGop(owner, goal)");
    }

    @Override
    public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {
        if (oldVersion < 2) {
            db.execSQL("ALTER TABLE DanhMuc ADD COLUMN MaNguoiDung INTEGER");
            db.execSQL("ALTER TABLE DanhMuc ADD COLUMN An INTEGER NOT NULL DEFAULT 0");
            db.execSQL("ALTER TABLE Vi ADD COLUMN SoDuDauKy REAL NOT NULL DEFAULT 0");
            db.execSQL("ALTER TABLE Vi ADD COLUMN An INTEGER NOT NULL DEFAULT 0");
            createFinanceTables(db);

            List<Long> accounts = new ArrayList<>();
            try (Cursor rows = db.rawQuery("SELECT MaNguoiDung, MatKhau FROM NguoiDung ORDER BY MaNguoiDung", null)) {
                while (rows.moveToNext()) {
                    long id = rows.getLong(0);
                    db.execSQL("UPDATE NguoiDung SET MatKhau=? WHERE MaNguoiDung=?",
                            new Object[] {PasswordHash.encode(rows.getString(1)), id});
                    accounts.add(id);
                }
            }
            if (!accounts.isEmpty()) {
                claimLegacyData(db, accounts.get(0));
                for (long account : accounts) {
                    seedDefaults(db, account);
                }
            }
        }
        if (oldVersion < 3) {
            createDailyLimitTable(db);
        }
    }

    private void claimLegacyData(SQLiteDatabase db, long firstAccount) {
        db.execSQL("UPDATE GiaoDich SET MaNguoiDung=? WHERE MaNguoiDung IS NULL "
                + "OR MaNguoiDung NOT IN (SELECT MaNguoiDung FROM NguoiDung)", new Object[] {firstAccount});
        db.execSQL("UPDATE Vi SET MaNguoiDung=? WHERE MaNguoiDung IS NULL "
                + "OR MaNguoiDung NOT IN (SELECT MaNguoiDung FROM NguoiDung)", new Object[] {firstAccount});
        db.execSQL("UPDATE DanhMuc SET MaNguoiDung=? WHERE MaNguoiDung IS NULL", new Object[] {firstAccount});
        remapLegacyLinks(db, "Vi", "MaVi", "TenVi");
        remapLegacyLinks(db, "DanhMuc", "MaDanhMuc", "TenDanhMuc, LoaiDanhMuc");
        db.execSQL("UPDATE GiaoDich SET MaVi=NULL WHERE NOT EXISTS "
                + "(SELECT 1 FROM Vi WHERE Vi.MaVi=GiaoDich.MaVi AND Vi.MaNguoiDung=GiaoDich.MaNguoiDung)");
        db.execSQL("UPDATE GiaoDich SET MaDanhMuc=NULL WHERE NOT EXISTS "
                + "(SELECT 1 FROM DanhMuc WHERE DanhMuc.MaDanhMuc=GiaoDich.MaDanhMuc "
                + "AND DanhMuc.MaNguoiDung=GiaoDich.MaNguoiDung AND DanhMuc.LoaiDanhMuc=GiaoDich.Loai)");
    }

    private void remapLegacyLinks(SQLiteDatabase db, String table, String idColumn, String columns) {
        List<long[]> links = new ArrayList<>();
        String sql = "SELECT DISTINCT g.MaNguoiDung, r." + idColumn + " FROM GiaoDich g JOIN " + table
                + " r ON r." + idColumn + "=g." + idColumn + " WHERE r.MaNguoiDung<>g.MaNguoiDung";
        try (Cursor rows = db.rawQuery(sql, null)) {
            while (rows.moveToNext()) {
                links.add(new long[] {rows.getLong(0), rows.getLong(1)});
            }
        }
        for (long[] link : links) {
            long owner = link[0];
            long oldId = link[1];
            db.execSQL("INSERT INTO " + table + " (" + columns + ", MaNguoiDung) SELECT "
                    + columns + ", ? FROM " + table + " WHERE " + idColumn + "=?", new Object[] {owner, oldId});
            long newId = DatabaseUtils.longForQuery(db, "SELECT last_insert_rowid()", null);
            db.execSQL("UPDATE GiaoDich SET " + idColumn + "=? WHERE MaNguoiDung=? AND " + idColumn + "=?",
                    new Object[] {newId, owner, oldId});
        }
    }

    private void seedDefaults(SQLiteDatabase db, long owner) {
        for (String wallet : new String[] {"Tiền mặt", "Thẻ ATM"}) {
            db.execSQL("INSERT INTO Vi(TenVi, MaNguoiDung) SELECT ?, ? WHERE NOT EXISTS "
                    + "(SELECT 1 FROM Vi WHERE MaNguoiDung=? AND TenVi=?)", new Object[] {wallet, owner, owner, wallet});
        }
        seedCategories(db, owner, 0, R.array.categories_array);
        seedCategories(db, owner, 1, R.array.income_categories_array);
    }

    private void seedCategories(SQLiteDatabase db, long owner, int type, int names) {
        for (String name : context.getResources().getStringArray(names)) {
            db.execSQL("INSERT INTO DanhMuc(TenDanhMuc, LoaiDanhMuc, MaNguoiDung) SELECT ?, ?, ? WHERE NOT EXISTS "
                    + "(SELECT 1 FROM DanhMuc WHERE MaNguoiDung=? AND LoaiDanhMuc=? AND TenDanhMuc=?)",
                    new Object[] {name, type, owner, owner, type, name});
        }
    }

    long authenticate(String username, String password) {
        try (Cursor row = getReadableDatabase().rawQuery(
                "SELECT MaNguoiDung, MatKhau FROM NguoiDung WHERE TenDangNhap=?", new String[] {username})) {
            return row.moveToFirst() && PasswordHash.verify(password, row.getString(1)) ? row.getLong(0) : -1;
        }
    }

    public boolean insertUser(String username, String password, String name) {
        SQLiteDatabase db = getWritableDatabase();
        ContentValues values = new ContentValues();
        values.put("TenDangNhap", username);
        values.put("MatKhau", PasswordHash.encode(password));
        values.put("HoTen", name);
        db.beginTransaction();
        try {
            long owner = db.insertWithOnConflict("NguoiDung", null, values, SQLiteDatabase.CONFLICT_IGNORE);
            if (owner < 0) {
                return false;
            }
            if (DatabaseUtils.longForQuery(db, "SELECT COUNT(*) FROM NguoiDung", null) == 1) {
                claimLegacyData(db, owner);
            }
            seedDefaults(db, owner);
            db.setTransactionSuccessful();
            return true;
        } finally {
            db.endTransaction();
        }
    }

    boolean updateHoTen(long owner, String name) {
        ContentValues values = new ContentValues();
        values.put("HoTen", name);
        return getWritableDatabase().update("NguoiDung", values, "MaNguoiDung=?",
                new String[] {String.valueOf(owner)}) == 1;
    }

    String getHoTen(long owner) {
        try (Cursor row = getReadableDatabase().rawQuery(
                "SELECT HoTen FROM NguoiDung WHERE MaNguoiDung=?", new String[] {String.valueOf(owner)})) {
            return row.moveToFirst() ? row.getString(0) : null;
        }
    }

    boolean changePassword(long owner, String current, String next) {
        SQLiteDatabase db = getWritableDatabase();
        String[] selection = {String.valueOf(owner)};
        String existing;
        try (Cursor row = db.rawQuery("SELECT MatKhau FROM NguoiDung WHERE MaNguoiDung=?", selection)) {
            if (!row.moveToFirst() || !PasswordHash.verify(current, row.getString(0))) {
                return false;
            }
            existing = row.getString(0);
        }
        ContentValues values = new ContentValues();
        values.put("MatKhau", PasswordHash.encode(next));
        return db.update("NguoiDung", values, "MaNguoiDung=? AND MatKhau=?",
                new String[] {selection[0], existing}) == 1;
    }
}
