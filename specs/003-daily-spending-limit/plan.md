# Kế hoạch hạn mức theo ngày

## Summary

Bổ sung cấu hình theo tài khoản ở Ngân sách và số dư hạn mức hôm nay trên Trang chủ. Dùng cùng kiểm tra trong ghi tay và ghi định kỳ.

## Technical Context

Android Java, SQLite v3. Thêm bảng `HanMucNgay` lưu ID tài khoản và mức trần. Tổng chi dùng truy vấn theo chủ, ngày và loại hiện có. Kiểm tra tổng dự kiến và ghi cùng giao dịch SQLite. Sao lưu tài chính phiên bản 2 có trường mức trần hoặc null, hỗ trợ đọc phiên bản 1.

## Constitution Check

Nâng cấp chỉ thêm bảng. Tổng chi chỉ lấy giao dịch có ngày phù hợp. Tái sử dụng giao diện và SQLite hiện có. Kiểm thử biên số tiền, thay đổi ngày, tách tài khoản và sao lưu.

## Project Structure

`DbHelper.java` nâng cấp dữ liệu. `FinanceStore.java` xử lý hạn mức. `FinanceArchive.java` quản lý tương thích bản sao lưu. `FinanceToolsActivity.java`, `HomeFragment.java`, `ThemGiaoDichActivity.java` và tài nguyên XML cung cấp trạng thái và điều khiển.

## Complexity Tracking

Không thêm phụ thuộc.
