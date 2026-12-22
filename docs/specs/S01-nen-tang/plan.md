# S01 Nền tảng dự án: kế hoạch triển khai

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Bộ khung chạy được từ giao diện đến cơ sở dữ liệu, có CI chặn lỗi, để S02 trở đi chỉ thêm tính năng.

**Architecture:** Backend là modular monolith, chia module rồi chia tầng; phần dùng chung nằm ở `com.buildpc.common`. Frontend Next.js App Router sinh kiểu từ file OpenAPI do backend xuất. Nginx là cửa vào duy nhất.

**Tech Stack:** Java 21, Spring Boot 4.2.1, PostgreSQL 18, Next.js 16.5.3, React 19.3.1, TypeScript 5.9.3, Docker Compose, GitHub Actions.

**Spec:** `docs/specs/S01-nen-tang/spec.md`

## Global Constraints

- Phiên bản lấy đúng theo mục `congnghe` của spec kỹ thuật. Chỉ thêm thư viện có "Thêm từ" là S01 và thư viện test. Cần thứ khác thì hỏi chủ repo.
- npm ghi phiên bản chính xác (không `^`), cài bằng `npm ci`. Node từ 24.15.
- TypeScript giữ 5.9.3.
- Spring Boot 4 dùng Jackson 3 (`tools.jackson.*`) và starter tên mới (`starter-webmvc`).
- Commit, chú thích, tên trong code: tiếng Anh. Chữ người dùng thấy: tiếng Việt. Commit không nhắc công cụ AI.
- Test dùng PostgreSQL thật qua Testcontainers, không H2.

## Review Focus

1. `X-Request-Id` dài bất thường hoặc có ký tự lạ: bị thay bằng mã mới, không lọt vào log (Task 2).
2. JSON hỏng hoặc sai kiểu tham số: trả 400, không phải 500 (Task 2).
3. Worker chết sau khi nhận sự kiện: sự kiện được xử lý lại khi hết hạn (Task 3).
4. Worker chậm ghi kết quả sau khi sự kiện đã được nơi khác nhận lại: kết quả cũ bị bỏ qua (Task 3).
5. Nginx trả trang HTML 502 hoặc mất mạng: người dùng thấy câu tiếng Việt dễ hiểu, trang không vỡ (Task 7).

## Cấu trúc file

```
backend/
  pom.xml, mvnw, .mvn/, Dockerfile, openapi.json
  src/main/java/com/buildpc/
    BackendApplication.java
    system/controller/StatusController.java
    common/config/ClockConfig.java
    common/web/RequestIdFilter.java
    common/exception/   ApiException, NotFoundException, FieldErrorItem, GlobalExceptionHandler
    common/outbox/      OutboxService, OutboxHandler, OutboxMessage, OutboxWorker + lớp nội bộ
  src/main/resources/   application.yaml, application-prod.yaml, db/migration/V1__outbox_event.sql
frontend/
  package.json, Dockerfile, các file cấu hình
  src/app/              layout, providers, globals.css, (shop)/, admin/, not-found, error, global-error
  src/components/ui/    button, input, dialog, toaster
  src/lib/              utils, api-error, http, server-api, api-types (sinh tự động)
  e2e/smoke.spec.ts
infra/                  compose.yaml, nginx.conf, .env.example
.github/workflows/ci.yml
```

---

### Task 1: Khung backend

**Files:** Create `backend/pom.xml`, Maven wrapper, `BackendApplication.java`, `ClockConfig.java`, `StatusController.java`, `application.yaml`, `application-prod.yaml`, `V1__outbox_event.sql`. Test: `IntegrationTest.java`, `StatusApiTest.java`.

**Interfaces:**
- Produces: bean `java.time.Clock` (UTC). Annotation `@IntegrationTest` trong `com.buildpc`: khởi động toàn bộ ứng dụng với MockMvc và một PostgreSQL 18 dùng chung cho mọi test, đặt `outbox.worker.enabled=false`.

- [ ] **Step 1:** Tạo `pom.xml` từ pom mẫu, chỉ giữ thư viện S01 (webmvc, validation, data-jpa, postgresql, flyway, flyway-database-postgresql, actuator, micrometer-prometheus, springdoc, mapstruct, lombok) và thư viện test (webmvc-test, data-jpa-test, boot-testcontainers, testcontainers-postgresql, testcontainers-junit-jupiter, archunit). Chạy `mvn wrapper:wrapper`.
- [ ] **Step 2:** Viết test

```java
@Test void status_is_public_and_up()      // GET /api/v1/status -> 200, $.status == "UP"
@Test void flyway_created_outbox_table()  // to_regclass('outbox_event') is not null
```

