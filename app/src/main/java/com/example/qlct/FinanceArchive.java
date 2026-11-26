package com.example.qlct;

import android.content.ContentValues;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;

final class FinanceArchive {
    private static final int VERSION = 2;
    private static final int MAX_BACKUP_CHARS = 10_000_000;
    private static final int MAX_ROWS = 150_000;
    private static final String FORMAT = "qlct-finance";
    private static final Table WALLETS = new Table("wallets", "Vi", "MaNguoiDung", "MaVi", "TenVi", "SoDuDauKy", "An");
    private static final Table CATEGORIES = new Table("categories", "DanhMuc", "MaNguoiDung", "MaDanhMuc", "TenDanhMuc", "LoaiDanhMuc", "An");
    private static final Table TRANSACTIONS = new Table("transactions", "GiaoDich", "MaNguoiDung", "MaGiaoDich",
            "SoTien", "GhiChu", "NgayThang", "Loai", "MaDanhMuc", "MaVi");
    private static final Table TRANSFERS = new Table("transfers", "ChuyenVi", "owner", "id", "source", "target", "amount", "date", "note");
    private static final Table BUDGETS = new Table("budgets", "NganSach", "owner", "id", "category", "month", "amount");
    private static final Table RULES = new Table("rules", "DinhKy", "owner", "id", "title", "type", "amount",
            "wallet", "category", "anchor", "next_due", "active");
    private static final Table GOALS = new Table("goals", "MucTieu", "owner", "id", "title", "amount", "deadline");
    private static final Table CONTRIBUTIONS = new Table("contributions", "DongGop", "owner", "id", "goal", "amount", "date");
    private static final Table[] TABLES = {WALLETS, CATEGORIES, TRANSACTIONS, TRANSFERS, BUDGETS, RULES, GOALS, CONTRIBUTIONS};
    private final FinanceStore store;

    FinanceArchive(FinanceStore store) {
        this.store = store;
    }

    JSONObject createBackup() throws JSONException {
        SQLiteDatabase db = store.helper.getWritableDatabase();
        JSONObject result = new JSONObject().put("format", FORMAT).put("version", VERSION);
        // Keep the rows of all tables on the same SQLite snapshot.
        db.beginTransactionNonExclusive();
        try {
            Double limit = store.dailyLimit(db);
            result.put("daily_limit", limit == null ? JSONObject.NULL : limit);
            int total = 0;
            for (Table table : TABLES) {
                JSONArray array = new JSONArray();
                try (Cursor rows = db.query(table.databaseName, table.columns, table.ownerColumn + "=?",
                        store.args(), null, null, table.columns[0])) {
                    while (rows.moveToNext()) {
                        require(++total <= MAX_ROWS);
                        JSONObject row = new JSONObject();
                        for (int index = 0; index < table.columns.length; index++) {
                            String key = table.columns[index];
                            Object value;
                            switch (rows.getType(index)) {
                                case Cursor.FIELD_TYPE_INTEGER:
                                    value = rows.getLong(index);
                                    break;
                                case Cursor.FIELD_TYPE_FLOAT:
                                    value = rows.getDouble(index);
                                    break;
                                case Cursor.FIELD_TYPE_STRING:
                                    value = key.equals("NgayThang") ? TransactionDates.validDate(rows.getString(index))
                                            : rows.getString(index);
                                    break;
                                default:
                                    value = null;
                            }
                            row.put(key, value == null ? JSONObject.NULL : value);
                        }
                        array.put(row);
                    }
                }
                result.put(table.key, array);
            }
            require(result.toString().length() <= MAX_BACKUP_CHARS);
            db.setTransactionSuccessful();
            return result;
        } finally {
            db.endTransaction();
        }
    }

    static String readBackup(InputStream input) throws IOException {
        if (input == null) {
            throw new IOException("No backup file");
        }
        try (BufferedReader reader = new BufferedReader(new InputStreamReader(input, StandardCharsets.UTF_8))) {
            StringBuilder content = new StringBuilder();
            char[] buffer = new char[8192];
            int count;
            while ((count = reader.read(buffer)) != -1) {
                if (content.length() + count > MAX_BACKUP_CHARS) {
                    throw new IOException("Backup size");
                }
                content.append(buffer, 0, count);
            }
            return content.toString();
        }
    }

