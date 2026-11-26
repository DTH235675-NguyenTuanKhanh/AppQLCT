# Kiểm tra tính năng

```powershell
.\gradlew.bat :app:assembleDebug :app:testDebugUnitTest :app:assembleDebugAndroidTest
.\gradlew.bat :app:connectedDebugAndroidTest
```

1. Với dữ liệu v1 gồm hai tài khoản, nâng cấp và đối chiếu mật khẩu, quyền và ngày giao dịch cũ.
2. Tạo hai ví, ghi thu chi và chuyển nội bộ. Kiểm tra số dư từng ví, báo cáo và lịch sử. Thay đổi rồi xóa một giao dịch để đối chiếu.
3. Thêm ngân sách 100.000 đồng và thử các mốc 79.000, 80.000 và 100.000 đồng. Đổi tháng để kiểm tra phạm vi độc lập.
4. Xuất CSV và JSON. Phục hồi JSON sang tài khoản kiểm thử khác, lặp lại và đối chiếu số lượng. Tệp lỗi không làm mất dữ liệu.
5. Chạy lịch đến hạn vào ngày cuối tháng ngắn hai lần và xem ngày tiếp theo. Góp tiền vào mục tiêu, đối chiếu tiến độ và số dư ví.

## Kết quả xác minh

- Build APK debug thành công. 6 unit test và 5 kiểm thử Android chạy qua.
- Kiểm thử dữ liệu xác nhận nâng cấp v1, giữ giao dịch có ngày và thiếu ngày, băm mật khẩu, cách ly tài khoản và chặn tham chiếu ví của tài khoản khác.
- Kiểm thử SQLite xác nhận chuyển ví, tổng hợp kỳ tháng, tìm kiếm, mốc ngân sách 80%, lặp qua tháng nhuận, khôi phục lặp lại và rollback khi tệp tham chiếu ví thiếu.
- Small Phone xác nhận đăng nhập tài khoản từ v1, tạo ví, chuyển ví, hiển thị cảnh báo ngân sách, đóng góp mục tiêu, ghi khoản định kỳ, lọc lịch sử, xuất CSV/JSON và khôi phục JSON qua trình chọn tệp. Kiểm thử giao diện được thực hiện trong hồ sơ mẫu.
