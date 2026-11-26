package com.example.qlct;

import android.os.Bundle;
import androidx.appcompat.app.AppCompatActivity;
import androidx.fragment.app.Fragment;
import com.google.android.material.bottomnavigation.BottomNavigationView;

public class HomeActivity extends AppCompatActivity {
    @Override
    protected void onStart() {
        super.onStart();
        if (AppUi.owner(this) > 0) {
            AppUi.finance(this).runDueRules(TransactionDates.today());
        }
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (!AppUi.requireSession(this)) {
            return;
        }
        setContentView(R.layout.home_activity);
        AppUi.applyWindowInsets(this);

        BottomNavigationView bottomNav = findViewById(R.id.bottom_navigation);

        // 1. Kiểm tra để tránh việc load lại Fragment khi xoay màn hình
        if (savedInstanceState == null) {
            getSupportFragmentManager().beginTransaction()
                    .replace(R.id.fragment_container, new HomeFragment())
                    .commit();
        }

        // 2. Xử lý sự kiện chọn Item
        bottomNav.setOnItemSelectedListener(item -> {
            Fragment selectedFragment = null;
            int id = item.getItemId();

            // Lưu ý: Kiểm tra chính xác ID trong file menu (bottom_nav_menu.xml) của bạn
            if (id == R.id.nav_home) { // Hoặc ID tương ứng cho "Trang chủ"
                selectedFragment = new HomeFragment();
            } else if (id == R.id.nav_history) { // ID cho "Lịch sử" (trong ảnh bạn đặt tên file là activity_man_hinh_chinh nhưng dùng làm Fragment)
                selectedFragment = new HistoryFragment();
            } else if (id == R.id.nav_profile) { // ID cho "Tài khoản"
                selectedFragment = new ProfileFragment();
            }

            // 3. Thực hiện chuyển đổi nếu Fragment hợp lệ
            if (selectedFragment != null) {
                getSupportFragmentManager().beginTransaction()
                        .replace(R.id.fragment_container, selectedFragment)
                        .commit();
                return true;
            }
            return false;
        });

        // 4. (Tùy chọn) Xử lý khi người dùng nhấn lại vào icon đang chọn để cuộn lên đầu (Reselect)
        bottomNav.setOnItemReselectedListener(item -> {
            // Không làm gì cả hoặc cuộn danh sách lên đầu
        });
    }
}
