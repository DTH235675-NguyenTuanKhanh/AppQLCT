package com.example.qlct;

import android.content.ContentValues;
import android.database.Cursor;
import android.database.DatabaseUtils;
import android.database.sqlite.SQLiteDatabase;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

final class FinanceStore {
    private static final int MAX_CATCH_UP = 120;
    private static final String VALID_DATE = "g.NgayThang >= '0001-01-01' AND g.NgayThang = date(g.NgayThang, '+0 days')";
    final DbHelper helper;
    final long owner;

    FinanceStore(DbHelper helper, long owner) {
        if (owner <= 0) {
            throw new IllegalArgumentException("No finance account");
        }
        this.helper = helper;
        this.owner = owner;
    }

    SQLiteDatabase read() {
        return helper.getReadableDatabase();
    }

    String[] args(Object... pieces) {
        String[] result = new String[pieces.length + 1];
        result[0] = Long.toString(owner);
        for (int index = 0; index < pieces.length; index++) {
            result[index + 1] = String.valueOf(pieces[index]);
        }
        return result;
    }

    static boolean validAmount(double amount) {
        return amount > 0 && Double.isFinite(amount) && amount <= 1e15;
    }

    private static void require(boolean valid) {
        if (!valid) {
            throw new IllegalArgumentException("Dữ liệu không hợp lệ.");
        }
    }

    static boolean validName(String name) {
        return name != null && !name.trim().isEmpty() && name.trim().length() <= 120;
    }

    static boolean validMonth(String value) {
        return TransactionDates.validDate(value) != null && value.endsWith("-01");
    }

    Double dailyLimit(SQLiteDatabase db) {
        try (Cursor row = db.rawQuery("SELECT limit_amount FROM HanMucNgay WHERE owner=?", args())) {
            return row.moveToFirst() ? row.getDouble(0) : null;
        }
    }

    void setDailyLimit(Double amount) {
        SQLiteDatabase db = helper.getWritableDatabase();
        if (amount == null) {
            db.delete("HanMucNgay", "owner=?", args());
            return;
        }
        if (!validAmount(amount) || amount < 0.01
                || BigDecimal.valueOf(amount).stripTrailingZeros().scale() > 2) {
            throw new IllegalArgumentException("Nhập hạn mức dương với tối đa hai chữ số thập phân.");
        }
        db.execSQL("INSERT OR REPLACE INTO HanMucNgay(owner,limit_amount) VALUES(?,?)", new Object[] {owner, amount});
    }

    DailySpending dailySpending(String date) {
        SQLiteDatabase db = read();
        Double limit = dailyLimit(db);
        return limit == null ? null : dailySpending(db, limit, date, 0);
    }

    private DailySpending dailySpending(SQLiteDatabase db, double limit, String date, long exclude) {
        String sql = "SELECT SoTien FROM GiaoDich WHERE MaNguoiDung=? "
                + "AND NgayThang=? AND Loai=0 AND MaGiaoDich<>?";
        BigDecimal spent = BigDecimal.ZERO;
        try (Cursor row = db.rawQuery(sql, args(date, exclude))) {
            while (row.moveToNext()) {
                double amount = row.getDouble(0);
                if (!Double.isFinite(amount)) {
                    return new DailySpending(limit, null);
                }
                spent = spent.add(BigDecimal.valueOf(amount));
            }
        }
        return new DailySpending(limit, spent);
    }

    double balance() {
        String sql = "SELECT COALESCE((SELECT SUM(SoDuDauKy) FROM Vi WHERE MaNguoiDung=?1),0) + "
                + "COALESCE((SELECT SUM(CASE Loai WHEN 1 THEN SoTien WHEN 0 THEN -SoTien ELSE 0 END) "
                + "FROM GiaoDich WHERE MaNguoiDung=?1),0)";
        try (Cursor row = read().rawQuery(sql, args())) {
            row.moveToFirst();
            return row.getDouble(0);
        }
    }

