# Kế hoạch triển khai ngày giao dịch và báo cáo theo tháng

**Đặc tả** [spec.md](spec.md)  
**Ngày** 2026-11-26

## Summary

Thêm lịch chọn ngày vào biểu mẫu và hiển thị ngày trong Lịch sử. Chuyển các thẻ thu chi và biểu đồ của Trang chủ sang kỳ tháng có điều khiển trước và sau. Giữ số dư chung riêng trên đầu và nhận diện dữ liệu cũ thiếu ngày.

## Technical Context

- Java 11 và XML Android, minSdk 25, Material Components 1.10 và MPAndroidChart hiện có.
- Giữ SQLite phiên bản 1 và dùng cột `GiaoDich.NgayThang TEXT`. Ngày ghi dưới dạng `yyyy-MM-dd`. Không chạy nâng cấp phá dữ liệu.
- Tính số tiền theo danh mục và loại bằng một truy vấn nhóm, với cận dưới bao gồm và cận trên loại trừ. Lịch sử sắp xếp ngày hợp lệ trước, ngày và mã giảm dần.
- Lịch của Material nhận ngày tính theo UTC. Dùng lịch Gregorian UTC để chuyển kiểu và múi giờ thiết bị để xác định ngày mặc định. Khôi phục ngày, kỳ báo cáo và kết nối lại sự kiện lịch khi xoay màn hình.
- Dùng dòng tiền cũ và mới để điều chỉnh ví trong cùng giao dịch SQLite khi sửa. Sửa riêng ngày không làm thay đổi số dư ví.

## Constitution Check

- **I** Tái sử dụng cột ngày. Xác nhận dữ liệu thiếu ngày được giữ, cả khi nâng cấp APK.
- **II** Tính tổng và biểu đồ từ cùng truy vấn. Hiển thị rõ số dư chung và khoản chưa có ngày.
- **III** Dùng thành phần Material và token giao diện hiện có. Đổi tháng có vùng chạm 48dp và mô tả tiếng Việt.
- **IV** Kiểm thử ranh giới tháng, năm, ngày nhuận, UTC và luồng từ biểu mẫu tới báo cáo.
- **V** Tái sử dụng module, không thêm phụ thuộc. Tất cả thao tác chạy trên thiết bị.

Thiết kế sau nghiên cứu đáp ứng năm nguyên tắc. Không có ngoại lệ.

## Project Structure

- Tài liệu tính năng trong thư mục này gồm nghiên cứu, mô hình dữ liệu, hợp đồng UI, hướng dẫn kiểm tra và danh sách công việc.
- `app/src/main/java/com/example/qlct/` chứa xử lý ngày, SQLite, biểu mẫu, lịch sử và báo cáo.
- `app/src/main/res/` chứa layout, nhãn và biểu tượng điều hướng tháng.
- `app/src/test/` kiểm tra ngày dương lịch và cận tháng. `app/src/androidTest/` kiểm tra SQLite với dữ liệu thử riêng.

## Complexity Tracking

Không thêm module, không thay đổi phiên bản cơ sở dữ liệu và không thêm thư viện.