    void restore(String json) throws JSONException {
        JSONObject backup = new JSONObject(json);
        require(json.length() <= MAX_BACKUP_CHARS && FORMAT.equals(backup.optString("format")));
        long version = integer(backup, "version", 1, VERSION);
        Double dailyLimit = version < 2 || backup.get("daily_limit") == JSONObject.NULL
                ? null : amount(backup, "daily_limit", true);
        Map<Table, JSONArray> tables = new HashMap<>();
        int totalRows = 0;
        for (Table table : TABLES) {
            JSONArray rows = backup.getJSONArray(table.key);
            totalRows += rows.length();
            require(totalRows <= MAX_ROWS);
            tables.put(table, rows);
        }

        SQLiteDatabase db = store.helper.getWritableDatabase();
        db.beginTransaction();
        try {
            for (int index = TABLES.length - 1; index >= 0; index--) {
                Table table = TABLES[index];
                db.delete(table.databaseName, table.ownerColumn + "=?", store.args());
            }
            Map<Long, Long> wallets = new HashMap<>();
            Map<Long, Long> categories = new HashMap<>();
            Map<Long, Integer> categoryTypes = new HashMap<>();
            Map<Long, Long> goals = new HashMap<>();
            for (Table table : TABLES) {
                JSONArray rows = tables.get(table);
                Map<Long, Boolean> seen = new HashMap<>();
                for (int index = 0; index < rows.length(); index++) {
                    JSONObject row = rows.getJSONObject(index);
                    long originalId = integer(row, table.columns[0], 1, Long.MAX_VALUE);
                    require(seen.put(originalId, true) == null);
                    ContentValues values = new ContentValues();
                    values.put(table.ownerColumn, store.owner);
                    if (table == WALLETS) {
                        values.put("TenVi", name(row, "TenVi"));
                        values.put("SoDuDauKy", amount(row, "SoDuDauKy", false));
                        values.put("An", (int) integer(row, "An", 0, 1));
                        wallets.put(originalId, db.insertOrThrow(table.databaseName, null, values));
                        continue;
                    }
                    if (table == CATEGORIES) {
                        int type = (int) integer(row, "LoaiDanhMuc", 0, 1);
                        values.put("TenDanhMuc", name(row, "TenDanhMuc"));
                        values.put("LoaiDanhMuc", type);
                        values.put("An", (int) integer(row, "An", 0, 1));
                        categoryTypes.put(originalId, type);
                        categories.put(originalId, db.insertOrThrow(table.databaseName, null, values));
                        continue;
                    }
                    if (table == GOALS) {
                        values.put("title", name(row, "title"));
                        values.put("amount", amount(row, "amount", true));
                        values.put("deadline", date(row, "deadline", true));
                        goals.put(originalId, db.insertOrThrow(table.databaseName, null, values));
                        continue;
                    }
                    if (table == TRANSACTIONS) {
                        int type = (int) integer(row, "Loai", 0, 1);
                        Long oldCategory = optionalId(row, "MaDanhMuc");
                        double legacyAmount = numeric(row, "SoTien");
                        require(legacyAmount > 0);
                        values.put("SoTien", legacyAmount);
                        values.put("GhiChu", text(row, "GhiChu", true));
                        values.put("NgayThang", date(row, "NgayThang", true));
                        values.put("Loai", type);
                        values.put("MaDanhMuc", oldCategory == null ? null : categoryId(categories, categoryTypes, oldCategory, type));
                        values.put("MaVi", optionalReference(row, "MaVi", wallets));
                    } else if (table == TRANSFERS) {
                        long source = reference(wallets, integer(row, "source", 1, Long.MAX_VALUE));
                        long target = reference(wallets, integer(row, "target", 1, Long.MAX_VALUE));
                        require(source != target);
                        values.put("source", source);
                        values.put("target", target);
                        values.put("amount", amount(row, "amount", true));
                        values.put("date", date(row, "date", false));
                        values.put("note", text(row, "note", false));
                    } else if (table == BUDGETS) {
                        String month = date(row, "month", false);
                        require(FinanceStore.validMonth(month));
                        values.put("category", categoryId(categories, categoryTypes, integer(row, "category", 1, Long.MAX_VALUE), 0));
                        values.put("month", month);
                        values.put("amount", amount(row, "amount", true));
                    } else if (table == RULES) {
                        int type = (int) integer(row, "type", 0, 1);
                        values.put("title", name(row, "title"));
                        values.put("type", type);
                        values.put("amount", amount(row, "amount", true));
                        values.put("wallet", reference(wallets, integer(row, "wallet", 1, Long.MAX_VALUE)));
                        values.put("category", categoryId(categories, categoryTypes, integer(row, "category", 1, Long.MAX_VALUE), type));
                        values.put("anchor", (int) integer(row, "anchor", 1, 31));
                        values.put("next_due", date(row, "next_due", false));
                        values.put("active", (int) integer(row, "active", 0, 1));
                    } else if (table == CONTRIBUTIONS) {
                        values.put("goal", reference(goals, integer(row, "goal", 1, Long.MAX_VALUE)));
                        values.put("amount", amount(row, "amount", true));
                        values.put("date", date(row, "date", false));
                    }
                    db.insertOrThrow(table.databaseName, null, values);
                }
            }
            db.execSQL("UPDATE DinhKy SET active=0 WHERE owner=? AND "
                    + "(wallet IN (SELECT MaVi FROM Vi WHERE MaNguoiDung=? AND An=1) "
                    + "OR category IN (SELECT MaDanhMuc FROM DanhMuc WHERE MaNguoiDung=? AND An=1))",
                    new Object[] {store.owner, store.owner, store.owner});
            if (version >= 2) {
                store.setDailyLimit(dailyLimit);
            }
            db.setTransactionSuccessful();
        } finally {
            db.endTransaction();
        }
    }