- [ ] **Step 3:** Chạy `./mvnw -q test`. Mong đợi: FAIL (404 và thiếu bảng).
- [ ] **Step 4:** Viết migration đúng mục 5 của spec, `StatusController.status(): StatusResponse(String status)`, và cấu hình:
  - `spring.jpa.open-in-view=false`, `ddl-auto=validate`, `jdbc.batch_size=50`, `default_batch_fetch_size=50`, múi giờ JDBC UTC
  - `management.server.port=8081`, chỉ mở `health,prometheus`
  - mặc định cho máy phát triển: `jdbc:postgresql://localhost:5433/buildpc`, người dùng `buildpc`, mật khẩu lấy từ `DB_PASSWORD`
  - `prod`: tắt springdoc, log JSON bằng `logging.structured.format.console=ecs`
- [ ] **Step 5:** Chạy `./mvnw -q test`. Mong đợi: PASS.
- [ ] **Step 6:** Commit `feat(backend): add Spring Boot skeleton with Flyway`.

### Task 2: Mẫu lỗi và mã request

**Files:** Create `common/web/RequestIdFilter.java`, `common/exception/*`. Test: `ErrorResponseTest.java` kèm `ErrorProbeController` chỉ có trong mã test, `RequestIdFilterTest.java`.

**Interfaces:**
- Produces:
  - `abstract class ApiException extends RuntimeException { HttpStatus status(); String code(); String title(); }`, `getMessage()` thành `detail`
  - `NotFoundException(String resource, Object id)`: 404, `NOT_FOUND`
  - `record FieldErrorItem(String field, String message)`
  - `RequestIdFilter.HEADER = "X-Request-Id"`, `RequestIdFilter.MDC_KEY = "requestId"`

- [ ] **Step 1:** Viết test

```java
@Test void invalid_body_returns_400_with_field_errors()   // code VALIDATION_FAILED, errors[0].field == "name", content type problem+json
@Test void broken_json_returns_400_malformed()            // MALFORMED_REQUEST, errors rỗng
@Test void wrong_param_type_returns_400_malformed()       // ?id=abc cho Long
@Test void unknown_path_returns_404()                     // NOT_FOUND
@Test void wrong_method_returns_405()                     // METHOD_NOT_ALLOWED
@Test void optimistic_lock_returns_409()                  // CONCURRENT_UPDATE
@Test void unexpected_error_returns_500_without_details() // INTERNAL_ERROR, body không chứa "secret-db-detail" của exception
@Test void every_error_has_request_id()                   // $.requestId == header X-Request-Id
@Test void valid_request_id_is_kept()                     // "abc12345-x"
@Test void bad_request_id_is_replaced()                   // 65 ký tự; "bad id\t!" -> UUID
@Test void mdc_is_cleared_after_request()
```

- [ ] **Step 2:** Chạy `./mvnw -q test -Dtest='ErrorResponseTest,RequestIdFilterTest'`. Mong đợi: FAIL.
- [ ] **Step 3:** Viết `RequestIdFilter` (chạy đầu tiên trong chuỗi filter) và `GlobalExceptionHandler extends ResponseEntityExceptionHandler`. `title` và `detail` bằng tiếng Việt. Lỗi 4xx ghi log WARN không kèm stack trace, 500 ghi ERROR kèm stack trace.
- [ ] **Step 4:** Chạy lại lệnh ở Step 2. Mong đợi: PASS.
- [ ] **Step 5:** Commit `feat(backend): add problem detail errors and request id`.

### Task 3: Outbox

**Files:** Create `common/outbox/`: `OutboxService`, `OutboxHandler`, `OutboxMessage`, `OutboxWorker`, và lớp nội bộ (package-private) `OutboxEvent`, `OutboxStatus`, `OutboxEventRepository`, `OutboxStore`, `OutboxProperties`. Test: `OutboxTest.java`, `OutboxBackoffTest.java`.

**Interfaces:**
- Consumes: `Clock`, `@IntegrationTest` (Task 1)
- Produces:
  - `void OutboxService.publish(String eventType, Object payload)`, `Propagation.MANDATORY`
  - `interface OutboxHandler { String eventType(); void handle(OutboxMessage message); }`
  - `record OutboxMessage(long id, String eventType, String payloadJson)`
  - `int OutboxWorker.runOnce()`: số sự kiện đã nhận
- Nội bộ: `OutboxStore.claimNext(): Optional<Claim>`, `markDone(Claim)`, `markFailed(Claim, Exception)`, mỗi hàm một transaction ngắn; `record Claim(OutboxMessage message, int attempt)`; `static Duration OutboxStore.backoff(int attempt)`.