    Cursor monthlyCategories(String first, String next) {
        return read().rawQuery("SELECT g.Loai,d.TenDanhMuc,SUM(g.SoTien) AS total "
                + "FROM GiaoDich g LEFT JOIN DanhMuc d ON d.MaDanhMuc=g.MaDanhMuc AND d.MaNguoiDung=g.MaNguoiDung "
                + "WHERE g.MaNguoiDung=? AND g.Loai IN (0,1) AND g.NgayThang>=? AND g.NgayThang<? AND " + VALID_DATE
                + " GROUP BY g.Loai,d.TenDanhMuc ORDER BY total DESC,d.TenDanhMuc COLLATE NOCASE", args(first, next));
    }

    double[] monthlyTotals(String month) {
        double[] totals = new double[2];
        try (Cursor rows = monthlyCategories(month, TransactionDates.offsetMonth(month, 1))) {
            while (rows.moveToNext()) {
                double amount = rows.getDouble(2);
                if (Double.isFinite(amount)) {
                    totals[rows.getInt(0)] += amount;
                }
            }
        }
        return totals;
    }

    long undatedCount() {
        return DatabaseUtils.longForQuery(read(),
                "SELECT COUNT(*) FROM GiaoDich g WHERE g.MaNguoiDung=? AND COALESCE((" + VALID_DATE + "),0)=0", args());
    }

    Cursor history(Integer type, long wallet, long category, String search) {
        String transactionSql = "SELECT g.SoTien amount,g.GhiChu note,d.TenDanhMuc category,v.TenVi wallet,g.MaGiaoDich id,g.Loai type,"
                + "CASE WHEN " + VALID_DATE + " THEN g.NgayThang END transaction_date,"
                + "g.MaDanhMuc category_id,g.MaVi wallet_id,NULL target_wallet "
                + "FROM GiaoDich g LEFT JOIN DanhMuc d ON d.MaDanhMuc=g.MaDanhMuc AND d.MaNguoiDung=g.MaNguoiDung "
                + "LEFT JOIN Vi v ON v.MaVi=g.MaVi AND v.MaNguoiDung=g.MaNguoiDung "
                + "WHERE g.MaNguoiDung=?1 AND (?2='-1' OR g.Loai=?2) AND (?3='0' OR g.MaVi=?3) "
                + "AND (?4='0' OR g.MaDanhMuc=?4) AND instr(lower(COALESCE(g.GhiChu,'')),lower(?5))>0";
        String transfersSql = " UNION ALL SELECT t.amount,t.note,NULL,s.TenVi,t.id,2,t.date,NULL,t.source,b.TenVi "
                + "FROM ChuyenVi t JOIN Vi s ON s.MaVi=t.source AND s.MaNguoiDung=t.owner "
                + "JOIN Vi b ON b.MaVi=t.target AND b.MaNguoiDung=t.owner "
                + "WHERE t.owner=?1 AND (?3='0' OR t.source=?3 OR t.target=?3) AND instr(lower(t.note),lower(?5))>0";
        String sql = transactionSql + (type == null && category == 0 ? transfersSql : "") + " ORDER BY transaction_date DESC,id DESC";
        return read().rawQuery(sql, args(type == null ? -1 : type, wallet, category, search.trim()));
    }

