# Nghiên cứu kỹ thuật

## Ngày dương lịch

**Quyết định** Ghi ISO theo lịch Gregorian trong cột ngày hiện có. Dùng múi giờ cục bộ để xác định “hôm nay” và UTC để chuyển chọn ngày của Material.

**Lý do** Cột đã có trong SQLite phiên bản 1. Material 1.10 biểu diễn một ngày ở nửa đêm UTC. GregorianCalendar hỗ trợ API 25 mà không cần phụ thuộc mới. [Mã nguồn Material](https://raw.githubusercontent.com/material-components/material-components-android/1.10.0/lib/java/com/google/android/material/datepicker/UtcDates.java) · [API LocalDate](https://developer.android.com/reference/java/time/LocalDate)

**Phương án đã cân nhắc** Lưu timestamp tạo bản ghi có thể gây nhầm ngày giao dịch khi đổi múi giờ. Lấy ngày hiện tại cho giao dịch cũ tạo số liệu tháng thiếu căn cứ.

## Tổng hợp tháng

**Quyết định** Dùng cận từ ngày đầu tháng đến trước ngày đầu tháng tiếp theo, đồng thời kiểm tra ngày lưu là dạng chuẩn. Một truy vấn nhóm theo loại và danh mục cấp dữ liệu cho thẻ số liệu và biểu đồ.

**Lý do** Cận nửa mở phân tách chính xác các tháng. Kiểm tra chuẩn hóa với `date(NgayThang, '+0 days')` từ chối ngày vượt tháng và chuỗi có giờ. Dùng nhóm danh mục rỗng để giữ tổng số liệu khi bản ghi thiếu danh mục. [Hàm ngày SQLite](https://www.sqlite.org/lang_datefunc.html)

**Phương án đã cân nhắc** Lấy tổng và biểu đồ từ hai truy vấn riêng tạo hai nơi định nghĩa phạm vi ngày. Gán lại ngày thiếu sẽ làm thay đổi các tháng đã có.

## Sửa ngày của giao dịch

**Quyết định** Tính phần thay đổi số dư ví từ bản ghi cũ và giá trị mới trong cùng giao dịch SQLite.

**Lý do** Đường lưu cũ áp dụng lại toàn bộ số tiền vào ví khi sửa. Đặt ngày cho giao dịch cũ phải giữ nguyên số dư ví nếu số tiền, loại và ví không đổi.

**Phương án đã cân nhắc** Thêm đường lưu riêng cho ngày làm trùng quy tắc và khó sử dụng khi người dùng sửa nhiều trường cùng lúc.
