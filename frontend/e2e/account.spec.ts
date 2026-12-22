import { expect, test } from "@playwright/test";
import { fillRegistration, latestCode } from "./register";

const NEW_PASSWORD = "mat-khau-rieng-2";

test(
  "customer registers, resets the password and loses the old session",
  { tag: ["@dang-ky", "@quen-mat-khau"] },
  async ({ page, browser }) => {
    await page.setViewportSize({ width: 360, height: 740 });
    const email = `khach-${Date.now()}@example.com`;
    const logout = page.getByRole("button", { name: "Đăng xuất" });

    await fillRegistration(page, email);
    await page.getByLabel("Mã xác nhận").fill(await latestCode("REGISTER", email));
    const overflow = await page.evaluate(
      () => document.documentElement.scrollWidth - document.documentElement.clientWidth,
    );
    expect(overflow).toBe(0);
    await page.getByRole("button", { name: "Hoàn tất đăng ký" }).click();
    await expect(logout).toBeVisible();
    await expect(page).toHaveURL("/");

    const otherDevice = await browser.newContext();
    const other = await otherDevice.newPage();
    await other.goto("/dang-nhap");
    await other.getByRole("link", { name: "Quên mật khẩu?" }).click();
    await expect(other).toHaveURL("/quen-mat-khau");
    await other.getByLabel("Email").fill(email);
    await other.getByRole("button", { name: "Gửi mã xác nhận" }).click();
    await other.getByLabel("Mã xác nhận").fill(await latestCode("RESET_PASSWORD", email));
    await other.getByLabel("Mật khẩu mới").fill(NEW_PASSWORD);
    await other.getByRole("button", { name: "Đổi mật khẩu" }).click();
    await expect(other).toHaveURL("/dang-nhap");

    await page.reload();
    await expect(page.getByRole("link", { name: "Đăng nhập" })).toBeVisible();

    await other.getByLabel("Email").fill(email);
    await other.getByLabel("Mật khẩu").fill(NEW_PASSWORD);
    await other.getByRole("button", { name: "Đăng nhập" }).click();
    await expect(other.getByRole("button", { name: "Đăng xuất" })).toBeVisible();
    await otherDevice.close();

    await fillRegistration(page, email);
    await expect(page.getByText("Email này đã có tài khoản")).toBeVisible();
  },
);
