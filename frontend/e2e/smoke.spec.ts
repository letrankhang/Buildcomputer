import { expect, test } from "@playwright/test";

test("home page renders", { tag: "@nen-tang" }, async ({ page }) => {
  const response = await page.goto("/");
  expect(response?.status()).toBe(200);
  await expect(page.getByRole("heading", { level: 1 })).toBeVisible();
});

test("API is reachable through nginx", { tag: "@nen-tang" }, async ({ request }) => {
  const response = await request.get("/api/v1/status");
  expect(response.status()).toBe(200);
  expect(await response.json()).toEqual({ status: "UP" });
  expect(response.headers()["x-request-id"]).toMatch(/^[0-9a-f]{32}$/);
});

test("nginx replaces client request id", { tag: "@nen-tang" }, async ({ request }) => {
  const response = await request.get("/api/v1/status", {
    headers: { "X-Request-Id": "client-supplied-1" },
  });
  expect(response.headers()["x-request-id"]).not.toBe("client-supplied-1");
});

for (const path of ["/internal/revalidate", "/actuator/health"]) {
  test(`${path} is blocked`, { tag: "@nen-tang" }, async ({ request }) => {
    expect((await request.get(path)).status()).toBe(404);
  });
}

test("API errors use the problem format", { tag: "@nen-tang" }, async ({ request }) => {
  const response = await request.get("/api/v1/nope");
  expect(response.status()).toBe(401);
  expect(response.headers()["content-type"]).toContain("application/problem+json");
  expect(await response.json()).toMatchObject({ code: "UNAUTHENTICATED", errors: [] });
});

test("unknown page shows Vietnamese 404", { tag: "@nen-tang" }, async ({ page }) => {
  const response = await page.goto("/khong-co-trang-nay");
  expect(response?.status()).toBe(404);
  await expect(page.getByRole("heading", { name: "Không tìm thấy trang" })).toBeVisible();
});

for (const width of [360, 1280]) {
  test(`no horizontal scroll at ${width}px`, { tag: "@nen-tang" }, async ({ page }) => {
    await page.setViewportSize({ width, height: 800 });
    for (const path of ["/", "/dang-nhap", "/dang-ky", "/quen-mat-khau", "/admin"]) {
      await page.goto(path);
      const overflow = await page.evaluate(
        () => document.documentElement.scrollWidth - document.documentElement.clientWidth,
      );
      expect(overflow, path).toBe(0);
    }
  });
}

test("admin is not indexed", { tag: "@nen-tang" }, async ({ page }) => {
  await page.goto("/admin");
  await expect(page.locator('meta[name="robots"]')).toHaveAttribute("content", /noindex/);
});
