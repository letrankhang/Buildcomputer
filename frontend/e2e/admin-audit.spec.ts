import { expect, test } from "@playwright/test";
import { openFromAdminMenu } from "./register";

test("admin finds a change in the log on a 360px screen", { tag: "@nhat-ky" }, async ({ page }) => {
  const admin = process.env.ADMIN_EMAIL ?? "";
  const email = `nhat-ky-${Date.now()}@example.com`;
  await page.setViewportSize({ width: 360, height: 740 });
  await page.goto("/admin/tai-khoan");
  await page.getByLabel("Email").fill(admin);
  await page.getByLabel("Mật khẩu").fill(process.env.ADMIN_PASSWORD ?? "");
  await page.getByRole("button", { name: "Đăng nhập" }).click();

  await page.getByRole("button", { name: "Thêm nhân viên" }).click();
  const dialog = page.getByRole("dialog");
  await dialog.getByLabel("Email").fill(email);
  await dialog.getByLabel("Họ tên").fill("Nhân Viên Kho");
  await dialog.getByLabel("Vai trò").selectOption("Nhân viên kho");
  await dialog.getByRole("button", { name: "Tạo tài khoản" }).click();
  await expect(dialog).toBeHidden();

  await openFromAdminMenu(page, "Nhật ký");
  await page.getByLabel("Hành động").selectOption("Tạo tài khoản");
  await page.getByRole("button", { name: "Lọc" }).click();
  await expect(page).toHaveURL(/action=ACCOUNT_CREATED/);
  const entry = page.getByRole("listitem").filter({ hasText: `Tạo tài khoản: ${email}` });
  await expect(entry).toContainText(admin);
  await expect(entry).toContainText("Vai trò: trống → WAREHOUSE");
  const overflow = await page.evaluate(
    () => document.documentElement.scrollWidth - document.documentElement.clientWidth,
  );
  expect(overflow).toBe(0);
});
