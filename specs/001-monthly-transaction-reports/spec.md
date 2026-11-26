# Đặc tả ngày giao dịch và báo cáo theo tháng

**Mã tính năng** 001-monthly-transaction-reports  
**Ngày tạo** 2026-11-26  
**Trạng thái** Sẵn sàng triển khai  
**Yêu cầu** Thêm ngày giao dịch và báo cáo thu chi theo tháng.

## User Scenarios & Testing

### US1. Ghi và sửa ngày giao dịch (P1)

Người dùng chọn ngày khoản thu hoặc chi phát sinh để báo cáo phản ánh đúng thời điểm.

- **Kiểm tra độc lập** Tạo khoản chi lùi ngày, mở lại từ Lịch sử và đổi sang ngày khác.
- **AC1** Màn hình thêm điền sẵn ngày hiện tại của thiết bị. Người dùng có thể mở lịch, chọn ngày khác và lưu.
- **AC2** Lịch sử hiển thị ngày đã lưu. Khi mở sửa, màn hình hiển thị đúng ngày cũ và lưu được ngày thay thế.
- **AC3** Xoay màn hình hoặc mở lại lịch trong lúc sửa vẫn giữ ngày đang chọn. Hủy hộp lịch giữ giá trị lúc mở.

### US2. Xem và chuyển tháng báo cáo (P1)

Người dùng xem tổng thu, tổng chi, chênh lệch và phân bổ theo danh mục của tháng.

- **Kiểm tra độc lập** Ghép giao dịch ở cuối tháng và đầu tháng sau, xem từng tháng từ Trang chủ.
- **AC1** Báo cáo mở ở tháng hiện tại. Nút tháng trước và tháng sau cập nhật tháng, năm, số liệu và biểu đồ đồng thời.
- **AC2** Người dùng xem được cả phân bổ thu lẫn phân bổ chi. Tổng hợp bao gồm tất cả giao dịch có ngày thuộc tháng đang xem.
- **AC3** Tháng trống hiển thị số 0 và thông báo phù hợp. Tháng đang xem được giữ qua xoay màn hình và khi quay lại từ biểu mẫu.
- **AC4** Thêm, sửa ngày hoặc xóa giao dịch phản ánh vào lần mở lại báo cáo. Số dư chung vẫn tính theo toàn bộ giao dịch.

### US3. Xem giao dịch cũ chưa có ngày (P2)

Người dùng tiếp tục xem và sửa các giao dịch đã tạo trước khi app hỗ trợ ngày.

- **Kiểm tra độc lập** Nạp một bản ghi cũ chưa có ngày. So sánh Lịch sử và báo cáo trước và sau khi người dùng chọn ngày.
- **AC1** Bản ghi vẫn hiện trong Lịch sử với nhãn “Chưa có ngày”. Sửa ghi chú mà chưa chọn ngày giữ nguyên trạng thái này.
- **AC2** Báo cáo tháng thông báo khi có giao dịch chưa được tính do thiếu ngày. Khi người dùng gán ngày, giao dịch xuất hiện trong tháng tương ứng.
- **AC3** Lịch sử xếp ngày mới trước. Giao dịch chưa có ngày nằm cuối, theo giao dịch tạo gần đây trước trong nhóm của mình.

### Edge Cases

- Biên tháng và năm dùng ngày dương lịch. Ngày cuối tháng, ngày nhuận và ngày đầu tháng tiếp theo được kiểm tra độc lập.
- Dữ liệu cũ có ngày trống hoặc không hợp lệ được xem là chưa có ngày.
- Giao dịch có ngày hợp lệ và thiếu danh mục vẫn được tính vào nhóm “Chưa phân loại”.
- Hủy hoặc đóng lịch chưa xác nhận giữ nguyên ngày của bản ghi.

## Requirements

### Functional Requirements

- **FR-001** Thêm giao dịch phải có ngày hợp lệ, mặc định là ngày hiện tại của thiết bị. Khi sửa, ngày đã lưu phải xuất hiện và có thể thay đổi.
- **FR-002** Lịch sử phải hiển thị ngày và sắp xếp mới trước. Bộ lọc thu và chi vẫn áp dụng cùng thứ tự.
- **FR-003** Trang chủ phải có báo cáo với tháng và năm, mở ở tháng hiện tại, chuyển tháng liền trước hoặc liền sau và giữ lựa chọn trong phiên đang xem.
- **FR-004** Báo cáo phải hiển thị tổng thu, tổng chi, chênh lệch và phân bổ theo danh mục trong tháng đang xem. Số dư chung bao quát mọi giao dịch.
- **FR-005** Giao dịch chưa có ngày phải được giữ trong Lịch sử và số dư chung, được nhận diện bằng nhãn, và chỉ vào báo cáo tháng sau khi có ngày hợp lệ.
- **FR-006** Báo cáo phải loại trừ giao dịch ngoài tháng, cập nhật sau khi có thay đổi và có trạng thái tháng trống.
- **FR-007** Thành phần chọn ngày và đổi tháng phải có nhãn hoặc mô tả tiếng Việt và dùng được ở chế độ sáng và tối.

### Key Entities

- **Giao dịch** có số tiền, loại, ghi chú, danh mục, ví và ngày phát sinh. Ngày chưa biết được giữ khi xem dữ liệu cũ.
- **Tháng báo cáo** gồm tháng dương lịch, năm, tổng thu, tổng chi, chênh lệch và các nhóm danh mục.

## Success Criteria

### Measurable Outcomes

- **SC-001** Người dùng đổi ngày và thấy đúng ngày mới trong Lịch sử sau một lần lưu.
- **SC-002** Mỗi giao dịch có ngày hợp lệ đóng góp chính xác vào một tháng, kể cả ở biên tháng và năm.
- **SC-003** Một thao tác chuyển tháng cập nhật đồng thời tiêu đề kỳ, ba số liệu và biểu đồ.
- **SC-004** Dữ liệu cũ chưa có ngày vẫn xem và sửa được. Sau khi bổ sung ngày, giao dịch chỉ hiện trong báo cáo tháng tương ứng.

## Assumptions

- Phạm vi dùng giao dịch cục bộ hiện có. Báo cáo dùng dương lịch và không yêu cầu kết nối mạng.
- Các tháng có thể duyệt tiến hoặc lùi. Người dùng quyết định ngày thực tế của giao dịch cũ khi biết ngày.
- Kỳ báo cáo nằm trên Trang chủ. Bộ lọc danh mục, ví và tìm theo ghi chú là tính năng riêng.
