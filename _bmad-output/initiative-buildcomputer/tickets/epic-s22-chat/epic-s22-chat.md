---
type: epic
title: "Khách chat trực tiếp với nhân viên"
parent: "initiative-buildcomputer"
covers: [E22]
okrs: []
invariants: [INV-1, INV-2, INV-8, INV-10]
sources: [docs/Dac_ta_ky_thuat_ban_PC_Laptop.html, docs/Dac_ta_he_thong_ban_PC_Laptop.html]
companions: []
after: []
refined: false
risk: medium
---

# Khách chat trực tiếp với nhân viên

## Description

S22, giai đoạn 3, cỡ L. Chức năng: KH-19.

## Outcome

Khách hỏi và nhận trả lời ngay trên website, lịch sử không mất khi rớt mạng.

## Invariants

- **INV-1 — Kiểm tra quyền:** API phải kiểm tra quyền dạng `đối_tượng:hành_động` ở máy chủ, không kiểm tra tên vai trò.
- **INV-2 — Dữ liệu của khách khác:** IF khách gọi tới dữ liệu của người khác, THEN API phải trả 404.
- **INV-8 — Mẫu lỗi:** API phải trả mọi lỗi theo mẫu ProblemDetail, kèm `code` và câu tiếng Việt.
- **INV-10 — Thiết bị và bàn phím:** Giao diện phải dùng được từ bề ngang 360px và chỉ bằng bàn phím.

## Requirements

- **E22-REQ-01 — Khung chat:** Khách đã đăng nhập phải nhắn được cho cửa hàng từ mọi trang của cửa hàng.
- **E22-REQ-02 — Tức thời:** WHEN một bên gửi tin, bên kia phải thấy tin mà không cần tải lại trang.
- **E22-REQ-03 — Rớt mạng:** WHEN mất kết nối rồi nối lại, tin của cả hai phía phải đủ và không bị lặp.
- **E22-REQ-04 — Lịch sử:** Khách và nhân viên phải xem lại được các tin cũ.
- **E22-REQ-05 — Phân công:** Mỗi khách do một nhân viên phụ trách; người khác phải bấm nhận trước khi trả lời.
- **E22-REQ-06 — Đang chờ:** Nhân viên phải thấy khách nào chưa được trả lời, ở màn chat và trang tổng quan.
- **E22-REQ-07 — Quyền xem:** Khách chỉ đọc được cuộc chat của mình; nhân viên cần quyền `chat:reply`.
- **E22-REQ-08 — Tải máy chủ:** Mỗi khách gửi tối đa 20 tin mỗi phút, mỗi tin tối đa 2000 ký tự.

## Story Coverage Matrix

| Story | Chunky Vertical Slice | Requirements Covered | Binding Invariants | OKRs Moved |
| --- | --- | --- | --- | --- |
| **S1** | Khách chat với nhân viên và không mất tin khi rớt mạng | E22-REQ-01, E22-REQ-02, E22-REQ-03, E22-REQ-04, E22-REQ-05, E22-REQ-06, E22-REQ-07, E22-REQ-08 | INV-1, INV-2, INV-8, INV-10 | - |

## Done when

- Mất kết nối rồi nối lại không mất tin nhắn.

## Boundaries

- Ngoài phạm vi: trả lời tự động.

## References

- parent — _bmad-output/initiative-buildcomputer/initiative-buildcomputer.md, section Capabilities
- spec — docs/Dac_ta_ky_thuat_ban_PC_Laptop.html, id S22, api
- spec — docs/Dac_ta_he_thong_ban_PC_Laptop.html, mã KH-19

## Notes

- Assumption: "Trả lời tự động" nằm ngoài phạm vi vì đặc tả chỉ nói trao đổi với nhân viên.
- Assumption: Người trả lời đầu tiên là người phụ trách; nhân viên khác thay ca bằng nút "Nhận trả lời".
- Assumption: Mỗi khách có một cuộc chat duy nhất. Khách chưa đăng nhập được dẫn tới trang đăng nhập hoặc form liên hệ.
- Decision: Kết nối WebSocket chỉ báo "có thay đổi"; nội dung luôn đọc qua API từ PostgreSQL nên rớt mạng không làm mất tin. Nếu mạng chặn WebSocket, trang tự hỏi lại mỗi 5 giây.
- Decision: Tin báo chỉ tới các kết nối trên cùng một máy chủ API. Khi chạy nhiều máy chủ, trang vẫn tự hỏi lại mỗi 60 giây; muốn tức thời thì cần chuyển tin báo qua Redis.
