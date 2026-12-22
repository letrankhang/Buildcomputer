<!-- bmad:context -->
<!-- Verified 2026-12-22 against 5a276b3. Managed by bmad-project-context; edits inside this block are replaced on refresh. Keep anything you want preserved outside the markers. -->

## Buildcomputer

Website bán PC, laptop, linh kiện và PC Builder. Backend Java 21, Spring Boot 4, PostgreSQL, Redis; frontend Next.js 16, TypeScript. Hiện chưa có code: `backend/`, `frontend/`, `infra/` được tạo ở spec S01.

## Quy định

- Không commit hay push thẳng lên `main`. Mỗi spec một nhánh, ví dụ `feat/s01-nen-tang`, rồi mở PR. Chủ repo tự gộp PR.
- Commit và PR chỉ mang danh tính git của chủ repo. KHÔNG thêm `Co-Authored-By`, "Generated with" hay nhắc đến công cụ AI.
- Hỏi trước khi thêm thư viện nằm ngoài mục `congnghe` của spec kỹ thuật.
- Commit message, nội dung PR, chú thích và tên trong code: tiếng Anh. Giao diện, thông báo lỗi cho người dùng và tài liệu: tiếng Việt.
- Lập kế hoạch và viết code theo Superpowers. Chỉ dùng skill `bmad-*` khi được gọi đích danh.
- Lưu thiết kế ở `docs/specs/Sxx-ten/spec.md`, kế hoạch ở `plan.md` cùng thư mục, không dùng `docs/superpowers/`.
- Không sửa tay `_bmad/scripts/` và `.claude/skills/bm*`; dùng `npx bmad-method update`.

## Tài liệu ở đâu

- Làm một spec Sxx: đọc phần tử `id="Sxx"` trong `docs/Dac_ta_ky_thuat_ban_PC_Laptop.html`, rồi tra các mã chức năng của nó trong `docs/Dac_ta_he_thong_ban_PC_Laptop.html`.
- Hai file này lớn và chứa nhiều SVG: tìm theo `id` hoặc mã chức năng, không đọc cả file.
- Trong spec kỹ thuật: backend `backend`, `jpa`; bảng dữ liệu `dulieu`; API `api`; bảo mật `baomat`; giao diện `frontend`; câu hỏi chưa chốt `ruiro`.

## Chạy và kiểm tra

- TODO (S01): ghi lệnh chạy, test và build thật sau khi có code.
- Node từ 24.15 trở lên; Java 21.
- Integration test dùng Testcontainers với PostgreSQL thật nên cần bật Docker. Không dùng H2, vì JSONB và khóa dòng khác PostgreSQL.

## Quy ước khác mặc định

- Backend chia theo module trước, chia tầng bên trong: Controller → Service → Repository. Controller không dùng entity hay Repository.
- Module chỉ gọi Service của module ở tầng thấp hơn, không dùng Repository hay entity của module khác. Module ngang hàng liên lạc bằng sự kiện.
- Không tạo cặp `XxxService` / `XxxServiceImpl`. Chỉ tạo interface khi có từ hai cách hiện thực hoặc khi gọi hệ thống ngoài.
- Không gọi dịch vụ ngoài trong transaction; ghi vào outbox.
- Giữ hàng bằng một câu `UPDATE` có điều kiện, không đọc `Stock` rồi ghi lại.
- Tiền là `bigint`, đơn vị đồng; thời gian là `timestamptz`.
- Chỉ Flyway được đổi cấu trúc bảng.
- Kiểm tra quyền (`order:process`), không kiểm tra tên vai trò. Dữ liệu của khách khác trả 404, không trả 403.
- Trang cần SEO lấy dữ liệu bằng `fetch` trong Server Component; Axios chỉ dùng ở trình duyệt.
- Zustand không giữ bản sao dữ liệu máy chủ. Access token chỉ nằm trong bộ nhớ, không lưu `localStorage`.

## Lỗi đã gặp

- Giữ TypeScript 5.9.x: `openapi-typescript` 7 không cài được với TypeScript 7.

<!-- /bmad:context -->