    boolean saveTransaction(long id, double amount, String note, String date, int type, long category, long wallet) {
        if (!validAmount(amount) || (type != 0 && type != 1)
                || (date == null ? id <= 0 : TransactionDates.validDate(date) == null)) {
            return false;
        }
        SQLiteDatabase db = helper.getWritableDatabase();
        db.beginTransaction();
        try {
            long oldWallet = 0;
            long oldCategory = 0;
            int oldType = -1;
            String oldDate = null;
            double oldAmount = 0;
            if (id > 0) {
                try (Cursor prior = db.rawQuery("SELECT MaVi,MaDanhMuc,Loai,NgayThang,SoTien "
                        + "FROM GiaoDich WHERE MaNguoiDung=? AND MaGiaoDich=?",
                        args(id))) {
                    if (!prior.moveToFirst()) {
                        return false;
                    }
                    oldWallet = prior.getLong(0);
                    oldCategory = prior.getLong(1);
                    oldType = prior.getInt(2);
                    oldDate = TransactionDates.validDate(prior.getString(3));
                    oldAmount = prior.getDouble(4);
                }
            }
            if (!walletAvailable(db, wallet, id > 0 && oldWallet == wallet)
                    || !categoryAvailable(db, category, type, id > 0 && oldCategory == category && oldType == type)) {
                return false;
            }
            String effectiveDate = date == null ? oldDate : date;
            if (type == 0 && !(oldType == 0 && Objects.equals(effectiveDate, oldDate) && amount <= oldAmount)) {
                Double limit = dailyLimit(db);
                if (limit != null) {
                    if (effectiveDate == null) {
                        throw new DailyLimitExceeded(null, 0);
                    }
                    DailySpending available = dailySpending(db, limit, effectiveDate, id);
                    if (!available.allows(amount)) {
                        throw new DailyLimitExceeded(effectiveDate, available.remaining());
                    }
                }
            }
            ContentValues values = transactionValues(amount, note, date, type, category, wallet);
            if (id > 0 && date == null) {
                values.remove("NgayThang");
            }
            boolean saved = id > 0 ? db.update("GiaoDich", values, "MaNguoiDung=? AND MaGiaoDich=?", args(id)) == 1
                    : db.insertOrThrow("GiaoDich", null, values) > 0;
            db.setTransactionSuccessful();
            return saved;
        } finally {
            db.endTransaction();
        }
    }

    private ContentValues transactionValues(double amount, String note, String date, int type, long category, long wallet) {
        ContentValues values = new ContentValues();
        values.put("SoTien", amount);
        values.put("GhiChu", note);
        values.put("NgayThang", date);
        values.put("Loai", type);
        if (category > 0) {
            values.put("MaDanhMuc", category);
        } else {
            values.putNull("MaDanhMuc");
        }
        if (wallet > 0) {
            values.put("MaVi", wallet);
        } else {
            values.putNull("MaVi");
        }
        values.put("MaNguoiDung", owner);
        return values;
    }

    boolean deleteTransaction(long id) {
        return helper.getWritableDatabase().delete("GiaoDich", "MaNguoiDung=? AND MaGiaoDich=?", args(id)) == 1;
    }

    boolean deleteTransfer(long id) {
        return helper.getWritableDatabase().delete("ChuyenVi", "owner=? AND id=?", args(id)) == 1;
    }

    boolean transfer(long from, long to, double amount, String date, String note) {
        if (from == to || !validAmount(amount) || TransactionDates.validDate(date) == null) {
            return false;
        }
        SQLiteDatabase db = helper.getWritableDatabase();
        db.beginTransaction();
        try {
            if (!walletAvailable(db, from, false) || !walletAvailable(db, to, false)) {
                return false;
            }
            db.execSQL("INSERT INTO ChuyenVi(owner,source,target,amount,date,note) VALUES(?,?,?,?,?,?)",
                    new Object[] {owner, from, to, amount, date, note.trim()});
            db.setTransactionSuccessful();
            return true;
        } finally {
            db.endTransaction();
        }
    }

