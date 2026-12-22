---
type: epic
title: "Khách so sánh, lưu yêu thích và đánh giá hàng đã mua"
parent: "initiative-buildcomputer"
covers: [E17]
okrs: []
invariants: [INV-1, INV-2, INV-8, INV-10]
sources: [docs/Dac_ta_ky_thuat_ban_PC_Laptop.html, docs/Dac_ta_he_thong_ban_PC_Laptop.html]
companions: []
after: []
refined: false
risk: low
---

# Khách so sánh, lưu yêu thích và đánh giá hàng đã mua

## Description

S17, giai đoạn 2, cỡ M. Chức năng: KH-10, KH-11, KH-17, LT-04, AD-05.

## Outcome

Khách chọn hàng dựa trên bảng so sánh và đánh giá của người đã mua thật.

## Invariants

- **INV-1 — Kiểm tra quyền:** API phải kiểm tra quyền dạng `đối_tượng:hành_động` ở máy chủ, không kiểm tra tên vai trò.
- **INV-2 — Dữ liệu của khách khác:** IF khách gọi tới dữ liệu của người khác, THEN API phải trả 404.
- **INV-8 — Mẫu lỗi:** API phải trả mọi lỗi theo mẫu ProblemDetail, kèm `code` và câu tiếng Việt.
- **INV-10 — Thiết bị và bàn phím:** Giao diện phải dùng được từ bề ngang 360px và chỉ bằng bàn phím.

## Requirements

- **E17-REQ-01 — So sánh:** Hệ thống phải so sánh tối đa 4 sản phẩm cùng danh mục và làm nổi bật các dòng khác nhau. IF sản phẩm khác danh mục, THEN hệ thống phải từ chối và nói rõ lý do.
- **E17-REQ-02 — So sánh laptop:** Laptop ở các danh mục con khác nhau phải so sánh được với nhau.
- **E17-REQ-03 — Yêu thích:** Khách đăng nhập phải lưu, xem và bỏ được sản phẩm yêu thích; không ai khác xem được danh sách đó.
- **E17-REQ-04 — Quyền đánh giá:** WHEN đơn chuyển sang Hoàn thành, hệ thống phải cho khách đánh giá mỗi dòng hàng đúng một lần. IF chưa mua, THEN hệ thống phải từ chối.
- **E17-REQ-05 — Kiểm duyệt:** Đánh giá chỉ được hiện công khai sau khi người có quyền review:moderate duyệt; tên khách phải viết tắt.
- **E17-REQ-06 — Trả lời:** Người có quyền review:reply phải trả lời được đánh giá; mỗi lần duyệt, ẩn, trả lời phải có trong nhật ký.
- **E17-REQ-07 — Điểm trung bình:** Điểm trung bình chỉ tính đánh giá đang hiện và phải khớp dữ liệu JSON-LD.

## Story Coverage Matrix

| Story | Chunky Vertical Slice | Requirements Covered | Binding Invariants | OKRs Moved |
| --- | --- | --- | --- | --- |
| **S1** | Khách so sánh và lưu sản phẩm yêu thích | E17-REQ-01, E17-REQ-02, E17-REQ-03 | INV-1, INV-2, INV-8, INV-10 | - |
| **S2** | Khách đánh giá hàng đã mua, nhân viên duyệt và trả lời | E17-REQ-04, E17-REQ-05, E17-REQ-06, E17-REQ-07 | INV-1, INV-2, INV-8, INV-10 | - |

## Done when

- Chưa mua thì không đánh giá được.
- Điểm trung bình khớp dữ liệu JSON-LD.

## Boundaries

- Ngoài phạm vi: so sánh khác danh mục hoặc quá 4 món.

## References

- parent — _bmad-output/initiative-buildcomputer/initiative-buildcomputer.md, section Capabilities
- spec — docs/Dac_ta_ky_thuat_ban_PC_Laptop.html, id S17, frontend
- spec — docs/Dac_ta_he_thong_ban_PC_Laptop.html, mã KH-10, KH-11, KH-17, LT-04, AD-05

## Notes

- Assumption: Danh sách so sánh giữ trong bộ nhớ của tab, tải lại trang thì mất; đường dẫn /so-sanh chia sẻ được.
- Assumption: So sánh dùng thông số của biến thể đầu tiên đang bán.
- Assumption: Danh sách yêu thích chứa tối đa 100 sản phẩm.
- Assumption: Đơn hoàn thành trước khi có tính năng này cũng được đánh giá.
