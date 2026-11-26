# Kiểm tra ngày giao dịch và báo cáo tháng

## Chuẩn bị

Mở máy ảo Small Phone hoặc thiết bị API 25 trở lên. Dùng hồ sơ hoặc tài khoản kiểm thử có dữ liệu riêng.

```powershell
.\gradlew.bat :app:assembleDebug :app:testDebugUnitTest
.\gradlew.bat :app:connectedDebugAndroidTest
```

## Kiểm tra giao diện

1. Đăng nhập, xác nhận Trang chủ mở ở tháng hiện tại. Mở Thêm giao dịch và kiểm tra ngày điền sẵn.
2. Chọn một ngày cuối tháng trước cho khoản chi và ngày đầu tháng hiện tại cho khoản thu. Lưu và xem ngày ở Lịch sử.
3. Đổi tháng trên Trang chủ. Đối chiếu thu, chi, chênh lệch và phần phân bổ. Duyệt tới tháng trống để thấy 0 và thông báo.
4. Sửa ngày khoản chi sang tháng hiện tại. Xác nhận số liệu chuyển kỳ và số dư chung giữ nguyên nếu số tiền, loại và ví giữ nguyên.
5. Mở lịch, đổi hướng màn hình rồi xác nhận. Kiểm tra ngày được cập nhật. Mở lần nữa rồi hủy để kiểm tra ngày không đổi.
6. Với dữ liệu cũ chưa có ngày, xác nhận Lịch sử còn bản ghi và báo cáo tháng có ghi chú. Chọn ngày và đối chiếu lại.
7. Kiểm tra mũi tên đổi tháng, lịch và thẻ số liệu ở giao diện sáng và tối.

Các thử nghiệm SQLite trong `app/src/androidTest/` tạo cơ sở dữ liệu riêng và bao phủ ngày 29/02, ranh giới hai tháng, đổi năm và dữ liệu cũ thiếu ngày.

## Kết quả

Build debug, 4 unit test và 3 kiểm thử Android đã qua. Small Phone đã xác nhận chọn và hủy lịch, khôi phục khi xoay màn hình, báo cáo hai tháng và tháng trống, chuyển ngày giữa hai kỳ, thứ tự lịch sử và giao diện tối. Kiểm thử SQLite bao phủ dữ liệu thiếu ngày và số dư ví khi sửa ngày.