- [ ] **Step 1:** Viết test (dùng `Clock` chỉnh được giờ)

```java
@Test void publish_without_transaction_throws()              // IllegalTransactionStateException
@Test void rolled_back_transaction_leaves_no_event()
@Test void handled_event_becomes_done()                      // processed_at có giá trị
@Test void failure_schedules_retry_with_backoff()            // attempts 1, next = now + 30s, last_error có nội dung
@Test void tenth_failure_marks_failed()                      // status FAILED, không được nhận lại
@Test void missing_handler_counts_as_failure()               // PENDING, attempts 1
@Test void long_error_is_truncated_to_1000()
@Test void one_bad_event_does_not_block_the_next()
@Test void handler_runs_outside_transaction()                // isActualTransactionActive() == false
@Test void crashed_claim_is_redelivered_after_5_minutes()    // claimNext rồi bỏ; +4p59s rỗng, +5p nhận lại
@Test void crash_on_tenth_attempt_ends_as_failed()           // không nhận lần thứ 11
@Test void stale_worker_cannot_overwrite_newer_claim()       // markFailed(claim cũ) không đổi dòng
@Test void two_workers_never_claim_the_same_event()          // 200 sự kiện, 2 luồng chờ nhau ở CountDownLatch, mỗi id đúng 1 lần
@ParameterizedTest void backoff_values()                     // 1->30s, 2->60s, 7->1920s, 8->3600s, 10->3600s
```

- [ ] **Step 2:** Chạy `./mvnw -q test -Dtest='Outbox*'`. Mong đợi: FAIL.
- [ ] **Step 3:** Viết phần hiện thực. Nhận việc:

```sql
SELECT * FROM outbox_event
 WHERE status = 'PENDING' AND next_attempt_at <= :now
 ORDER BY next_attempt_at, id LIMIT 1 FOR UPDATE SKIP LOCKED
```

  Trong cùng transaction: nếu `attempts >= 10` thì chuyển `FAILED`, ghi log ERROR và lấy dòng kế tiếp; ngược lại tăng `attempts`, đặt `next_attempt_at = now + 5 phút`. `markDone` và `markFailed` cập nhật với điều kiện `id = :id AND attempts = :attempt AND status = 'PENDING'`; 0 dòng thì ghi WARN rồi bỏ qua.
- [ ] **Step 4:** `OutboxWorker` chạy `@Scheduled(fixedDelay = 2s)`, tối đa 20 sự kiện mỗi lượt, tắt được bằng `outbox.worker.enabled=false`.
- [ ] **Step 5:** Chạy lệnh ở Step 2 ba lần liên tiếp. Mong đợi: PASS cả ba.
- [ ] **Step 6:** Commit `feat(backend): add transactional outbox`.

### Task 4: Luật kiến trúc

**Files:** Test: `architecture/ArchitectureRules.java`, `ArchitectureTest.java`, `ArchitectureRulesSelfTest.java`, lớp mẫu trong `src/test/java/archfixture/`.

**Interfaces:**
- Produces: `static List<ArchRule> ArchitectureRules.all(String rootPackage)`: 4 luật ở mục 4 của spec.

- [ ] **Step 1:** Viết lớp mẫu sai, mỗi luật một gói: `archfixture.shortcut` (controller gọi repository), `archfixture.leak` (controller dùng entity), `archfixture.cross` (module a dùng repository của b), `archfixture.cycle` (a và b gọi vòng); thêm `archfixture.good` đúng luật.
- [ ] **Step 2:** Viết test: mỗi gói sai làm đúng luật tương ứng ném `AssertionError`; `archfixture.good` và `com.buildpc` (bỏ mã test) qua cả 4 luật.
- [ ] **Step 3:** Chạy `./mvnw -q test -Dtest='Architecture*'`. Mong đợi: FAIL.
- [ ] **Step 4:** Viết luật. Module là đoạn đầu tiên sau `rootPackage`; `common` được mọi module dùng. Luật tầng dùng `withOptionalLayers(true)`, vì S01 chưa có đủ các tầng.
- [ ] **Step 5:** Chạy lại. Mong đợi: PASS.
- [ ] **Step 6:** Commit `test(backend): enforce layering and module boundaries`.

### Task 5: OpenAPI

**Files:** Create `common/config/OpenApiConfig.java`, `backend/openapi.json`. Test: `OpenApiSnapshotTest.java`, `ProdProfileTest.java`.

**Interfaces:**
- Produces: `backend/openapi.json` (khóa sắp theo thứ tự cố định, không chứa địa chỉ máy chủ), có schema `ProblemResponse`. Cập nhật bằng `./mvnw test -Dtest=OpenApiSnapshotTest -Dopenapi.update=true`.

