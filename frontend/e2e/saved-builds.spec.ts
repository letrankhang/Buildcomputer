import { expect, test } from "@playwright/test";
import { adminApi } from "./admin-api";
import { createCompletePc } from "./pc-parts";
import { PASSWORD, register } from "./register";

test(
  "customer finds a suggested PC, logs in, saves, shares and buys all of it on a 360px screen",
  { tag: "@cau-hinh" },
  async ({ page, request, browser, baseURL }) => {
    test.setTimeout(60_000);
    const mark = String(Date.now());
    const email = `cau-hinh-${mark}@example.com`;
    const items = await createCompletePc(request, baseURL, mark);
    const api = await adminApi(request, baseURL);
    await api.createTemplate(`Mẫu ${mark}`, "STREAMING", items);
    const firstDevice = await browser.newContext();
    await register(await firstDevice.newPage(), email);
    await firstDevice.close();

    await page.setViewportSize({ width: 360, height: 740 });
    await page.goto("/goi-y-cau-hinh");
    await page.getByLabel("Bạn dùng máy để làm gì?").selectOption("Streaming");
    await page.getByLabel("Ngân sách").fill("5.999.999");
    await page.getByRole("button", { name: "Tìm cấu hình" }).click();
    await expect(page.getByText("Chưa có cấu hình mẫu nào")).toBeVisible();
    await page.getByLabel("Ngân sách").fill("6.000.000");
    await page.getByRole("button", { name: "Tìm cấu hình" }).click();
    const suggestion = page.getByRole("listitem").filter({ hasText: `Mẫu ${mark}` });
    await suggestion.getByRole("link", { name: "Dùng cấu hình này" }).click();

    await expect(page.getByText("Cấu hình đủ phần và tương thích.")).toBeVisible();
    await page.getByRole("link", { name: "Đăng nhập để lưu hoặc mua cả bộ" }).click();
    await page.getByLabel("Email").fill(email);
    await page.getByLabel("Mật khẩu").fill(PASSWORD);
    await page.getByRole("button", { name: "Đăng nhập" }).click();
    await expect(page.getByRole("link", { name: `CPU ${mark}` })).toBeVisible();
    await page.getByRole("button", { name: "Lưu cấu hình" }).click();
    await page.getByLabel("Tên cấu hình").fill(`Máy của An ${mark}`);
    await page.getByRole("button", { name: "Lưu", exact: true }).click();
    await expect(page.getByRole("button", { name: "Lưu thay đổi" })).toBeVisible();

    await page.goto("/cau-hinh");
    await page.getByRole("button", { name: "Chia sẻ", exact: true }).click();
    const shared = await page.getByRole("link", { name: /Mở trang chia sẻ/ }).getAttribute("href");
    const stranger = await browser.newContext();
    const other = await stranger.newPage();
    await other.goto(shared ?? "");
    await expect(other.getByText("6.000.000đ")).toBeVisible();
    await expect(other.getByText("Máy của An")).toBeHidden();
    await other.getByRole("link", { name: "Tạo bản sao" }).click();
    await expect(other.getByRole("link", { name: `RAM ${mark}` })).toBeVisible();
    await stranger.close();

    const overflow = await page.evaluate(
      () => document.documentElement.scrollWidth - document.documentElement.clientWidth,
    );
    expect(overflow).toBe(0);
    await page.getByRole("button", { name: "Thêm cả bộ vào giỏ" }).click();
    await page.getByRole("button", { name: "Thêm vào giỏ", exact: true }).click();
    await expect(page.getByText("Chọn có lắp ráp hay không")).toBeVisible();
    await page.getByLabel("Chỉ mua linh kiện").check();
    await page.getByRole("button", { name: "Thêm vào giỏ", exact: true }).click();
    await expect(page).toHaveURL("/gio-hang");
    await expect(
      page.getByRole("list", { name: "Sản phẩm trong giỏ" }).getByRole("listitem"),
    ).toHaveCount(6);
  },
);
