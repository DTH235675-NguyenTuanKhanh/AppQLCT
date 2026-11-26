# Công việc và thứ tự triển khai

## Phase 1. Thiết kế

- [X] T001 Chốt đặc tả, kế hoạch, mô hình dữ liệu và luồng kiểm tra.

## Phase 2. Dữ liệu và tài khoản

- [X] T002 Kiểm thử nâng cấp, băm mật khẩu, quyền sở hữu và số dư trong `app/src/androidTest/java/com/example/qlct/FinanceWorkflowsTest.java` (FR-001, FR-002).
- [X] T003 Nâng cấp SQLite v2 và xác thực tại `DbHelper.java`, `PasswordHash.java`, `MainActivity.java` và `DangKyActivity.java`. Chuyển quyền sở hữu ở các truy vấn báo cáo, lịch sử và ghi giao dịch (SC-001).

## Phase 3. Báo cáo và quản lý

- [X] T004 Thêm truy vấn ví, danh mục, số dư đầu kỳ và chuyển tiền trong `FinanceStore.java` (FR-002, FR-004, SC-002).
- [X] T005 Thêm lọc, tìm kiếm và số liệu tháng trước trong `HistoryFragment.java`, `HomeFragment.java` và layout liên quan (FR-003).
- [X] T006 Thêm quản lý ví, danh mục và ngân sách trong `FinanceToolsActivity.java` và `FinanceStore.java`. Hạn mức dương và duy nhất theo tháng, tài khoản, danh mục chi (FR-004, FR-005).

## Phase 4. Sao lưu, định kỳ và tiết kiệm

- [X] T007 Thực hiện CSV, sao lưu và khôi phục JSON có phiên bản trong `FinanceArchive.java` và giao diện quản lý (FR-006, SC-003).
- [X] T008 Thêm lịch định kỳ và mục tiêu tiết kiệm trong `FinanceStore.java` và giao diện quản lý. Giữ ngày gốc và ghi mỗi kỳ một lần. Mục tiêu có ngày đích tùy chọn (FR-007, FR-008, SC-004).

## Phase 5. Hoàn tất

- [X] T009 Build debug, chạy unit test và kiểm thử trên máy ảo. Đối chiếu các luồng chính trong `quickstart.md` (SC-005).

T002 đi trước mã kiểm thử tương ứng. T003 là điều kiện của tất cả phần tài chính. T004 cấp các lựa chọn cho T005–T008. T009 chạy sau khi có toàn bộ luồng.
