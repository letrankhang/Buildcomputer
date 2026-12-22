---
title: 'Người dùng đăng nhập và giữ phiên an toàn'
type: feature
ticket: '1'
created: '2026-12-22'
status: built
baseline_revision: '3cc7e324dd5ecea6be5aa46826444859e7e909a4'
route: full
route_source: auto
risk: high
review: quick
review_source: pinned
lenses_ran: []
review_loop_iteration: 0
context: [docs/Dac_ta_ky_thuat_ban_PC_Laptop.html, docs/Dac_ta_he_thong_ban_PC_Laptop.html]
---

<frozen-after-approval reason="human-owned intent — do not modify unless human renegotiates">

## Intent

**Traces:** E02-REQ-01 đến E02-REQ-21; INV-1, INV-7, INV-8, INV-10

**Problem:** Hệ thống chưa có tài khoản, phiên hay phân quyền, nên chưa API nào được bảo vệ và các epic sau chưa làm được.

**Approach:** Đăng nhập bằng email và mật khẩu, access token JWT ngắn hạn trong bộ nhớ, refresh token xoay vòng trong cookie, API mặc định đóng, sáu vai trò có sẵn và một Admin tạo từ biến môi trường.

## Boundaries & Constraints

**Always:**
- INV-1: kiểm tra quyền, không kiểm tra tên vai trò. INV-7: không ghi mật khẩu, token vào log. INV-8: mọi lỗi theo ProblemDetail, gồm cả 401 và 403. INV-10: dùng được ở 360px và bằng bàn phím.
- API trạng thái, tài liệu API ở máy phát triển, health check và trang cửa hàng vẫn mở.
- Redis lỗi thì đăng nhập và kiểm tra phiên vẫn chạy.

**Never:**
- Đăng ký, OTP, đặt lại mật khẩu (story 2.2); số điện thoại (2.3); hồ sơ, khóa tài khoản, khung và chặn trang quản trị (epic S03).
- Lưu access token vào localStorage; thời gian ân hạn cho refresh token cũ.

## I/O & Edge-Case Matrix

| ID | Scenario | Input / State | Expected Output / Behavior | Error Handling |
|----|----------|--------------|---------------------------|----------------|
| REQ-01..05 | Đăng nhập đúng | Email khác hoa thường, mật khẩu đúng | 200, access token, cookie đủ thuộc tính, hạn 14 ngày hoặc 12 giờ | - |
| REQ-06, 07 | Làm mới | Token hợp lệ; token đã dùng | Token mới; 401 và hủy cả phiên | Phiên thiết bị khác không đổi |
| REQ-07 | Đồng thời | Hai request cùng một token | Nhiều nhất một thành công, cả phiên bị hủy | Không token nào sót lại |
| REQ-08..10 | Trình duyệt | Hai tab, ba request 401, tải lại trang | Vẫn đăng nhập, mỗi tab làm mới một lần | Mất mạng thì không coi là đăng xuất |
| REQ-11, 14 | Đăng xuất, CSRF | Origin đúng; Origin lạ hoặc thiếu | Hủy phiên; 403 và phiên không đổi | - |
| REQ-12, 13 | Thu hồi | Tăng token_version, Redis chạy hoặc lỗi | 401 ngay | Đọc PostgreSQL |
| REQ-15..17 | Đăng nhập sai | Email lạ, sai mật khẩu, quá 5 lần, quá giới hạn IP | Cùng lỗi 401; 429 kèm Retry-After | Redis lỗi thì cho qua, ghi ERROR |
| REQ-18, 19 | Quyền | Chưa đăng nhập; thiếu quyền | 401; 403 | ProblemDetail |
| REQ-20, 21 | Khởi động | Chưa có Admin; đã có; thiếu biến | Tạo một; giữ nguyên; cảnh báo | Mật khẩu Admin ngoài 10-128 ký tự thì dừng khởi động |

</frozen-after-approval>

## Code Map

- `backend/src/main/java/com/buildpc/common/exception/GlobalExceptionHandler.java` -- `@ExceptionHandler(Exception)` sẽ biến lỗi quyền thành 500 nếu không thêm 401, 403.
- `backend/src/main/java/com/buildpc/common/outbox/` -- `OutboxService.publish`, `OutboxHandler`: dùng lại để ghi lại `auth:ver` khi Redis lỗi.
- `backend/src/test/java/com/buildpc/architecture/ArchitectureRules.java` -- cấm vòng giữa `common` và `identity`; không sửa.
- `backend/src/test/java/com/buildpc/PostgresTestConfig.java`, `IntegrationTest.java` -- thêm Redis thật. `outbox/MutableClock.java` cần dùng chung.
- `frontend/src/lib/http.ts` -- nơi nối interceptor. `components/ui/` đã có `Button`, `Input`, `toast`.
- `infra/compose.yaml`, `infra/nginx.conf` -- API chưa nối Redis. Nginx đã ghi đè `X-Forwarded-For`.
- `frontend/e2e/smoke.spec.ts` -- đang chờ 404 ở `/api/v1/nope`; API mặc định đóng nên thành 401.

