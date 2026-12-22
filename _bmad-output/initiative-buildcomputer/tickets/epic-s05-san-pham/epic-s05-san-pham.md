---
type: epic
title: "Admin đăng bán sản phẩm có biến thể, giá và ảnh"
parent: "initiative-buildcomputer"
covers: [E05]
okrs: []
invariants: [INV-1, INV-3, INV-8, INV-10]
sources: [docs/Dac_ta_ky_thuat_ban_PC_Laptop.html, docs/Dac_ta_he_thong_ban_PC_Laptop.html]
companions: []
after: []
refined: false
risk: medium
---

# Admin đăng bán sản phẩm có biến thể, giá và ảnh

## Description

S05, giai đoạn 1, cỡ L. Chức năng: SP-01, SP-05, SP-06, SP-08, LT-06, LT-07.

## Outcome

Admin tạo sản phẩm với thông số được kiểm tra, giá khuyến mãi tự hết hạn và ảnh đã xử lý.

## Invariants

- **INV-1 — Kiểm tra quyền:** API phải kiểm tra quyền dạng `đối_tượng:hành_động` ở máy chủ, không kiểm tra tên vai trò.
- **INV-3 — Tiền:** Hệ thống phải lưu và tính tiền bằng số nguyên, đơn vị đồng.
- **INV-8 — Mẫu lỗi:** API phải trả mọi lỗi theo mẫu ProblemDetail, kèm `code` và câu tiếng Việt.
- **INV-10 — Thiết bị và bàn phím:** Giao diện phải dùng được từ bề ngang 360px và chỉ bằng bàn phím.

## Requirements

- **E05-REQ-01 — Quản lý sản phẩm:** WHEN người có quyền `product:write` thêm, sửa, ẩn hoặc tìm sản phẩm, API phải lưu và trả đúng sản phẩm theo tên, SKU, danh mục và trạng thái.
- **E05-REQ-02 — Điều kiện hiện sản phẩm:** IF sản phẩm không có biến thể nào đang bán, THEN API phải từ chối hiện sản phẩm.
- **E05-REQ-03 — Xóa sản phẩm:** IF sản phẩm hoặc biến thể đã phát sinh giao dịch, THEN API phải từ chối xóa.
- **E05-REQ-04 — Biến thể:** API phải lưu SKU duy nhất, tên, giá và thông số riêng cho từng biến thể.
- **E05-REQ-05 — Kiểm tra thông số:** WHEN lưu biến thể, API phải báo lỗi theo từng thông số sai với khai báo của danh mục.
- **E05-REQ-06 — Giá khuyến mãi:** API phải yêu cầu giá khuyến mãi nhỏ hơn giá niêm yết, có lúc bắt đầu và kết thúc; ngoài khoảng đó giá bán phải là giá niêm yết.
- **E05-REQ-07 — Nhật ký đổi giá:** WHEN giá thay đổi, API phải ghi nhật ký trong cùng transaction.
- **E05-REQ-08 — Đường dẫn cũ:** WHEN slug thay đổi, API phải giữ slug cũ cho đúng sản phẩm đó và không cấp cho sản phẩm khác.
- **E05-REQ-09 — Bảo hành:** API phải lưu số tháng và chính sách bảo hành của sản phẩm.
- **E05-REQ-10 — Sửa cùng lúc:** IF hai người cùng sửa một bản, THEN API phải từ chối lần lưu sau.
- **E05-REQ-11 — Tải ảnh:** WHEN tải ảnh lên, API phải kiểm tra nội dung thật, tối đa 5 MB, nén lại và đặt tên mới.
- **E05-REQ-12 — Ảnh giả:** IF tệp không phải ảnh, THEN API phải từ chối dù đuôi tệp là gì.
- **E05-REQ-13 — Sắp xếp ảnh:** WHEN đổi thứ tự hoặc xóa ảnh, API phải lưu thứ tự mới; ảnh đầu tiên là ảnh đại diện.

## Story Coverage Matrix

| Story | Chunky Vertical Slice | Requirements Covered | Binding Invariants | OKRs Moved |
| --- | --- | --- | --- | --- |
| **S1** | Admin đăng bán sản phẩm có biến thể và giá | E05-REQ-01, E05-REQ-02, E05-REQ-03, E05-REQ-04, E05-REQ-05, E05-REQ-06, E05-REQ-07, E05-REQ-08, E05-REQ-09, E05-REQ-10 | INV-1, INV-3, INV-8, INV-10 | - |
| **S2** | Admin tải và sắp xếp ảnh sản phẩm | E05-REQ-11, E05-REQ-12, E05-REQ-13 | INV-1, INV-3, INV-8, INV-10 | - |

## Done when

- Giá khuyến mãi tự hết hạn đúng giờ.
- Đổi slug thì đường dẫn cũ chuyển hướng 301.
- File không phải ảnh bị từ chối dù đổi đuôi.

## Boundaries

- Ngoài phạm vi: số lượng tồn; thuộc epic-s06-kho.
- Ngoài phạm vi: trang xem cho khách; thuộc epic-s07-cua-hang.
- Bàn giao: sự kiện đổi sản phẩm và giá để epic-s07-cua-hang làm mới trang.

## References

- parent — _bmad-output/initiative-buildcomputer/initiative-buildcomputer.md, section Capabilities
- spec — docs/Dac_ta_ky_thuat_ban_PC_Laptop.html, id S05, dulieu, redis, baomat
- spec — docs/Dac_ta_he_thong_ban_PC_Laptop.html, mã SP-01, SP-05, SP-06, SP-08, LT-06, LT-07

## Notes

- Open question: Dữ liệu sản phẩm ban đầu lấy từ đâu? Phương án tạm: nhập tay; có file Excel thì thêm nhập hàng loạt.
- Assumption: Chuyển hướng 301 nằm ở trang chi tiết của epic-s07-cua-hang; epic này lưu sẵn đường dẫn cũ.
- Assumption: Sự kiện làm mới trang được thêm cùng epic-s07-cua-hang, khi đã có nơi nhận.
- Assumption: Kiểu tồn "ghép từ linh kiện" của PC bộ thuộc giai đoạn 2.
