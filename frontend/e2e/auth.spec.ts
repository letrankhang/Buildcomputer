import { expect, type Page, test } from "@playwright/test";

const email = process.env.ADMIN_EMAIL ?? "";
const password = process.env.ADMIN_PASSWORD ?? "";

test.beforeAll(() => {
  expect(email && password, "Set ADMIN_EMAIL and ADMIN_PASSWORD as in infra/.env").toBeTruthy();
});

const logoutButton = (page: Page) => page.getByRole("button", { name: "Đăng xuất" });

async function logIn(page: Page) {
  await page.goto("/dang-nhap");
  await page.getByLabel("Email").fill(email);
  await page.getByLabel("Mật khẩu").fill(password);
  await page.getByRole("button", { name: "Đăng nhập" }).click();
  await expect(logoutButton(page)).toBeVisible();
}

test(
  "session survives reloads in two tabs and ends on logout",
  { tag: "@dang-nhap" },
  async ({ page, context }) => {
    await logIn(page);
    await expect(page).toHaveURL("/");

    const second = await context.newPage();
    await second.goto("/");
    await expect(logoutButton(second)).toBeVisible();

    for (let i = 0; i < 5; i++) {
      await Promise.all([page.reload(), second.reload()]);
      await expect(logoutButton(page)).toBeVisible();
      await expect(logoutButton(second)).toBeVisible();
    }

    const stored = await page.evaluate(() =>
      JSON.stringify({ ...localStorage, ...sessionStorage }),
    );
    expect(stored).not.toContain("eyJ");
    expect(await page.evaluate(() => document.cookie)).not.toContain("refresh_token");

    await logoutButton(page).click();
    await expect(page.getByRole("link", { name: "Đăng nhập" })).toBeVisible();
    await expect(second.getByRole("link", { name: "Đăng nhập" })).toBeVisible();
    await logIn(page);
    await expect(logoutButton(second)).toBeVisible();
  },
);

test(
  "a stolen, already used refresh token ends the session",
  { tag: "@dang-nhap" },
  async ({ page, context, request }) => {
    await logIn(page);
    const cookies = await context.cookies("http://localhost/api/v1/auth/refresh");
    const stolen = cookies.find((cookie) => cookie.name === "refresh_token")?.value;
    expect(stolen).toBeTruthy();
    await page.reload();
    await expect(logoutButton(page)).toBeVisible();

    const origin = new URL(page.url()).origin;
    const replay = await request.post("/api/v1/auth/refresh", {
      headers: { Origin: origin, Cookie: `refresh_token=${stolen}` },
    });
    expect(replay.status()).toBe(401);
    await page.reload();
    await expect(page.getByRole("link", { name: "Đăng nhập" })).toBeVisible();
  },
);

test("keyboard login on a 360px screen", { tag: "@dang-nhap" }, async ({ page }) => {
  await page.setViewportSize({ width: 360, height: 740 });
  await page.goto("/dang-nhap");
  await page.getByLabel("Email").focus();
  await page.keyboard.type(email);
  await page.keyboard.press("Tab");
  await page.keyboard.type(password);
  await page.keyboard.press("Tab");
  await page.keyboard.press("Enter");
  await expect(logoutButton(page)).toBeVisible();
});

test("the sixth wrong password has to wait", { tag: "@dang-nhap" }, async ({ page }) => {
  await page.goto("/dang-nhap");
  await page.getByLabel("Email").fill(`thu-${Date.now()}@example.com`);
  await page.getByLabel("Mật khẩu").fill("sai-mat-khau-1");
  const alert = page.getByRole("main").getByRole("alert");
  for (let i = 0; i < 6; i++) {
    const answered = page.waitForResponse("**/api/v1/auth/login");
    await page.getByRole("button", { name: "Đăng nhập" }).click();
    await answered;
    await expect(alert).toContainText(i < 5 ? "chưa đúng" : "15 phút");
  }
});
