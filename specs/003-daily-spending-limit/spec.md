# Đặc tả hạn mức chi tiêu theo ngày

**Ngày** 2026-11-26  
**Trạng thái** Sẵn sàng triển khai

## User Scenarios & Testing

- **US1** Tại Ngân sách, người dùng đặt, thay đổi hoặc tắt một hạn mức chi cho mỗi ngày. Trang chủ hiển thị đã chi, còn lại và mức trần hôm nay khi đang bật. Mỗi tài khoản có cài đặt riêng.
- **US2** Khi lưu khoản chi, app dùng ngày được chọn trong biểu mẫu. Giao dịch chạm đúng mức trần được lưu. Khoản chi mới hoặc tăng chi ngày đó vượt mức trần bị chặn và biểu mẫu cho biết số còn có thể chi. Khoản thu và chuyển ví không tính vào hạn mức.
- **US3** Nếu ngày cũ đã vượt hạn mức, người dùng vẫn được giảm hoặc giữ nguyên số tiền trên chính ngày đó. Khi dời khoản chi sang ngày khác, kiểm tra ngày đích. Khoản chi cũ thiếu ngày vẫn xem và sửa ghi chú được. Muốn thêm chi vào bản ghi thiếu ngày, phải chọn ngày.
- **US4** Khoản chi định kỳ vượt hạn mức ở kỳ đến hạn chờ xử lý và được báo trong danh sách lịch định kỳ. App thử lại khi mở Trang chủ. Các lịch khác tiếp tục hoạt động. Một lần ghi thành công không lặp lại khi mở app.
- **US5** Bản sao lưu mới chứa chế độ hạn mức. Bản sao cũ vẫn dùng được và giữ hạn mức hiện tại. Nâng cấp giữ toàn bộ dữ liệu có sẵn và mặc định chưa bật hạn mức.

## Requirements

- **FR-001** Hạn mức là một giá trị tiền dương dùng lại mỗi ngày theo tài khoản. Người dùng có thể tắt.
- **FR-002** Tổng chi chỉ gồm khoản chi của đúng tài khoản và đúng ngày, giữa tất cả ví và danh mục.
- **FR-003** Thêm, sửa và định kỳ kiểm tra cùng quy tắc trong lúc ghi SQLite. Dữ liệu có sẵn được giữ khi đặt mức trần thấp hơn số đã chi.
- **FR-004** Giao diện Ngân sách và Trang chủ cho biết số chi và số còn lại, với trạng thái khi đã chạm hoặc vượt hạn mức. Lỗi lưu xuất hiện tại ô số tiền hoặc điều khiển ngày khi thiếu ngày.
- **FR-005** Bản sao lưu phiên bản mới chứa hạn mức và phục hồi theo tài khoản. Phiên bản cũ vẫn khôi phục được.

## Success Criteria

- **SC-001** Với mức 100.000 ₫, lưu khoản 80.000 ₫ và 20.000 ₫ trong cùng ngày. Khoản chi tiếp theo bị chặn, nhưng thêm khoản chi ở ngày tiếp theo vẫn được.
- **SC-002** Hạ hạn mức dưới số đã chi rồi sửa giảm khoản cũ thành công. Việc chuyển khoản chi vào ngày đã đầy bị chặn.
- **SC-003** Khoản định kỳ bị chặn ở đúng ngày, chờ xử lý rồi ghi một lần khi mức trần cho phép.
- **SC-004** Mức trần mới có thể sao lưu và phục hồi. Nâng cấp hoặc đọc tệp cũ giữ các bản ghi.

## Assumptions

- Đây là giới hạn ghi khoản chi trong app. Hạn mức áp dụng theo ngày giao dịch đã chọn, bao gồm cả ngày quá khứ.
- Mức trần được đặt với tối đa hai chữ số thập phân. Kiểm tra sử dụng toàn bộ số tiền đã ghi, kể cả bản ghi có độ chính xác cao hơn. Số còn có thể chi hiển thị đến hai chữ số thập phân và làm tròn xuống.
