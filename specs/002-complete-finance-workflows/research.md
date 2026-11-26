# Quyết định kỹ thuật

Giữ Java, SQLite, Material và biểu đồ hiện có. Nâng cấp SQLite từ v1 sang v2 bằng ALTER và giao dịch, giữ ID và nội dung giao dịch. Liên kết dữ liệu cũ có chủ hợp lệ với tài khoản đó. Các bản ghi không xác định chủ được đặt vào tài khoản cũ có ID nhỏ nhất hoặc tài khoản được tạo đầu tiên khi chưa có tài khoản. Ví dùng chung được sao sang chủ tài khoản liên quan khi cần.

Số dư ví được tính từ số dư đầu kỳ, giao dịch và chuyển ví. Điều này sửa ảnh hưởng của số dư lưu sẵn từ bản cũ. Băm PBKDF2-HMAC-SHA256 có muối, dùng khóa dẫn xuất của nền tảng trên API 26+ và Mac trên API 25. [OWASP](https://cheatsheetseries.owasp.org/cheatsheets/Password_Storage_Cheat_Sheet.html)

Dùng trình chọn tệp Android. CSV dành cho phân tích, JSON có phiên bản dành cho khôi phục. Ngân sách cập nhật từ SQLite. Lịch định kỳ chạy khi mở Trang chủ và dịch ngày đến hạn trong cùng giao dịch SQLite. [Android Storage Access Framework](https://developer.android.com/training/data-storage/shared/documents-files)
