# Kế hoạch triển khai

## Summary

Hoàn thiện app ngoại tuyến theo thứ tự bảo toàn dữ liệu, báo cáo, quản lý ví, ngân sách, sao lưu, định kỳ và mục tiêu.

## Technical Context

Android Java 11, minSdk 25, XML Material 3, SQLite v2. Phạm vi truy vấn theo ID đăng nhập. Không thêm thư viện. Dùng số tiền SQLite hiện có và kiểm tra số hữu hạn.

## Constitution Check

Giữ dữ liệu khi nâng cấp, số liệu báo cáo và ví từ cùng nguồn, tiếng Việt sáng/tối, kiểm thử các ranh giới lịch và phục hồi, không thêm module. Các quyết định được ghi trong nghiên cứu và hợp đồng UI.

## Project Structure

`DbHelper` lưu schema và xác thực. `FinanceStore` quản lý dữ liệu tài chính dùng chung. `FinanceArchive` thực hiện CSV/JSON. `FinanceToolsActivity` chứa giao diện công cụ, được mở từ Trang chủ và Tài khoản. Biểu mẫu giao dịch và Lịch sử sử dụng kho dữ liệu theo tài khoản. Bài kiểm thử sử dụng SQLite riêng.

## Complexity Tracking

Định kỳ và phục hồi đều dùng giao dịch SQLite để đảm bảo nhất quán. Số dư được truy vấn từ dữ liệu nguồn, tránh cập nhật bản sao số dư.