    List<Choice> wallets(boolean activeOnly) {
        String sql = "SELECT v.MaVi,v.TenVi,v.An,v.SoDuDauKy,"
                + "v.SoDuDauKy+COALESCE((SELECT SUM(CASE g.Loai WHEN 1 THEN g.SoTien WHEN 0 THEN -g.SoTien ELSE 0 END) "
                + "FROM GiaoDich g WHERE g.MaNguoiDung=v.MaNguoiDung AND g.MaVi=v.MaVi),0)"
                + "+COALESCE((SELECT SUM(CASE WHEN t.target=v.MaVi THEN t.amount ELSE -t.amount END) "
                + "FROM ChuyenVi t WHERE t.owner=v.MaNguoiDung AND (t.target=v.MaVi OR t.source=v.MaVi)),0) "
                + "FROM Vi v WHERE v.MaNguoiDung=?" + (activeOnly ? " AND v.An=0" : "") + " ORDER BY v.An,v.MaVi";
        List<Choice> result = new ArrayList<>();
        try (Cursor rows = read().rawQuery(sql, args())) {
            while (rows.moveToNext()) {
                result.add(new Choice(rows.getLong(0), rows.getString(1), -1, rows.getInt(2) != 0,
                        rows.getDouble(3), rows.getDouble(4)));
            }
        }
        return result;
    }

    List<Choice> categories(int type, boolean activeOnly) {
        String sql = "SELECT MaDanhMuc,TenDanhMuc,LoaiDanhMuc,An FROM DanhMuc WHERE MaNguoiDung=?1 "
                + "AND (?2='-1' OR LoaiDanhMuc=?2)" + (activeOnly ? " AND An=0" : "") + " ORDER BY An,LoaiDanhMuc,MaDanhMuc";
        List<Choice> result = new ArrayList<>();
        try (Cursor rows = read().rawQuery(sql, args(type))) {
            while (rows.moveToNext()) {
                result.add(new Choice(rows.getLong(0), rows.getString(1), rows.getInt(2), rows.getInt(3) != 0, 0, 0));
            }
        }
        return result;
    }

    long saveWallet(long id, String name, double opening) {
        require(validName(name) && Double.isFinite(opening) && Math.abs(opening) <= 1e15);
        return saveChoice("Vi", "MaVi", "TenVi", id, name, -1, opening);
    }

    long saveCategory(long id, String name, int type) {
        require(validName(name) && (type == 0 || type == 1));
        return saveChoice("DanhMuc", "MaDanhMuc", "TenDanhMuc", id, name, type, 0);
    }

    private long saveChoice(String table, String idColumn, String nameColumn, long id,
            String name, int type, double opening) {
        SQLiteDatabase db = helper.getWritableDatabase();
        String typeClause = type == -1 ? "" : " AND LoaiDanhMuc=" + type;
        db.beginTransaction();
        try {
            if (DatabaseUtils.longForQuery(db, "SELECT COUNT(*) FROM " + table + " WHERE MaNguoiDung=? AND "
                    + nameColumn + "=? COLLATE NOCASE AND " + idColumn + "<>?" + typeClause,
                    args(name.trim(), id)) > 0) {
                throw new IllegalArgumentException("Tên này đã được sử dụng.");
            }
            ContentValues values = new ContentValues();
            values.put(nameColumn, name.trim());
            values.put("MaNguoiDung", owner);
            if (type == -1) {
                values.put("SoDuDauKy", opening);
            } else {
                values.put("LoaiDanhMuc", type);
            }
            long result = id <= 0 ? db.insertOrThrow(table, null, values)
                    : (db.update(table, values, "MaNguoiDung=? AND " + idColumn + "=?" + typeClause, args(id)) == 1 ? id : -1);
            require(result > 0);
            db.setTransactionSuccessful();
            return result;
        } finally {
            db.endTransaction();
        }
    }

    void setArchived(Choice choice, boolean archived) {
        boolean wallet = choice.type == -1;
        String table = wallet ? "Vi" : "DanhMuc";
        String idColumn = wallet ? "MaVi" : "MaDanhMuc";
        SQLiteDatabase db = helper.getWritableDatabase();
        db.beginTransaction();
        try {
            ContentValues values = new ContentValues();
            values.put("An", archived ? 1 : 0);
            require(db.update(table, values, "MaNguoiDung=? AND " + idColumn + "=?", args(choice.id)) == 1);
            if (archived) {
                db.execSQL("UPDATE DinhKy SET active=0 WHERE owner=? AND " + (wallet ? "wallet" : "category") + "=?",
                        new Object[] {owner, choice.id});
            }
            db.setTransactionSuccessful();
        } finally {
            db.endTransaction();
        }
    }