- [ ] **Step 1:** Viết test

```java
@Test void committed_openapi_matches_code()   // sai thì in ra lệnh cập nhật ở trên
@Test void swagger_ui_is_served_in_dev()      // /api/docs chuyển hướng tới trang trả 200
@Test void docs_are_disabled_in_prod()        // /api/openapi và /api/docs trả 404 với profile prod
```

- [ ] **Step 2:** Chạy, mong đợi FAIL. Đặt `springdoc.api-docs.path=/api/openapi`, `springdoc.swagger-ui.path=/api/docs`, viết cấu hình, tạo file bằng lệnh cập nhật.
- [ ] **Step 3:** Chạy `./mvnw -q verify`. Mong đợi: PASS toàn bộ.
- [ ] **Step 4:** Commit `feat(backend): publish OpenAPI contract`.

### Task 6: Khung frontend và component gốc

**Files:** Create `frontend/` (cấu hình, `src/app/**`, `src/components/ui/**`, `src/lib/utils.ts`). Test: `button.test.tsx`, `dialog.test.tsx`, `error-pages.test.tsx`.

**Interfaces:**
- Produces:
  - `cn(...inputs: ClassValue[]): string`
  - `Button` props: `variant?: "primary" | "secondary" | "ghost" | "danger"`, `size?: "sm" | "md"`, `loading?: boolean`, `asChild?: boolean`
  - `Input` props: thuộc tính `<input>` kèm `label: string`, `error?: string`
  - `Dialog`, `DialogTrigger`, `DialogContent` (`title: string`, `description?: string`); `Toaster` và `toast` từ sonner
  - Script npm: `dev`, `build`, `lint`, `format:check`, `typecheck`, `test`, `test:e2e`, `api:types`

- [ ] **Step 1:** Kiểm tra `node -v` từ 24.15, chưa đạt thì dừng và báo chủ repo. Tạo `package.json` chỉ gồm thư viện S01 với phiên bản chính xác, chạy `npm install` để tạo file lock.
- [ ] **Step 2:** Chạy `npx eslint --version` và lint một file trống. Nếu `eslint-config-next` không chạy với ESLint 10 thì dừng, báo lỗi và đề xuất phiên bản, không tự đổi.
- [ ] **Step 3:** Viết test

```tsx
it("disables and announces a loading button")        // disabled, aria-busy="true"
it("does not submit a form by default")              // type="button"
it("links the error message to the input")           // aria-invalid, aria-describedby
it("opens, traps focus and closes dialog with Escape, returning focus")
it("shows Vietnamese 404 with a link home")          // "Không tìm thấy trang", href="/"
it("retries from the error page")                    // nút "Thử lại" gọi reset
```

- [ ] **Step 4:** Chạy `npm test`. Mong đợi: FAIL.
- [ ] **Step 5:** Viết component và trang theo mục 7 của spec. `<html lang="vi">`, font Be Vietnam Pro qua `next/font` (subset `vietnamese`), biến màu trong `@theme` của `globals.css`, `output: "standalone"`. `/admin` có `robots: { index: false, follow: false }`. `global-error.tsx` tự có thẻ `<html>`.
- [ ] **Step 6:** Chạy `npm run lint && npm run typecheck && npm test && npm run build`. Mong đợi: PASS.
- [ ] **Step 7:** Mở trang ở 360px và 1280px, chụp ảnh kiểm tra: không tràn ngang, thấy viền focus khi bấm Tab.
- [ ] **Step 8:** Commit `feat(frontend): add Next.js shell and base components`.

### Task 7: Lớp gọi API

**Files:** Create `src/lib/api-error.ts`, `http.ts`, `server-api.ts`, `api-types.ts`, `src/app/providers.tsx`. Test: `http.test.ts`, `server-api.test.ts`.

**Interfaces:**
- Consumes: `backend/openapi.json` (Task 5)
- Produces:
  - `class ApiError extends Error { status: number; code: string; errors: { field: string; message: string }[]; requestId?: string }`, `status` là 0 khi không nối được
  - `http`: Axios, `baseURL "/api/v1"`, timeout 15 giây, mọi lỗi đều thành `ApiError`
  - `serverFetch<T>(path: string, options?: { revalidate?: number; tags?: string[] }): Promise<T>`: gọi `${API_INTERNAL_URL}/api/v1${path}`, có `import "server-only"`

- [ ] **Step 1:** Viết test bằng MSW

