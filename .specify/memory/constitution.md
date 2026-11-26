<!--
Sync Impact Report
Phiên bản từ mẫu khởi tạo lên 1.0.0.
Thêm năm nguyên tắc và các mục về nền tảng, quy trình.
Không có mục bị bỏ hoặc hạng mục chờ.
-->
# Hiến chương Quản lý chi tiêu

## Core Principles

### I. Bảo toàn dữ liệu

Thay đổi lưu trữ phải giữ dữ liệu giao dịch và tài khoản đã có. Quy trình nâng cấp cơ sở dữ liệu phải được kiểm tra với dữ liệu từ phiên bản được hỗ trợ.

### II. Số liệu có thể đối chiếu

Phép tổng hợp phải nhất quán với phạm vi thời gian và giao dịch được hiển thị. Giá trị chưa biết phải được ghi rõ để người dùng phân biệt với dữ liệu đã xác nhận.

### III. Giao diện Android thống nhất

Màn hình mới phải dùng thành phần, màu và kiểu chữ hiện có khi phù hợp. Điều khiển phải có nhãn tiếng Việt, vùng chạm dễ dùng và thông tin thiết yếu trong cả giao diện sáng và tối.

### IV. Kiểm tra theo luồng người dùng

Mỗi tính năng phải có kịch bản chấp nhận đo được. Thay đổi ngày, truy vấn hoặc số liệu cần có kiểm thử cho các biên có thể làm sai kết quả.

### V. Phạm vi có thể bảo trì

Ưu tiên mở rộng Java, XML và SQLite hiện có. Chỉ thêm phụ thuộc hoặc thay đổi cấu trúc ứng dụng khi có lý do và kiểm tra khả năng tương thích.

## Nền tảng

Tôn trọng phiên bản Android tối thiểu mà module app khai báo. Tính năng ghi nhận và tổng hợp giao dịch cục bộ phải hoạt động khi thiết bị mất mạng.

## Quy trình

Đặc tả làm rõ hành vi, kế hoạch ghi quyết định kỹ thuật và danh sách công việc liên kết với kịch bản chấp nhận. Trước khi hoàn tất, build APK debug và ghi kết quả kiểm tra có thể lặp lại.

## Governance

Mỗi thay đổi hiến chương cần ghi lý do, ngày và phiên bản. Thay đổi không tương thích tăng phiên bản chính, nguyên tắc mới tăng phiên bản phụ và sửa câu chữ tăng phiên bản vá. Đối chiếu các nguyên tắc liên quan khi lập kế hoạch và kiểm tra hoàn tất tính năng.

**Version** 1.0.0 | **Ratified** 2026-11-26 | **Last Amended** 2026-11-26