    private boolean walletAvailable(SQLiteDatabase db, long id, boolean allowArchived) {
        if (id <= 0) {
            return allowArchived && id == 0;
        }
        return DatabaseUtils.longForQuery(db, "SELECT COUNT(*) FROM Vi WHERE MaNguoiDung=? AND MaVi=?"
                + (allowArchived ? "" : " AND An=0"), args(id)) == 1;
    }

    private boolean categoryAvailable(SQLiteDatabase db, long id, int type, boolean allowArchived) {
        if (id <= 0) {
            return allowArchived && id == 0;
        }
        return DatabaseUtils.longForQuery(db,
                "SELECT COUNT(*) FROM DanhMuc WHERE MaNguoiDung=? AND MaDanhMuc=? AND LoaiDanhMuc=?"
                + (allowArchived ? "" : " AND An=0"), args(id, type)) == 1;
    }

    void saveBudget(long category, String month, double amount) {
        require(validMonth(month) && validAmount(amount));
        SQLiteDatabase db = helper.getWritableDatabase();
        db.beginTransaction();
        try {
            require(categoryAvailable(db, category, 0, true));
            db.execSQL("INSERT OR REPLACE INTO NganSach(owner,category,month,amount) VALUES(?,?,?,?)",
                    new Object[] {owner, category, month, amount});
            db.setTransactionSuccessful();
        } finally {
            db.endTransaction();
        }
    }

    List<Budget> budgets(String month) {
        require(validMonth(month));
        String sql = "SELECT b.id,b.category,d.TenDanhMuc,b.amount,COALESCE(SUM(g.SoTien),0) FROM NganSach b "
                + "JOIN DanhMuc d ON d.MaDanhMuc=b.category AND d.MaNguoiDung=b.owner "
                + "LEFT JOIN GiaoDich g ON g.MaNguoiDung=b.owner AND g.MaDanhMuc=b.category AND g.Loai=0 "
                + "AND g.NgayThang>=?2 AND g.NgayThang<?3 AND " + VALID_DATE
                + " WHERE b.owner=?1 AND b.month=?2 GROUP BY b.id ORDER BY d.TenDanhMuc COLLATE NOCASE";
        List<Budget> result = new ArrayList<>();
        try (Cursor rows = read().rawQuery(sql, args(month, TransactionDates.offsetMonth(month, 1)))) {
            while (rows.moveToNext()) {
                result.add(new Budget(rows.getLong(0), rows.getLong(1), rows.getString(2), rows.getDouble(3), rows.getDouble(4)));
            }
        }
        return result;
    }

    int budgetAlertCount(String month) {
        int count = 0;
        for (Budget budget : budgets(month)) {
            if (budget.spent >= budget.limit * 0.8) {
                count++;
            }
        }
        return count;
    }

    void deleteBudget(long id) {
        helper.getWritableDatabase().delete("NganSach", "owner=? AND id=?", args(id));
    }

    void createRule(String title, int type, double amount, long wallet, long category, String start) {
        require(validName(title) && validAmount(amount) && TransactionDates.validDate(start) != null);
        SQLiteDatabase db = helper.getWritableDatabase();
        db.beginTransaction();
        try {
            require((type == 0 || type == 1) && walletAvailable(db, wallet, false)
                    && categoryAvailable(db, category, type, false));
            db.execSQL("INSERT INTO DinhKy(owner,title,type,amount,wallet,category,anchor,next_due,active) VALUES(?,?,?,?,?,?,?,?,1)",
                    new Object[] {owner, title.trim(), type, amount, wallet, category, Integer.parseInt(start.substring(8)), start});
            db.setTransactionSuccessful();
        } finally {
            db.endTransaction();
        }
    }

