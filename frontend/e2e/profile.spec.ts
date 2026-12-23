import { expect, type Page, test } from "@playwright/test";
import { fillRegistration, latestCode, PASSWORD } from "./register";

async function addAddress(page: Page, recipient: string, makeDefault: boolean) {
  await page.getByRole("button", { name: "Thêm địa chỉ" }).click();
  const dialog = page.getByRole("dialog");
  await dialog.getByLabel("Người nhận").fill(recipient);
  await dialog.getByLabel("Số điện thoại").fill("0912 345 678");
  await dialog.getByLabel("Tỉnh, thành phố").selectOption("Đà Nẵng");
  await dialog.getByLabel("Phường, xã").fill("Phường Hải Châu");
  await dialog.getByLabel("Số nhà, tên đường").fill("12 Bạch Đằng");
  if (makeDefault) {
    await dialog.getByLabel("Đặt làm địa chỉ mặc định").check();
  }
  await dialog.getByRole("button", { name: "Lưu địa chỉ" }).click();
  await expect(dialog).toBeHidden();
  await expect(page.getByRole("listitem").filter({ hasText: recipient })).toBeVisible();
}

test(
  "customer keeps a profile and an address book on a 360px screen",
  { tag: "@tai-khoan" },
  async ({ page }) => {
    await page.setViewportSize({ width: 360, height: 740 });
    const email = `ho-so-${Date.now()}@example.com`;
    await fillRegistration(page, email);
    await page.getByLabel("Mã xác nhận").fill(await latestCode("REGISTER", email));
    await page.getByRole("button", { name: "Hoàn tất đăng ký" }).click();
    await page.getByRole("button", { name: "Đăng xuất" }).click();
    await expect(page.getByRole("banner").getByRole("link", { name: "Đăng nhập" })).toBeVisible();

    await page.goto("/tai-khoan");
    await expect(page).toHaveURL("/dang-nhap?tiep=%2Ftai-khoan");
    await page.getByLabel("Email").fill(email);
    await page.getByLabel("Mật khẩu").fill(PASSWORD);
    await page.getByRole("button", { name: "Đăng nhập" }).click();
    await expect(page).toHaveURL("/tai-khoan");

    await page.getByLabel("Họ tên").fill("Tên Mới");
    await page.getByRole("button", { name: "Lưu hồ sơ" }).click();
    await expect(page.getByText("Đã lưu hồ sơ")).toBeVisible();

    await addAddress(page, "Nhà riêng", false);
    await addAddress(page, "Cơ quan", true);
    await page.reload();
    await expect(page.getByLabel("Họ tên")).toHaveValue("Tên Mới");
    const defaults = page.getByRole("listitem").filter({ hasText: "Mặc định" });
    await expect(defaults).toHaveCount(1);
    await expect(defaults).toContainText("Cơ quan");
    const overflow = await page.evaluate(
      () => document.documentElement.scrollWidth - document.documentElement.clientWidth,
    );
    expect(overflow).toBe(0);

    await page.getByRole("button", { name: "Xóa địa chỉ của Cơ quan" }).click();
    await page.getByRole("dialog").getByRole("button", { name: "Xóa địa chỉ" }).click();
    await expect(defaults).toContainText("Nhà riêng");
  },
);