    void writeCsv(Writer writer) throws IOException {
        writer.write("\ufeffNgày,Loại,Số tiền (VND),Danh mục,Ví,Ví nhận,Ghi chú\r\n");
        try (Cursor rows = store.history(null, 0, 0, "")) {
            while (rows.moveToNext()) {
                int type = rows.getInt(5);
                writer.write(csv(rows.getString(6)) + "," + csv(type == 2 ? "Chuyển ví" : type == 1 ? "Thu nhập" : "Chi tiêu")
                        + "," + Double.toString(rows.getDouble(0)) + "," + csv(rows.getString(2)) + ","
                        + csv(rows.getString(3)) + "," + csv(rows.getString(9)) + "," + csv(rows.getString(1)) + "\r\n");
            }
        }
    }

    private static String csv(String value) {
        if (value == null) {
            return "\"\"";
        }
        int index = 0;
        while (index < value.length() && (Character.isWhitespace(value.charAt(index))
                || Character.isSpaceChar(value.charAt(index)) || Character.isIdentifierIgnorable(value.charAt(index))
                || value.charAt(index) == '\ufeff')) {
            index++;
        }
        if ((!value.isEmpty() && "\t\r\n".indexOf(value.charAt(0)) >= 0)
                || (index < value.length() && "=+-@＝＋－＠".indexOf(value.charAt(index)) >= 0)) {
            value = "Ghi: " + value;
        }
        return "\"" + value.replace("\"", "\"\"") + "\"";
    }

    private static long categoryId(Map<Long, Long> references, Map<Long, Integer> types, long id, int type) {
        require(types.get(id) != null && types.get(id) == type);
        return reference(references, id);
    }

    private static Long optionalReference(JSONObject row, String key, Map<Long, Long> references) throws JSONException {
        Long id = optionalId(row, key);
        return id == null ? null : reference(references, id);
    }

    private static Long optionalId(JSONObject row, String field) throws JSONException {
        return row.get(field) == JSONObject.NULL ? null : integer(row, field, 1, Long.MAX_VALUE);
    }

    private static long reference(Map<Long, Long> references, long id) {
        Long mapped = references.get(id);
        require(mapped != null);
        return mapped;
    }

    private static long integer(JSONObject row, String field, long minimum, long maximum) throws JSONException {
        Object raw = row.get(field);
        require(raw instanceof Integer || raw instanceof Long);
        long value = ((Number) raw).longValue();
        require(value >= minimum && value <= maximum);
        return value;
    }

    private static double amount(JSONObject row, String field, boolean positive) throws JSONException {
        double amount = numeric(row, field);
        require(positive ? FinanceStore.validAmount(amount) : Math.abs(amount) <= 1e15);
        return amount;
    }

    private static double numeric(JSONObject row, String field) throws JSONException {
        Object raw = row.get(field);
        require(raw instanceof Number);
        double amount = ((Number) raw).doubleValue();
        require(Double.isFinite(amount));
        return amount;
    }

    private static String name(JSONObject row, String field) throws JSONException {
        String name = text(row, field, false);
        require(FinanceStore.validName(name));
        return name;
    }

    private static String date(JSONObject row, String field, boolean nullable) throws JSONException {
        String date = text(row, field, nullable);
        require(date == null || TransactionDates.validDate(date) != null);
        return date;
    }

    private static String text(JSONObject row, String field, boolean nullable) throws JSONException {
        Object value = row.get(field);
        if (nullable && value == JSONObject.NULL) {
            return null;
        }
        require(value instanceof String);
        return (String) value;
    }

    private static void require(boolean condition) {
        if (!condition) {
            throw new IllegalArgumentException("Tệp sao lưu không hợp lệ.");
        }
    }

    private static final class Table {
        final String key, databaseName, ownerColumn;
        final String[] columns;

        Table(String key, String databaseName, String ownerColumn, String... columns) {
            this.key = key;
            this.databaseName = databaseName;
            this.ownerColumn = ownerColumn;
            this.columns = columns;
        }
    }
}
