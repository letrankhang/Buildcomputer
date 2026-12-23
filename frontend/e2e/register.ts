import { execFileSync } from "node:child_process";
import { expect, type Page } from "@playwright/test";

export const PASSWORD = "mat-khau-rieng-1";

const apiLog = () =>
  execFileSync("docker", ["compose", "logs", "api", "--no-log-prefix"], {
    cwd: "../infra",
    encoding: "utf8",
    maxBuffer: 64 * 1024 * 1024,
  });

export async function latestMail(email: string): Promise<string> {
  const mail = () => apiLog().split(`Mail to ${email}: `).slice(1).at(-1)?.slice(0, 2_000) ?? "";
  await expect.poll(mail).not.toBe("");
  return mail();
}

function codes(purpose: string, email: string): string[] {
  return [...apiLog().matchAll(new RegExp(`OTP ${purpose} for ${email}: (\\d{6})`, "g"))].map(
    (match) => match[1] ?? "",
  );
}

export async function latestCode(purpose: string, email: string): Promise<string> {
  await expect.poll(() => codes(purpose, email).length).toBeGreaterThan(0);
  return codes(purpose, email).at(-1) ?? "";
}

export async function fillRegistration(page: Page, email: string) {
  await page.goto("/dang-ky");
  await page.getByLabel("Họ tên").fill("Khách Thử");
  await page.getByLabel("Email").fill(email);
  await page.getByLabel("Mật khẩu").fill(PASSWORD);
  await page.getByLabel("Tôi đồng ý với chính sách bảo mật").check();
  await page.getByRole("button", { name: "Đăng ký" }).click();
}

export async function register(page: Page, email: string) {
  await fillRegistration(page, email);
  await page.getByLabel("Mã xác nhận").fill(await latestCode("REGISTER", email));
  await page.getByRole("button", { name: "Hoàn tất đăng ký" }).click();
  await expect(page.getByRole("button", { name: "Đăng xuất" })).toBeVisible();
}

export async function addAddress(page: Page) {
  await page.getByRole("button", { name: "Thêm địa chỉ" }).click();
  const dialog = page.getByRole("dialog");
  await dialog.getByLabel("Người nhận").fill("Lê An");
  await dialog.getByLabel("Số điện thoại").fill("0912345678");
  await dialog.getByLabel("Tỉnh, thành phố").selectOption("Hà Nội");
  await dialog.getByLabel("Phường, xã").fill("Hoàn Kiếm");
  await dialog.getByLabel("Số nhà, tên đường").fill("1 Tràng Tiền");
  await dialog.getByRole("button", { name: "Lưu địa chỉ" }).click();
  await expect(dialog).toBeHidden();
}

export async function openFromAdminMenu(page: Page, name: string) {
  await page.getByText("Menu quản trị").click();
  await page
    .getByRole("navigation", { name: "Quản trị" })
    .getByRole("link", { name, exact: true })
    .click();
}

export async function loginStaff(page: Page, path: string) {
  await page.goto(path);
  await page.getByLabel("Email").fill(process.env.ADMIN_EMAIL ?? "");
  await page.getByLabel("Mật khẩu").fill(process.env.ADMIN_PASSWORD ?? "");
  await page.getByRole("button", { name: "Đăng nhập" }).click();
}
