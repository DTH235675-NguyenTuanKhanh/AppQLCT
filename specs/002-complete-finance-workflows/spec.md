# Đặc tả hoàn thiện quản lý tài chính

**Mã tính năng** 002-complete-finance-workflows  
**Ngày** 2026-11-26

## User Scenarios & Testing

- **US1, nền tảng.** Hai tài khoản đăng nhập trên cùng thiết bị và chỉ thấy dữ liệu của mình. Tài khoản đã tạo ở bản cũ vẫn đăng nhập được. Sửa, xóa hoặc chuyển tiền cho kết quả đúng trên ví.
- **US2, báo cáo.** Lịch sử tìm theo ghi chú và lọc theo loại, ví, danh mục. Báo cáo hiển thị số liệu tháng trước cạnh tháng được chọn.
- **US3, ví và danh mục.** Tạo ví với số dư đầu kỳ, đổi tên, xem số dư, chuyển tiền giữa hai ví. Tạo, đổi tên và lưu trữ danh mục hoặc ví đã dùng.
- **US4, ngân sách.** Đặt một hạn mức theo danh mục chi và tháng. Xem đã chi, còn lại và trạng thái khi đạt 80% hoặc 100%. Trang chủ có nhắc nếu có ngân sách gần giới hạn trong kỳ đang xem.
- **US5, dữ liệu.** Chọn nơi lưu CSV để mở bằng Excel và tạo bản sao lưu. Phục hồi một bản sao hợp lệ vào tài khoản đang mở sau khi xác nhận thay thế. Tệp lỗi để nguyên dữ liệu.
- **US6, định kỳ và tiết kiệm.** Tạo hoặc tạm dừng khoản thu chi lặp theo tháng. Giao dịch đến hạn được ghi đúng một lần khi dùng app. Tạo mục tiêu tiết kiệm và ghi nhận các khoản đóng góp để xem tiến độ.

## Requirements

- **FR-001** Tất cả dữ liệu tài chính có chủ sở hữu. Mật khẩu được băm có muối. Cơ sở dữ liệu cũ được nâng cấp giữ giao dịch, tài khoản, ngày và thông tin ví.
- **FR-002** Thêm, sửa, xóa và chuyển tiền cập nhật số dư theo dữ liệu nguồn. Chuyển ví không tính vào tổng thu, tổng chi hay ngân sách.
- **FR-003** Báo cáo hỗ trợ đối chiếu tháng liền trước. Lịch sử có tìm kiếm ghi chú, lọc ví và danh mục cùng loại.
- **FR-004** Quản lý danh mục và ví cho phép thêm, đổi tên, lưu trữ và kích hoạt lại. Ví mới có số dư đầu kỳ.
- **FR-005** Hạn mức dương và duy nhất theo tháng, tài khoản, danh mục chi. Trạng thái cảnh báo tại 80% và 100%.
- **FR-006** CSV và bản sao lưu chỉ chứa dữ liệu tài chính của tài khoản hiện tại. Phục hồi kiểm tra định dạng và quan hệ, ghi toàn bộ trong một giao dịch SQLite.
- **FR-007** Lịch định kỳ theo tháng giữ ngày gốc khi tháng ngắn. Cập nhật ngày tiếp theo và phát sinh giao dịch cùng lúc.
- **FR-008** Mục tiêu có số tiền đích, tùy chọn ngày đích và lịch sử đóng góp. Đóng góp chỉ theo dõi tiến độ mục tiêu.

## Success Criteria

- **SC-001** Hai tài khoản không nhìn thấy hoặc chỉnh sửa bản ghi của nhau.
- **SC-002** Chuyển nội bộ làm số dư mỗi ví thay đổi đúng, tổng số dư và báo cáo thu chi không đổi.
- **SC-003** Sao lưu và phục hồi tái tạo số liệu, quy tắc định kỳ, chuyển ví và mục tiêu của tài khoản.
- **SC-004** Mở app hai lần ở cùng một ngày không tạo giao dịch định kỳ trùng.
- **SC-005** Kiểm tra các quy trình chính trên bản APK debug và SQLite thiết bị.

## Assumptions

- App hoạt động ngoại tuyến. Nhắc ngân sách hiển thị trong app. Khoản định kỳ đến hạn được ghi khi người dùng mở app, không có thông báo nền.
- Bản sao lưu là tệp JSON tài chính không chứa mật khẩu. Phục hồi thay thế dữ liệu tài chính của tài khoản hiện tại sau xác nhận.
- Hệ thống lưu trữ danh mục và ví thay vì xóa lịch sử đang tham chiếu. Số dư đầu kỳ có thể âm.
- Tiến độ mục tiêu tách khỏi sổ giao dịch. Người dùng tự ghi khoản dành riêng.