```ts
it("maps problem+json to ApiError")                  // 409, code, errors, requestId
it("maps an HTML 502 to a friendly ApiError")        // code "UNAVAILABLE", "Hệ thống đang bận, vui lòng thử lại sau"
it("maps network failure and timeout to ApiError")   // status 0, code "NETWORK_ERROR", "Không kết nối được, vui lòng kiểm tra mạng"
it("serverFetch throws ApiError on 404")
it("serverFetch passes revalidate and tags to fetch")
it("does not retry 4xx in react-query")              // 4xx: 1 lần gọi; 5xx hoặc mất mạng: thử lại tối đa 2 lần
```

- [ ] **Step 2:** Chạy `npm test`. Mong đợi: FAIL.
- [ ] **Step 3:** Viết phần hiện thực. `api:types` = `openapi-typescript ../backend/openapi.json -o src/lib/api-types.ts`.
- [ ] **Step 4:** Chạy `npm test && npm run typecheck`. Mong đợi: PASS. Chạy `npm run api:types` lần hai, `git diff` không đổi.
- [ ] **Step 5:** Commit `feat(frontend): add typed API client`.

### Task 8: Docker Compose

**Files:** Create `backend/Dockerfile`, `frontend/Dockerfile`, hai file `.dockerignore`, `infra/compose.yaml`, `infra/nginx.conf`, `infra/.env.example`, `frontend/playwright.config.ts`, `frontend/e2e/smoke.spec.ts`.

**Interfaces:**
- Produces: `cd infra && docker compose up -d --build --wait` chạy đủ 5 dịch vụ. Playwright đọc `E2E_BASE_URL`, mặc định `http://localhost`.

- [ ] **Step 1:** Viết `smoke.spec.ts`

```ts
test("home page renders")                 // 200, có h1
test("API is reachable through nginx")    // /api/v1/status -> UP, có header X-Request-Id
test("nginx replaces client request id")  // gửi "client-supplied-1", nhận giá trị khác
test("internal and actuator are blocked") // /internal/revalidate, /actuator/health -> 404
test("unknown page shows Vietnamese 404") // HTTP 404, "Không tìm thấy trang"
```

- [ ] **Step 2:** Viết các file theo mục `docker` của spec kỹ thuật và mục 8 của spec này. Cổng `127.0.0.1:5433:5432`, `127.0.0.1:6380:6379`, `80:80`. Mọi dịch vụ có healthcheck. `api` nhận `SPRING_DATASOURCE_*`, chỉ dùng profile `prod` khi `APP_PROFILE=prod`. `DB_PASSWORD` bắt buộc, dùng cú pháp `${DB_PASSWORD:?}`.
- [ ] **Step 3:** Tạo `infra/.env` cục bộ (đã bị git bỏ qua), chạy lệnh ở Interfaces rồi `npm run test:e2e`. Mong đợi: 5 test PASS.
- [ ] **Step 4:** Kiểm tra `docker compose exec api id -u` và `web id -u` khác 0. Chạy `docker compose restart api`, dữ liệu còn nguyên và API sống lại.
- [ ] **Step 5:** `docker compose down` (không dùng `-v`). Commit `feat(infra): add docker compose stack`.

### Task 9: CI và tài liệu

**Files:** Create `.github/workflows/ci.yml`, `README.md`. Modify `AGENTS.md`, `docs/Dac_ta_ky_thuat_ban_PC_Laptop.html`.

- [ ] **Step 1:** Viết `ci.yml`: chạy khi `push` mọi nhánh, quyền `contents: read`, hủy lượt cũ của cùng nhánh, ba job song song:
  - `backend`: Java 21, `./mvnw -B verify`
  - `frontend`: `npm ci`, `npm run api:types` rồi `git diff --exit-code`, lint, format:check, typecheck, test, build
  - `compose`: tạo `.env` tạm, dựng Compose, chạy Playwright, in log container khi hỏng
- [ ] **Step 2:** Thử tại máy rằng CI bắt được lỗi: thêm tạm một trường vào `StatusResponse`, `OpenApiSnapshotTest` phải đỏ; hoàn tác.
- [ ] **Step 3:** `README.md` tiếng Việt: yêu cầu máy, cách chạy bằng Docker, cách chạy từng phần khi phát triển, cách chạy test.
- [ ] **Step 4:** `AGENTS.md`: thay dòng TODO bằng lệnh đã chạy thật, sửa câu "Hiện chưa có code". Spec kỹ thuật: chuyển `idempotency_key` từ S01 sang S09 ở bảng dữ liệu và hai thẻ spec.
- [ ] **Step 5:** Commit `ci: verify backend, frontend and compose stack`. Đẩy nhánh, xem CI xanh cả ba job rồi mới báo xong.
