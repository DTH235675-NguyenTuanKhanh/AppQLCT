# Công việc cho ngày giao dịch và báo cáo tháng

## Format

Mỗi mục có mã T và mã kịch bản khi áp dụng.

## Phase 1. Chuẩn bị

- [X] T001 Đặc tả cách xử lý ngày và báo cáo, khởi tạo hiến chương, kế hoạch và hợp đồng giao diện trong `specs/001-monthly-transaction-reports/`.

## Phase 2. Nền tảng

- [X] T002 Viết kiểm thử biên tháng, năm, ngày nhuận và chuyển đổi UTC ở `app/src/test/java/com/example/qlct/TransactionDatesTest.java`. Viết kiểm thử SQLite cho tổng hợp, dữ liệu cũ và sửa ngày ở `app/src/androidTest/java/com/example/qlct/MonthlyTransactionsTest.java` (FR-004, FR-005, FR-006, SC-002).
- [X] T003 Cài đặt `TransactionDates.java` và truy vấn dùng cận tháng tại `DbHelper.java`. Ngày Gregorian hợp lệ dạng `yyyy-MM-dd`, cho phép NULL với giao dịch cũ. Ngày trống hoặc sai định dạng được coi là chưa có ngày (FR-001, FR-004, FR-005, FR-006).

## Phase 3. Ghi và sửa ngày

- [X] T004 [US1] Thêm bộ chọn ngày Material, lưu và khôi phục lựa chọn tại `ThemGiaoDichActivity.java` và `activity_them_giao_dich.xml`. Cập nhật đường lưu trong `DbHelper.java` để sửa ngày không làm lệch số dư ví (FR-001, FR-007, SC-001).
- [X] T005 [US1] Hiển thị lịch sử theo ngày và truyền ngày khi sửa tại `HistoryFragment.java` và `ql_transaction_row.xml` (FR-002, FR-005, SC-001).

## Phase 4. Xem báo cáo theo tháng

- [X] T006 [US2] Ghép bộ đổi tháng, thẻ tổng hợp, chênh lệch và biểu đồ với truy vấn tháng tại `HomeFragment.java`, `fragment_home.xml` và tài nguyên `app/src/main/res/`. Giữ số dư chung và tháng đang xem (FR-003, FR-004, FR-006, FR-007, SC-002, SC-003).

## Phase 5. Tương thích dữ liệu cũ

- [X] T007 [US3] Đối chiếu dữ liệu thiếu ngày, nhãn trong Lịch sử, thông tin loại trừ khỏi tháng và khả năng gán lại ngày tại `DbHelper.java`, `HistoryFragment.java` và `HomeFragment.java` (FR-005, SC-004).

## Phase 6. Xác minh

- [X] T008 Build và chạy unit test, kiểm thử SQLite trên máy ảo, kiểm tra luồng UI theo `quickstart.md`. Đối chiếu kết quả với đặc tả.

## Dependencies & Execution Order

Hoàn thành T002 trước phần mã tương ứng. T004 và T005 cần kiểu ngày và truy vấn của T003. T006 dùng truy vấn tháng. T007 đối chiếu hai màn hình đã cập nhật. T008 xác nhận toàn bộ luồng.

## Implementation Strategy

Hoàn tất lưu và hiển thị ngày trước, nối báo cáo tháng sau và kiểm tra bằng dữ liệu hợp lệ, thiếu ngày và nằm ở ranh giới tháng.
