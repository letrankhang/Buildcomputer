---
type: epic
title: "Admin khai báo danh mục, thương hiệu và bộ thông số"
parent: "initiative-buildcomputer"
covers: [E04]
okrs: []
invariants: [INV-1, INV-8, INV-10]
sources: [docs/Dac_ta_ky_thuat_ban_PC_Laptop.html, docs/Dac_ta_he_thong_ban_PC_Laptop.html]
companions: []
after: []
refined: false
risk: high
---

# Admin khai báo danh mục, thương hiệu và bộ thông số

## Description

S04, giai đoạn 1, cỡ M. Chức năng: SP-02, SP-03, SP-04, LT-01, LT-02.

## Outcome

Mỗi loại hàng có bộ thông số có kiểu rõ ràng, đủ để lọc và kiểm tra tương thích sau này.

## Invariants

- **INV-1 — Kiểm tra quyền:** API phải kiểm tra quyền dạng `đối_tượng:hành_động` ở máy chủ, không kiểm tra tên vai trò.
- **INV-8 — Mẫu lỗi:** API phải trả mọi lỗi theo mẫu ProblemDetail, kèm `code` và câu tiếng Việt.
- **INV-10 — Thiết bị và bàn phím:** Giao diện phải dùng được từ bề ngang 360px và chỉ bằng bàn phím.

## Requirements

- **E04-REQ-01 — Cây danh mục:** WHEN người có quyền `product:write` thêm, sửa, ẩn hoặc xóa danh mục, API phải lưu thay đổi trong cây tối đa hai cấp.
- **E04-REQ-02 — Danh mục đang dùng:** IF danh mục còn danh mục con, còn dữ liệu trỏ tới hoặc là một loại linh kiện của PC Builder, THEN API phải từ chối xóa.
- **E04-REQ-03 — Thương hiệu:** WHEN người có quyền `product:write` thêm, sửa, ẩn hoặc xóa thương hiệu, API phải lưu thay đổi.
- **E04-REQ-04 — Đường dẫn:** WHEN không nhập slug, API phải tạo slug không dấu từ tên; IF slug đã có, THEN API phải từ chối.
- **E04-REQ-05 — Dữ liệu công khai:** WHEN bất kỳ ai gọi danh sách danh mục hoặc thương hiệu, API phải chỉ trả mục đang hiện.
- **E04-REQ-06 — Bộ thông số có sẵn:** Hệ thống phải có sẵn bộ thông số cho 8 loại linh kiện và Laptop.
- **E04-REQ-07 — Khai báo thông số:** WHEN người có quyền `product:write` thêm hoặc sửa thông số, API phải lưu nhãn, kiểu, đơn vị, giá trị chọn, bắt buộc và dùng để lọc.
- **E04-REQ-08 — Thông số để lọc:** IF thông số dạng chữ tự do được đặt làm bộ lọc, THEN API phải từ chối.
- **E04-REQ-09 — Thông số của PC Builder:** IF thao tác xóa hoặc bỏ bắt buộc một thông số của PC Builder, THEN API phải từ chối.
- **E04-REQ-10 — Danh sách dùng chung:** WHEN danh sách giá trị dùng chung thay đổi, mọi thông số cùng nhóm phải có danh sách mới.
- **E04-REQ-11 — Kiểm tra giá trị:** WHEN kiểm tra thông số của một sản phẩm, hệ thống phải nêu từng trường thiếu, sai kiểu, ngoài danh sách hoặc không có trong khai báo.
- **E04-REQ-12 — Kế thừa:** Danh mục con phải có mọi thông số của danh mục cha.

## Story Coverage Matrix

| Story | Chunky Vertical Slice | Requirements Covered | Binding Invariants | OKRs Moved |
| --- | --- | --- | --- | --- |
| **S1** | Admin quản lý danh mục và thương hiệu | E04-REQ-01, E04-REQ-02, E04-REQ-03, E04-REQ-04, E04-REQ-05 | INV-1, INV-8, INV-10 | - |
| **S2** | Admin khai báo bộ thông số | E04-REQ-06, E04-REQ-07, E04-REQ-08, E04-REQ-09, E04-REQ-10, E04-REQ-11, E04-REQ-12 | INV-1, INV-8, INV-10 | - |

## Done when

- Có sẵn bộ thông số cho 8 loại linh kiện và Laptop.
- Trường bắt buộc cho PC Builder không để trống được.

## Boundaries

- Ngoài phạm vi: sản phẩm và biến thể; thuộc epic-s05-san-pham.
- Ngoài phạm vi: luật tương thích; thuộc epic-s12-tuong-thich.

## References

- parent — _bmad-output/initiative-buildcomputer/initiative-buildcomputer.md, section Capabilities
- spec — docs/Dac_ta_ky_thuat_ban_PC_Laptop.html, id S04, dulieu
- spec — docs/Dac_ta_he_thong_ban_PC_Laptop.html, mã SP-02, SP-03, SP-04, LT-01, LT-02

## Notes

- Assumption: Mã và kiểu của thông số không đổi được sau khi tạo, vì sản phẩm lưu giá trị theo mã đó.
- Assumption: Cache cây danh mục trong Redis làm cùng trang cửa hàng ở epic-s07-cua-hang, khi có lượt đọc thật.
- Assumption: Chỉ Admin có sẵn quyền `product:write`, theo ma trận phân quyền.
