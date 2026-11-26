# Mô hình dữ liệu

- Người dùng có ID, tên, mật khẩu băm có muối. Phiên app chỉ lưu ID và tên đăng nhập, loại khỏi sao lưu.
- Ví theo tài khoản có tên, số dư đầu kỳ và trạng thái lưu trữ. Danh mục theo tài khoản có loại thu/chi và trạng thái lưu trữ.
- Giao dịch theo tài khoản có số tiền dương, loại, ví, danh mục và ngày có thể NULL với dữ liệu cũ. Bản ghi chuyển ví có ví nguồn khác ví đích, ngày hợp lệ và số tiền dương.
- Ngân sách có số tiền dương và khóa tài khoản, danh mục chi, tháng. Kỳ tháng là `yyyy-MM-01`.
- Lịch định kỳ lưu quy tắc tháng, ngày gốc, ngày tiếp theo, tên, ví, danh mục và trạng thái.
- Mục tiêu có tiêu đề, số tiền dương và hạn ngày tùy chọn. Khoản đóng góp lưu số tiền dương và ngày.
- Lưu trữ ví và danh mục cho phép xem tham chiếu cũ. Chọn các mục đang hoạt động cho giao dịch mới.
