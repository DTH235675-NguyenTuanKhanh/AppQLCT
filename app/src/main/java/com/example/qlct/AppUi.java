package com.example.qlct;

import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.view.ViewGroup;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowCompat;
import androidx.core.view.WindowInsetsCompat;

import java.text.NumberFormat;
import java.util.Locale;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.function.Consumer;

final class AppUi {
    static final Locale VIETNAMESE = Locale.forLanguageTag("vi-VN");
    static final String USER_PREFS = "USER_DATA";
    static final String USERNAME = "username";
    private static final String OWNER_ID = "ownerId";
    private static final ExecutorService IO = Executors.newSingleThreadExecutor();
    private static DbHelper sharedDatabase;

    private AppUi() { }

    static long owner(Context context) {
        return context.getSharedPreferences(USER_PREFS, Context.MODE_PRIVATE).getLong(OWNER_ID, -1);
    }

    static synchronized FinanceStore finance(Context context) {
        if (sharedDatabase == null) {
            sharedDatabase = new DbHelper(context.getApplicationContext());
        }
        return new FinanceStore(sharedDatabase, owner(context));
    }

    static void startSession(Context context, long owner, String username) {
        SharedPreferences preferences = context.getSharedPreferences(USER_PREFS, Context.MODE_PRIVATE);
        preferences.edit().putLong(OWNER_ID, owner).putString(USERNAME, username).apply();
    }

    static boolean requireSession(AppCompatActivity activity) {
        if (owner(activity) > 0) {
            return true;
        }
        Intent login = new Intent(activity, MainActivity.class);
        login.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        activity.startActivity(login);
        activity.finish();
        return false;
    }

    static <T> void runIo(AppCompatActivity activity, Callable<T> task, Consumer<T> onSuccess,
            Consumer<Exception> onError) {
        IO.execute(() -> {
            try {
                T result = task.call();
                activity.runOnUiThread(() -> {
                    if (!activity.isFinishing() && !activity.isDestroyed()) {
                        onSuccess.accept(result);
                    }
                });
            } catch (Exception error) {
                activity.runOnUiThread(() -> {
                    if (!activity.isFinishing() && !activity.isDestroyed()) {
                        onError.accept(error);
                    }
                });
            }
        });
    }

    static void applyWindowInsets(AppCompatActivity activity) {
        WindowCompat.setDecorFitsSystemWindows(activity.getWindow(), false);
        ViewGroup content = activity.findViewById(android.R.id.content);
        ViewCompat.setOnApplyWindowInsetsListener(content, (view, windowInsets) -> {
            Insets safeArea = windowInsets.getInsets(
                    WindowInsetsCompat.Type.systemBars() | WindowInsetsCompat.Type.displayCutout());
            int keyboardBottom = windowInsets.getInsets(WindowInsetsCompat.Type.ime()).bottom;
            view.setPadding(safeArea.left, safeArea.top, safeArea.right,
                    Math.max(safeArea.bottom, keyboardBottom));
            return WindowInsetsCompat.CONSUMED;
        });
        ViewCompat.requestApplyInsets(content);
    }

    static String money(double amount) {
        NumberFormat format = NumberFormat.getNumberInstance(VIETNAMESE);
        format.setMaximumFractionDigits(2);
        return format.format(amount) + "\u00a0₫";
    }
}
