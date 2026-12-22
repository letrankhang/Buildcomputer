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
