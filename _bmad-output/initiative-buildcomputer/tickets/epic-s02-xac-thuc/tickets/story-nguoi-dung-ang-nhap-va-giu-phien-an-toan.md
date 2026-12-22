---
id: 1
type: story
title: "Người dùng đăng nhập và giữ phiên an toàn"
parent: epic-s02-xac-thuc
covers: [E02-REQ-01, E02-REQ-02, E02-REQ-03, E02-REQ-04, E02-REQ-05, E02-REQ-06, E02-REQ-07, E02-REQ-08, E02-REQ-09, E02-REQ-10, E02-REQ-11, E02-REQ-12, E02-REQ-13, E02-REQ-14, E02-REQ-15, E02-REQ-16, E02-REQ-17, E02-REQ-18, E02-REQ-19, E02-REQ-20, E02-REQ-21]
invariants: [INV-1, INV-7, INV-8, INV-10]
context: [docs/Dac_ta_ky_thuat_ban_PC_Laptop.html, docs/Dac_ta_he_thong_ban_PC_Laptop.html]
after: []
refined: true
hitl: false
risk: high
---

# Người dùng đăng nhập và giữ phiên an toàn

## Description

Người có tài khoản đăng nhập bằng email, không bị đăng xuất khi tải lại trang hay mở nhiều tab, và phiên bị lấy cắp thì bị hủy. Story này cũng dựng vai trò, quyền và Admin đầu tiên cho các epic sau.

## Requirements

- **E02-REQ-01 — Đăng nhập:** WHEN người dùng gửi đúng email và mật khẩu, API phải mở một phiên mới.
- **E02-REQ-02 — Access token:** API phải ký access token bằng RS256, hạn 15 phút, chỉ chứa mã người dùng, vai trò, quyền và `ver`.
- **E02-REQ-03 — Cookie refresh:** API phải đặt refresh token trong cookie `HttpOnly`, `Secure`, `SameSite=Strict`, `Path=/api/v1/auth`.
- **E02-REQ-04 — Refresh token lưu dạng băm:** API phải chỉ lưu băm SHA-256 của refresh token.
- **E02-REQ-05 — Hạn phiên:** API phải đặt hạn refresh token là 14 ngày với khách và 12 giờ với nhân viên.
- **E02-REQ-06 — Xoay vòng:** WHEN trình duyệt làm mới phiên, API phải thay refresh token cũ bằng token mới.
- **E02-REQ-07 — Dùng lại token cũ:** IF một refresh token đã dùng được gửi lại, THEN API phải hủy cả phiên đó.
- **E02-REQ-08 — Nhiều tab:** WHILE nhiều tab cùng cần làm mới phiên, web phải làm mới lần lượt để không tab nào bị đăng xuất.
- **E02-REQ-09 — Nhiều request:** WHEN nhiều request trong một tab cùng nhận 401, web phải chỉ làm mới phiên một lần.
- **E02-REQ-10 — Tải lại trang:** WHEN người dùng tải lại trang trong hạn phiên, web phải khôi phục phiên mà không hỏi mật khẩu.
- **E02-REQ-11 — Đăng xuất:** WHEN người dùng đăng xuất, API phải hủy phiên hiện tại.
- **E02-REQ-12 — Token bị thu hồi:** IF `ver` trong access token cũ hơn giá trị hiện tại, THEN API phải trả 401.
- **E02-REQ-13 — Redis lỗi khi kiểm tra token:** IF Redis lỗi, THEN API phải đọc `token_version` từ PostgreSQL.
- **E02-REQ-14 — Chống CSRF:** IF header `Origin` không thuộc website, THEN API phải từ chối làm mới phiên và đăng xuất.
- **E02-REQ-15 — Không lộ tài khoản khi đăng nhập:** IF email không tồn tại hoặc mật khẩu sai, THEN API phải trả cùng một lỗi trong thời gian tương đương.
- **E02-REQ-16 — Giới hạn theo tài khoản:** IF một tài khoản nhập sai 5 lần trong 15 phút, THEN API phải trả 429 kèm `Retry-After`.
- **E02-REQ-17 — Giới hạn theo IP:** IF một IP vượt giới hạn đăng nhập, THEN API phải trả 429 kèm `Retry-After`.
- **E02-REQ-18 — Mặc định cần đăng nhập:** IF request chưa đăng nhập gọi API không được khai báo công khai, THEN API phải trả 401.
- **E02-REQ-19 — Thiếu quyền:** IF người dùng thiếu quyền mà API yêu cầu, THEN API phải trả 403.
- **E02-REQ-20 — Băm mật khẩu:** API phải băm mật khẩu bằng Argon2id với 19 MiB bộ nhớ, 2 vòng, 1 luồng.
- **E02-REQ-21 — Admin đầu tiên:** IF chưa có Admin nào khi khởi động, THEN API phải tạo một Admin từ biến môi trường.

## Invariants & Boundaries

- Binding invariants: `INV-1` (Kiểm tra quyền), `INV-7` (Bí mật trong log), `INV-8` (Mẫu lỗi), `INV-10` (Thiết bị và bàn phím)
- Must not change: API trạng thái, tài liệu API ở máy phát triển và health check vẫn mở như S01.
- Must not change: trang cửa hàng vẫn xem được khi chưa đăng nhập.
- Ngoài phạm vi: đăng ký, OTP, quên mật khẩu (story 2); số điện thoại (story 3); màn quản trị tài khoản (epic-s03-phan-quyen).

## Verification