    List<Rule> rules() {
        List<Rule> result = new ArrayList<>();
        try (Cursor rows = read().rawQuery("SELECT id,title,type,amount,wallet,category,anchor,next_due,active "
                + "FROM DinhKy WHERE owner=? ORDER BY active DESC,next_due,id", args())) {
            while (rows.moveToNext()) {
                result.add(new Rule(rows.getLong(0), rows.getString(1), rows.getInt(2), rows.getDouble(3),
                        rows.getLong(4), rows.getLong(5), rows.getInt(6), rows.getString(7), rows.getInt(8) != 0));
            }
        }
        return result;
    }

    void resumeOrPauseRule(Rule rule, boolean active, String today) {
        SQLiteDatabase db = helper.getWritableDatabase();
        db.beginTransaction();
        try {
            require(!active || (walletAvailable(db, rule.wallet, false)
                    && categoryAvailable(db, rule.category, rule.type, false)));
            if (active && rule.next.compareTo(today) < 0) {
                String start = TransactionDates.offsetMonth(TransactionDates.monthStart(today), -1);
                String next = TransactionDates.nextOccurrence(start, rule.anchor);
                if (next.compareTo(today) < 0) {
                    next = TransactionDates.nextOccurrence(next, rule.anchor);
                }
                db.execSQL("UPDATE DinhKy SET active=1,next_due=? WHERE owner=? AND id=? AND active=0",
                        new Object[] {next, owner, rule.id});
            } else {
                db.execSQL("UPDATE DinhKy SET active=? WHERE owner=? AND id=?", new Object[] {active ? 1 : 0, owner, rule.id});
            }
            db.setTransactionSuccessful();
        } finally {
            db.endTransaction();
        }
    }

    void deleteRule(long id) {
        helper.getWritableDatabase().delete("DinhKy", "owner=? AND id=?", args(id));
    }

    int runDueRules(String today) {
        require(TransactionDates.validDate(today) != null);
        SQLiteDatabase db = helper.getWritableDatabase();
        db.beginTransaction();
        try {
            int created = 0;
            Double limit = dailyLimit(db);
            for (Rule rule : rules()) {
                if (!rule.active || rule.next.compareTo(today) > 0 || created >= MAX_CATCH_UP) {
                    continue;
                }
                String date = rule.next;
                while (date.compareTo(today) <= 0 && created < MAX_CATCH_UP) {
                    if (rule.type == 0 && limit != null && !dailySpending(db, limit, date, 0).allows(rule.amount)) {
                        break;
                    }
                    db.insertOrThrow("GiaoDich", null,
                            transactionValues(rule.amount, rule.title, date, rule.type, rule.category, rule.wallet));
                    date = TransactionDates.nextOccurrence(date, rule.anchor);
                    created++;
                }
                if (!date.equals(rule.next)) {
                    db.execSQL("UPDATE DinhKy SET next_due=? WHERE owner=? AND id=?", new Object[] {date, owner, rule.id});
                }
            }
            db.setTransactionSuccessful();
            return created;
        } finally {
            db.endTransaction();
        }
    }

    boolean ruleBlockedByDailyLimit(Rule rule, String today) {
        if (!rule.active || rule.type != 0 || rule.next.compareTo(today) > 0) {
            return false;
        }
        DailySpending spending = dailySpending(rule.next);
        return spending != null && !spending.allows(rule.amount);
    }

    long createGoal(String title, double target, String deadline) {
        require(validName(title) && validAmount(target) && (deadline == null || TransactionDates.validDate(deadline) != null));
        ContentValues values = new ContentValues();
        values.put("owner", owner);
        values.put("title", title.trim());
        values.put("amount", target);
        values.put("deadline", deadline);
        return helper.getWritableDatabase().insertOrThrow("MucTieu", null, values);
    }

