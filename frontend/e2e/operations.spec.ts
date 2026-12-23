import { expect, test } from "@playwright/test";
import { openFromAdminMenu } from "./register";

test(
  "admin reads the numbers and changes the contact details on a 360px screen",
  { tag: "@van-hanh" },
  async ({ page }) => {
    const problems: string[] = [];
    page.on("console", (message) => {
      if (message.text().includes("Content Security Policy")) {
        problems.push(message.text());
      }
    });
    await page.setViewportSize({ width: 360, height: 740 });
    const opened = await page.goto("/admin");
    const headers = opened?.headers() ?? {};
    expect(headers["content-security-policy"]).toContain("frame-ancestors 'none'");
    expect(headers["x-content-type-options"]).toBe("nosniff");
    expect(headers["referrer-policy"]).toBe("strict-origin-when-cross-origin");

    await page.getByLabel("Email").fill(process.env.ADMIN_EMAIL ?? "");
    await page.getByLabel("Mật khẩu").fill(process.env.ADMIN_PASSWORD ?? "");
    await page.getByRole("button", { name: "Đăng nhập" }).click();
    await expect(page.getByText("Doanh thu hôm nay")).toBeVisible();
    await page.getByLabel("Khoảng thời gian").selectOption("12 tháng");
    await page.getByText("Xem bảng số liệu").click();
    await expect(page.getByRole("table").getByRole("row")).toHaveCount(13);
    const overflow = await page.evaluate(
      () => document.documentElement.scrollWidth - document.documentElement.clientWidth,
    );
    expect(overflow).toBe(0);

    await openFromAdminMenu(page, "Cấu hình");
    const hotline = `0900 ${String(Date.now()).slice(-6)}`;
    await page.getByLabel("Hotline").fill(hotline);
    await page.getByLabel("Số tài khoản").fill("0123456789");
    await page.getByLabel("Chủ tài khoản").fill("");
    await page.getByRole("button", { name: "Lưu cấu hình" }).click();
    await expect(page.getByText("Nhập đủ ba ô tài khoản").first()).toBeVisible();
    await page.getByLabel("Ngân hàng").fill("E2E-Bank");
    await page.getByLabel("Chủ tài khoản").fill("CUA HANG E2E");
    await page.getByRole("button", { name: "Lưu cấu hình" }).click();
    await expect(page.getByText("Đã lưu cấu hình")).toBeVisible();

    await expect(async () => {
      await page.goto("/");
      await expect(page.getByRole("link", { name: hotline })).toBeVisible({ timeout: 1000 });
    }).toPass({ timeout: 15_000 });
    expect(problems).toEqual([]);
  },
);
