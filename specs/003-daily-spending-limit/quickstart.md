# Kiểm tra

1. Đặt mức 100.000 ₫ qua Ngân sách.
2. Ghi khoản chi 80.000 ₫ và 20.000 ₫ cùng ngày. Lần ghi tiếp theo cần hiện lỗi tại ô tiền. Chọn ngày khác và thử lại.
3. Tắt mức trần và xác minh có thể tiếp tục ghi. Bật lại với mức thấp hơn số đã chi rồi sửa giảm khoản cũ.
4. Thử một khoản định kỳ vượt trần, kiểm tra trạng thái chờ rồi tăng mức trần để ghi khi mở Trang chủ.
5. Chạy Gradle và kiểm thử trên Android để đối chiếu tách tài khoản, triển khai SQLite v3 và bản sao lưu cũ, mới.

## Kết quả

- APK debug build thành công. 6 unit test và 11 kiểm thử Android đều đạt.
- Trên Small Phone, đã đặt hạn mức 100.000 ₫, lưu hai khoản 80.000 ₫ và 20.000 ₫, rồi xác nhận khoản tiếp theo bị chặn tại ô số tiền. Trang chủ hiển thị còn lại 0 ₫.
- Kiểm thử SQLite xác nhận hạn mức tách theo tài khoản và ngày, khoản thu và chuyển ví được loại khỏi tổng chi, khoản cũ có thể sửa giảm, tính chính xác với số thập phân, định kỳ tự thử lại và khôi phục được bản sao lưu cũ và mới.
