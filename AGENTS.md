<!-- bmad:context -->
<!-- Verified 2026-12-22 against 5a276b3. Managed by bmad-project-context; edits inside this block are replaced on refresh. Keep anything you want preserved outside the markers. -->

## Buildcomputer

Website bán PC, laptop, linh kiện và PC Builder. Backend Java 21, Spring Boot 4, PostgreSQL, Redis; frontend Next.js 16, TypeScript. Cách chạy và kiểm tra: `README.md`.

## Quy định

- Không commit hay push thẳng lên `main`. Mỗi spec một nhánh, ví dụ `feat/s01-nen-tang`, rồi mở PR. Chủ repo tự gộp PR.
- Commit và PR chỉ mang danh tính git của chủ repo. KHÔNG thêm `Co-Authored-By`, "Generated with" hay nhắc đến công cụ AI.
- Hỏi trước khi thêm thư viện nằm ngoài mục `congnghe` của spec kỹ thuật.
- Commit message, nội dung PR, chú thích và tên trong code: tiếng Anh. Giao diện, thông báo lỗi cho người dùng và tài liệu: tiếng Việt.
- Từ S02, lập kế hoạch và viết code theo BMad: `bmad-agent-po` chia epic và story, `bmad-build` làm từng story. Không dùng skill `superpowers:*`, trừ khi được gọi đích danh.
- Epic, story và kế hoạch nằm trong `_bmad-output/`. `docs/specs/` chỉ còn giữ thiết kế của S01, không thêm mới.
- Không sửa tay `_bmad/scripts/` và `.claude/skills/bm*`; dùng `npx bmad-method update`.

## Tài liệu ở đâu

- Làm một spec Sxx: đọc phần tử `id="Sxx"` trong `docs/Dac_ta_ky_thuat_ban_PC_Laptop.html`, rồi tra các mã chức năng của nó trong `docs/Dac_ta_he_thong_ban_PC_Laptop.html`.
- Hai file này lớn và chứa nhiều SVG: tìm theo `id` hoặc mã chức năng, không đọc cả file.
- Trong spec kỹ thuật: backend `backend`, `jpa`; bảng dữ liệu `dulieu`; API `api`; bảo mật `baomat`; giao diện `frontend`; câu hỏi chưa chốt `ruiro`.

## Chạy và kiểm tra

- Backend: `cd backend && ./mvnw verify`, một test: `./mvnw test -Dtest=TenTest`. Không dùng `mvn` cài trên máy.
- Frontend: trong `frontend/`, chạy `npm run lint && npm run boundaries && npm run format:check && npm run typecheck && npm test && npm run build`. Cài gói bằng `npm ci`.
- Cả hệ thống: `cd infra && docker compose up -d --build --wait`, rồi `npm run test:e2e` trong `frontend/`.
- Một tính năng trên hệ thống tạm: `/verify-feature <mã>` hoặc `bash infra/verify-feature.sh <mã>`; mã nằm trong `docs/feature-map.md`. Thêm tính năng thì thêm dòng vào file đó và gắn tag cho test.
- Đổi API thì cập nhật cả hai file sinh tự động, không sửa tay: `./mvnw test -Dtest=OpenApiSnapshotTest -Dopenapi.update=true`, rồi `npm run api:types`.
- Trường luôn có giá trị trong record trả về cần `@NotNull`, nếu không kiểu TypeScript sinh ra sẽ là tùy chọn.
- Node từ 24.15 trở lên; Java 21.
- Integration test dùng Testcontainers với PostgreSQL thật nên cần bật Docker. Không dùng H2, vì JSONB và khóa dòng khác PostgreSQL.

## Quy ước khác mặc định

- Backend chia theo module trước, chia tầng bên trong: Controller → Service → Repository. Controller không dùng entity hay Repository.
- Module chỉ gọi Service của module ở tầng thấp hơn, không dùng Repository hay entity của module khác. Module ngang hàng liên lạc bằng sự kiện.
- Chỉ tạo interface khi có từ hai cách hiện thực hoặc khi gọi hệ thống ngoài.
- Không gọi dịch vụ ngoài trong transaction; ghi vào outbox.
- Giữ hàng bằng một câu `UPDATE` có điều kiện, không đọc `Stock` rồi ghi lại.
- Dữ liệu của khách khác trả 404, không trả 403.
- Zustand không giữ bản sao dữ liệu máy chủ.
- Hạn chế chú thích: chỉ viết khi code không tự nói được lý do, một dòng dạng `// Why: ...`. Không viết chú thích để giải thích cách làm tạm; sửa nguyên nhân để không cần chú thích.

## Pattern bị cấm

Lint, test hoặc CI chặn các pattern này. Câu lỗi có phần `FIX` nêu cách làm đúng.

- Frontend: `useEffect` ngoài file `use-*.ts`; `axios` ngoài `src/lib`; `localStorage`, `sessionStorage`, `persist()`; `alert`, `confirm`, `prompt`; `console`; `dangerouslySetInnerHTML`; `<form>` thiếu `method`.
- Ranh giới frontend (`.dependency-cruiser.mjs`): `components` không gọi API; `lib` không import `components`, `features`, `app`; feature không import feature khác; không import vòng tròn.
- Backend: kiểm tra theo tên vai trò; wildcard trong đường dẫn công khai; `XxxServiceImpl`; `RedisTemplate` ngoài `common/redis`; giờ hệ thống thay cho `Clock`; `@SuppressWarnings`; record chứa bí mật thiếu `toString()`.
- Mọi nơi: chú thích tắt luật (`eslint-disable`, `@ts-ignore`, `@ts-expect-error`) và chú thích biện minh cho cách làm tạm.

## Luật tự kiểm tra

- Luật nằm ở `frontend/eslint.rules.mjs`, `frontend/.dependency-cruiser.mjs`, `SourceRules.java`, `ArchitectureRules.java` (trong `backend/src/test/.../architecture/`) và `.github/check-history.sh`. Chạy cùng lint, `./mvnw verify` và CI.
- Khi một luật báo lỗi: sửa đúng file và dòng được nêu, theo phần `FIX` của câu lỗi. Không sửa code xung quanh, không tắt hay nới luật.
- Khi chủ repo phải nhắc agent một điều kiểm tra được bằng máy: thêm luật vào các file trên, kèm test cho luật và câu lỗi có `FIX`, thay vì thêm dòng vào file này.

## Lỗi đã gặp

- Giữ TypeScript 5.9.x: `openapi-typescript` 7 không cài được với TypeScript 7.

<!-- /bmad:context -->
