# Mô hình dữ liệu

## Giao dịch

| Trường | Ràng buộc |
|---|---|
| `MaGiaoDich` | Mã giao dịch hiện có, dùng làm thứ tự phụ. |
| `NgayThang` | Ngày Gregorian hợp lệ dạng `yyyy-MM-dd`, cho phép NULL với giao dịch cũ. Ngày trống hoặc sai định dạng được coi là chưa có ngày. |
| `SoTien`, `Loai` | Số tiền dương và loại 0 chi hoặc 1 thu cho giao dịch mới. |
| `MaDanhMuc`, `MaVi` | Quan hệ hiện có. Danh mục thiếu hiển thị là “Chưa phân loại”. |

Giao dịch cũ giữ trạng thái chưa có ngày khi chỉ sửa ghi chú hoặc trường khác. Khi xác nhận ngày hợp lệ, bản ghi đi vào báo cáo của kỳ tương ứng.

## Tháng báo cáo

- Kỳ được nhận diện bằng ngày đầu tháng. Cận dưới bao gồm và cận trên loại trừ.
- Số liệu dẫn xuất gồm tổng thu, tổng chi, chênh lệch thu trừ chi và các khoản theo loại, danh mục.
- Số dư chung bao gồm giao dịch chưa có ngày. Báo cáo tháng bao gồm giao dịch có ngày hợp lệ trong kỳ.
