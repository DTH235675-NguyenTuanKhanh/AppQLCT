# Quyết định kỹ thuật

- Dùng cột ngày giao dịch đã có để làm mốc. Một mức trần dùng cho mọi ngày, tính tổng theo ngày được chọn và tài khoản.
- Dùng SQLite để đọc và ghi trong cùng giao dịch, giữ thứ tự khi có nhiều khoản đến hạn. Nếu một kỳ định kỳ vượt ngưỡng, giữ nguyên ngày chờ. Sau khi đáp ứng hạn mức, ghi đúng một lần.
- Khoản chi cũ được sửa giảm ngay cả khi đã vượt trần. Phân biệt ngày thiếu với chuyển sang ngày khác để tránh ghi vượt mức qua chỉnh sửa.
- Bản sao lưu cũ không chứa lựa chọn hạn mức, vì vậy khi phục hồi tiếp tục dùng lựa chọn hiện tại của tài khoản.