| Case / ID | Input / Condition | Expected Observable Output | Check Method |
| --- | --- | --- | --- |
| E02-REQ-01 | Email và mật khẩu đúng | 200, có access token và cookie refresh | Integration test |
| E02-REQ-02 | Giải mã access token vừa nhận | RS256, hạn 15 phút, không có email hay số điện thoại | Integration test |
| E02-REQ-03 | Đọc header `Set-Cookie` | Đủ 4 thuộc tính `HttpOnly`, `Secure`, `SameSite=Strict`, `Path=/api/v1/auth` | Integration test |
| E02-REQ-04 | Đọc bảng `refresh_token` sau khi đăng nhập | Có băm SHA-256, không có token gốc | Integration test |
| E02-REQ-05 | Đăng nhập bằng tài khoản khách, rồi tài khoản nhân viên | Hạn 14 ngày, rồi 12 giờ; quá hạn thì làm mới trả 401 | Integration test, đồng hồ giả |
| E02-REQ-06 | Làm mới bằng token hợp lệ | Có token mới, token cũ không dùng được nữa | Integration test |
| E02-REQ-07 | Gửi lại token đã dùng | 401; token mới nhất của phiên đó cũng bị từ chối; phiên trên thiết bị khác vẫn còn | Integration test |
| E02-REQ-08 | Hai tab cùng làm mới phiên | Cả hai tab vẫn đăng nhập | Playwright |
| E02-REQ-09 | Ba request cùng nhận 401 | Chỉ một lần gọi làm mới, cả ba request thành công | Vitest, msw |
| E02-REQ-10 | Tải lại trang sau khi đăng nhập | Vẫn đăng nhập; `localStorage` không có access token | Playwright |
| E02-REQ-11 | Đăng xuất rồi làm mới bằng cookie cũ | 401, giao diện về trạng thái chưa đăng nhập | Integration test, Playwright |
| E02-REQ-12 | Tăng `token_version`, rồi dùng access token cũ | 401 ngay ở request kế tiếp | Integration test |
| E02-REQ-13 | Tắt Redis, gọi API bằng token hợp lệ, rồi bằng token có `ver` cũ | Token hợp lệ chạy được, token cũ nhận 401 | Integration test |
| E02-REQ-14 | Làm mới và đăng xuất với `Origin` lạ | Bị từ chối, phiên không đổi | Integration test |
| E02-REQ-15 | Email không tồn tại, rồi mật khẩu sai | Cùng mã HTTP, `code` và câu lỗi; cả hai đều có bước băm mật khẩu | Integration test |
| E02-REQ-16 | Sai 5 lần rồi thử lần 6 với mật khẩu đúng; lặp lại với email không tồn tại | 429 kèm `Retry-After` ở cả hai trường hợp; hết 15 phút thì thử lại được | Integration test |
| E02-REQ-17 | Một IP nhập sai vượt giới hạn trên nhiều tài khoản | 429 kèm `Retry-After` | Integration test |
| E02-REQ-18 | Gọi một API không khai báo công khai khi chưa đăng nhập | 401 theo mẫu ProblemDetail; `GET /api/v1/status` vẫn trả 200 | Integration test |
| E02-REQ-19 | Gọi API cần quyền mà tài khoản không có | 403 theo mẫu ProblemDetail | Integration test, API mẫu trong test |
| E02-REQ-20 | Đọc mật khẩu đã lưu | Chuỗi Argon2id với 19 MiB, 2 vòng, 1 luồng | Unit test |
| E02-REQ-21 | Khởi động khi chưa có Admin, rồi khởi động lại | Có đúng một Admin; lần sau không tạo thêm, không đổi mật khẩu | Integration test |
| INV-7 | Đọc log sau khi đăng nhập đúng và sai | Không có mật khẩu hay token | Integration test |
| INV-10 | Đăng nhập chỉ bằng bàn phím ở bề ngang 360px | Đăng nhập được, không phải cuộn ngang | Playwright |

Verify: Trên Docker Compose, Admin đầu tiên đăng nhập, tải lại trang và mở hai tab vẫn còn phiên; gửi lại refresh token cũ thì phiên bị hủy; sai mật khẩu lần thứ 6 thì nhận thông báo chờ.

## References

- parent — _bmad-output/initiative-buildcomputer/tickets/epic-s02-xac-thuc/epic-s02-xac-thuc.md
- spec — docs/Dac_ta_ky_thuat_ban_PC_Laptop.html, id S02, baomat, redis, api, frontend, docker
- spec — docs/Dac_ta_he_thong_ban_PC_Laptop.html, mã KH-01, KH-02, KH-03, id dathang

## Notes

- Decision: 2026-12-22, chủ repo duyệt. Vai trò được tạo sẵn gồm Khách hàng, Nhân viên bán hàng, Nhân viên kho, Kỹ thuật viên, Người viết nội dung và Admin. Mỗi tài khoản có một vai trò.
- Decision: 2026-12-22, chủ repo duyệt. Thiếu biến môi trường của Admin đầu tiên thì API vẫn chạy và ghi cảnh báo vào log.
- Decision: 2026-12-22, chủ repo duyệt. Khách và nhân viên dùng chung một trang đăng nhập.
- Kiểm tra thêm vì rủi ro cao: chạy `/security-review` trên nhánh trước khi gộp PR.
- Ràng buộc từ S01: luật kiến trúc cấm module phụ thuộc vòng, nên phần bảo mật dùng chung không được gọi ngược vào module tài khoản.
- Các quyết định khác áp dụng cho story này nằm ở Notes của epic: hạn phiên khi làm mới, giới hạn theo IP, Redis lỗi khi đăng nhập.
