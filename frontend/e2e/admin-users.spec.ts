import { expect, type Page, test } from "@playwright/test";
import { latestCode, PASSWORD } from "./register";

async function logIn(page: Page, email: string, password: string) {
  await page.getByLabel("Email").fill(email);
  await page.getByLabel("Mật khẩu").fill(password);
  await page.getByRole("button", { name: "Đăng nhập" }).click();
}

test(
  "admin invites staff, grants a permission and locks the account",
  { tag: "@quan-ly-tai-khoan" },
  async ({ page, browser }) => {
    const email = `nhan-vien-${Date.now()}@example.com`;
    await page.setViewportSize({ width: 360, height: 740 });
    await page.goto("/admin/tai-khoan");
    await expect(page).toHaveURL("/dang-nhap?tiep=%2Fadmin%2Ftai-khoan");
    await logIn(page, process.env.ADMIN_EMAIL ?? "", process.env.ADMIN_PASSWORD ?? "");

    await page.getByRole("button", { name: "Thêm nhân viên" }).click();
    const dialog = page.getByRole("dialog");
    await dialog.getByLabel("Email").fill(email);
    await dialog.getByLabel("Họ tên").fill("Nhân Viên Mới");
    await dialog.getByLabel("Vai trò").selectOption("Nhân viên bán hàng");
    await dialog.getByRole("button", { name: "Tạo tài khoản" }).click();
    await expect(dialog).toBeHidden();

    const staffDevice = await browser.newContext();
    const staff = await staffDevice.newPage();
    await staff.goto("/quen-mat-khau");
    await staff.getByLabel("Email").fill(email);
    await staff.getByRole("button", { name: "Gửi mã xác nhận" }).click();
    await staff.getByLabel("Mã xác nhận").fill(await latestCode("RESET_PASSWORD", email));
    await staff.getByLabel("Mật khẩu mới").fill(PASSWORD);
    await staff.getByRole("button", { name: "Đổi mật khẩu" }).click();
    await expect(staff).toHaveURL("/dang-nhap");
    await logIn(staff, email, PASSWORD);
    await expect(staff.getByRole("button", { name: "Đăng xuất" })).toBeVisible();
    await staff.goto("/admin/tai-khoan");
    await expect(staff.getByRole("heading", { name: "Không có quyền" })).toBeVisible();

    await page.getByLabel("Email hoặc họ tên").fill(email);
    await page.getByRole("button", { name: "Tìm" }).click();
    await page.getByRole("link", { name: email }).click();
    await page.getByLabel("Quản lý tài khoản và quyền").check();
    await page.getByRole("button", { name: "Lưu quyền" }).click();
    await expect(page.getByText("Đã lưu quyền")).toBeVisible();
    const overflow = await page.evaluate(
      () => document.documentElement.scrollWidth - document.documentElement.clientWidth,
    );
    expect(overflow).toBe(0);
    await staff.reload();
    await expect(staff.getByRole("link", { name: "Tài khoản" }).first()).toBeVisible();

    await page.getByRole("button", { name: "Khóa tài khoản" }).click();
    await page.getByRole("dialog").getByRole("button", { name: "Khóa" }).click();
    await expect(page.getByRole("button", { name: "Mở khóa tài khoản" })).toBeVisible();
    await staff.reload();
    await expect(staff).toHaveURL(/\/dang-nhap/);
    await logIn(staff, email, PASSWORD);
    await expect(staff.getByRole("main").getByRole("alert")).toContainText("đã bị khóa");
    await staffDevice.close();
  },
);
