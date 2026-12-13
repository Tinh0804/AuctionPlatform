# Nhật ký Thay đổi Nghiệp vụ & Hợp đồng (`docs/update/`)

Thư mục này lưu các ghi chú **Before / After** gắn liền với từng thay đổi làm biến động quy tắc nghiệp vụ (`BR-xx`), giá/phí/cọc, giới hạn, vòng đời trạng thái, RBAC hoặc hợp đồng API/lỗi.

## Quy ước Tạo File
1. Sao chép [`_template.md`](./_template.md) thành `<YYYYMMDDHHMMSS>-<module>.md` (múi giờ `Asia/Ho_Chi_Minh`, tên module chữ thường như `auction`, `payment`, `identity`, `dispute`, `notification`, `frontend`).
2. Điền đầy đủ **Context**, **Before**, **After**, mã `BR-xx`/`FR-xx`/`PERM-*` liên quan trên NotebookLM (`2839fe57-1272-416f-be14-419a6967a377`), tác động Migration/API và kết quả kiểm chứng.
3. Commit cùng đợt với thay đổi code tương ứng (không tự commit khi chưa có yêu cầu).