## Tasks & Acceptance

**Execution:**
- [x] `backend/pom.xml`, `application.yaml` -- thêm thư viện S02 cần cho story này, timeout Redis ngắn, tắt health của Redis
- [x] `backend/src/main/resources/db/migration/V2__identity.sql` -- app_user, role, permission, role_permission, refresh_token, sáu vai trò
- [x] `backend/.../common/security/` -- mặc định đóng, JWT RS256, kiểm tra `ver` qua interface, 401 và 403
- [x] `backend/.../common/ratelimit/` -- giới hạn bằng bucket4j, cho qua khi Redis lỗi
- [x] `backend/.../identity/` -- entity, repository, đăng nhập, phiên, token_version, Admin đầu tiên, `AuthController`
- [x] `backend/src/test/...` -- test cho mọi dòng của bảng trên
- [x] `backend/openapi.json`, `frontend/src/lib/api-types.ts` -- sinh lại
- [x] `frontend/src/lib/session.ts`, `http.ts` -- trạng thái phiên, làm mới một lần, khóa giữa các tab
- [x] `frontend/src/features/auth/`, `app/(shop)/dang-nhap/`, layout -- form, nút đăng nhập và đăng xuất
- [x] `infra/`, `.github/workflows/ci.yml`, `README.md`, `frontend/e2e/` -- biến môi trường và kịch bản E2E

**Acceptance Criteria:**
- E02-REQ-08: WHEN hai tab cùng tải lại, web phải giữ đăng nhập ở cả hai tab.
- INV-7: WHEN đăng nhập đúng hoặc sai, log phải không chứa mật khẩu hay token.
- INV-10: WHEN dùng bàn phím ở 360px, người dùng phải đăng nhập được và trang không cuộn ngang.

## Implementation Notes

- `common/redis/BackgroundConnection`: lần kết nối Redis đầu tiên chạy nền, mỗi request chờ tối đa 0,5 giây. Trước đó, API khởi động khi Redis tắt làm mỗi lần đăng nhập mất khoảng 16 giây vì phân giải tên máy.
- Kết quả: `./mvnw verify` đạt 100 test; frontend đạt lint, định dạng, kiểu, 33 test và build; E2E đạt 14 kịch bản trên bộ Docker riêng.
- Review của BMad do chính phiên viết code thực hiện nên `lenses_ran` để trống. Review bảo mật do một agent độc lập đọc code, không có lỗi mức cao hoặc trung bình.

## Plan Change Log

## Review Triage Log

| Verdict | Finding | Evidence |
|---|---|---|
| high, đã sửa | Đăng nhập mất khoảng 16 giây khi API khởi động lúc Redis tắt | Đo trên Docker: 16,4 giây trước khi sửa; 0,9 rồi 0,1 giây sau khi sửa |
| medium, đã sửa | Đổi tài khoản ở tab khác vẫn giữ dữ liệu và gửi lại thao tác của người cũ | Chưa có trang nào dùng dữ liệu riêng; nay các tab báo cho nhau, xóa dữ liệu và không gửi lại khi khác người dùng |
| low, đã sửa | Mọi API POST thêm dưới `/api/v1/auth/` tự động công khai | `SecurityConfig` nay liệt kê từng địa chỉ, có test |

## Design Notes

- Mọi thay đổi phiên khóa dòng `app_user` trước. Nếu không, một lần xoay vòng đang chạy có thể tạo token mới ngay sau khi phiên bị hủy.
- `common` khai báo interface đọc `token_version`, `identity` hiện thực, để không tạo vòng.
- Giới hạn trừ lượt trước khi kiểm tra mật khẩu và hoàn lại khi đúng, nên gửi song song không vượt được giới hạn.
- Làm mới khi không có cookie trả 204, để khách vãng lai không gây lỗi ở mỗi lần mở trang.
- Thiếu `JWT_PRIVATE_KEY` thì máy phát triển tự sinh khóa tạm; profile `prod` dừng khởi động.

## Verification

**Commands:**
- `cd backend && ./mvnw verify` -- expected: đạt
- `cd frontend && npm run lint && npm run format:check && npm run typecheck && npm test && npm run build` -- expected: đạt
- `cd infra && docker compose up -d --build --wait`, rồi `npm run test:e2e` trong `frontend/` -- expected: đạt