    List<Goal> goals() {
        List<Goal> result = new ArrayList<>();
        String sql = "SELECT g.id,g.title,g.amount,g.deadline,COALESCE(SUM(d.amount),0) FROM MucTieu g "
                + "LEFT JOIN DongGop d ON d.goal=g.id AND d.owner=g.owner WHERE g.owner=? GROUP BY g.id ORDER BY g.id";
        try (Cursor rows = read().rawQuery(sql, args())) {
            while (rows.moveToNext()) {
                result.add(new Goal(rows.getLong(0), rows.getString(1), rows.getDouble(2), rows.getString(3), rows.getDouble(4)));
            }
        }
        return result;
    }

    void contribute(long goal, double amount, String date) {
        require(validAmount(amount) && TransactionDates.validDate(date) != null);
        SQLiteDatabase db = helper.getWritableDatabase();
        db.beginTransaction();
        try {
            require(DatabaseUtils.longForQuery(db, "SELECT COUNT(*) FROM MucTieu WHERE owner=? AND id=?", args(goal)) == 1);
            db.execSQL("INSERT INTO DongGop(owner,goal,amount,date) VALUES(?,?,?,?)", new Object[] {owner, goal, amount, date});
            db.setTransactionSuccessful();
        } finally {
            db.endTransaction();
        }
    }

    Cursor contributions(long goal) {
        return read().rawQuery("SELECT amount,date FROM DongGop WHERE owner=? AND goal=? ORDER BY date DESC,id DESC", args(goal));
    }

    static final class DailySpending {
        final double limit, spent;
        private final BigDecimal exactSpent;

        DailySpending(double limit, BigDecimal spent) {
            this.limit = limit;
            this.exactSpent = spent;
            this.spent = spent == null ? Double.POSITIVE_INFINITY : spent.doubleValue();
        }

        double remaining() {
            return exactSpent == null ? 0 : BigDecimal.valueOf(limit).subtract(exactSpent)
                    .max(BigDecimal.ZERO).setScale(2, RoundingMode.DOWN).doubleValue();
        }

        boolean allows(double amount) {
            return exactSpent != null && exactSpent.add(BigDecimal.valueOf(amount))
                    .compareTo(BigDecimal.valueOf(limit)) <= 0;
        }
    }

    static final class DailyLimitExceeded extends IllegalArgumentException {
        final String date;
        final double remaining;

        DailyLimitExceeded(String date, double remaining) {
            this.date = date;
            this.remaining = remaining;
        }
    }

    static final class Choice {
        final long id;
        final String name;
        final int type;
        final boolean archived;
        final double opening, amount;

        Choice(long id, String name, int type, boolean archived, double opening, double amount) {
            this.id = id;
            this.name = name;
            this.type = type;
            this.archived = archived;
            this.opening = opening;
            this.amount = amount;
        }

        @Override
        public String toString() {
            return name;
        }
    }

    static final class Budget {
        final long id, category;
        final String name;
        final double limit, spent;

        Budget(long id, long category, String name, double limit, double spent) {
            this.id = id;
            this.category = category;
            this.name = name;
            this.limit = limit;
            this.spent = spent;
        }
    }

    static final class Rule {
        final long id, wallet, category;
        final String title, next;
        final int type, anchor;
        final double amount;
        final boolean active;

        Rule(long id, String title, int type, double amount, long wallet, long category, int anchor, String next, boolean active) {
            this.id = id;
            this.title = title;
            this.type = type;
            this.amount = amount;
            this.wallet = wallet;
            this.category = category;
            this.anchor = anchor;
            this.next = next;
            this.active = active;
        }
    }

    static final class Goal {
        final long id;
        final String title, deadline;
        final double target, saved;

        Goal(long id, String title, double target, String deadline, double saved) {
            this.id = id;
            this.title = title;
            this.target = target;
            this.deadline = deadline;
            this.saved = saved;
        }
    }
}
