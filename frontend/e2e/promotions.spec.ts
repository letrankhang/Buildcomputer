import { expect, type Page, test } from "@playwright/test";
import { PROVINCES } from "../src/lib/provinces";
import { adminApi } from "./admin-api";
import { addAddress, loginStaff, register } from "./register";

const HOUR = 3_600_000;
const local = (time: number) => new Date(time + 7 * HOUR).toISOString().slice(0, 16);

async function schedule(page: Page, name: string) {
  await page.getByLabel("Tên chương trình").fill(name);
  await page.getByLabel("Bắt đầu").fill(local(Date.now() - HOUR));
  await page.getByLabel("Kết thúc").fill(local(Date.now() + HOUR));
}

async function save(page: Page) {
  await page.getByRole("button", { name: "Lưu khuyến mãi" }).click();
  await expect(page.getByRole("dialog")).toBeHidden();
}

test(
  "a flash price, a combo and a coupon add up as promised on a 360px screen",
  { tag: "@khuyen-mai" },
  async ({ page, request, browser, baseURL }) => {
    test.setTimeout(90_000);
    const mark = String(Date.now());
    const api = await adminApi(request, baseURL);
    await api.deliverEverywhereButCaoBang(Object.keys(PROVINCES));
    const product = (code: string, listPrice: number) =>
      api.createProduct({
        sku: `${code}-${mark}`,
        name: `${code} ${mark}`,
        brand: `Hãng ${code} ${mark}`,
        category: "phu-kien",
        listPrice,
        stock: 5,
        active: true,
      });
    const { saved: mouse } = await product("CHUOT", 1_000_000);
    await product("PHIM", 500_000);

    const staffDevice = await browser.newContext({ viewport: { width: 360, height: 740 } });
    const staff = await staffDevice.newPage();
    await loginStaff(staff, "/admin/khuyen-mai");
    await staff.getByRole("button", { name: "Thêm Flash Sale" }).click();
    await schedule(staff, `Giờ vàng ${mark}`);
    await staff.getByLabel("Mã SKU").fill(`CHUOT-${mark}`);
    await staff.getByLabel("Số lượng").fill("1");
    await staff.getByLabel("Giá Flash Sale").fill("2.000.000");
    await staff.getByRole("button", { name: "Lưu khuyến mãi" }).click();
    await expect(staff.getByText("phải nhỏ hơn giá niêm yết")).toBeVisible();
    await staff.getByLabel("Giá Flash Sale").fill("900.000");
    await save(staff);
    await staff.getByRole("button", { name: "Thêm combo" }).click();
    await schedule(staff, `Bàn làm việc ${mark}`);
    await staff.getByLabel("Giảm cho mỗi bộ").fill("100.000");
    await staff.getByLabel("Mã SKU").fill(`CHUOT-${mark}`);
    await staff.getByRole("button", { name: "Thêm sản phẩm" }).click();
    await staff
      .getByRole("group", { name: "Sản phẩm 2" })
      .getByLabel("Mã SKU")
      .fill(`PHIM-${mark}`);
    await save(staff);
    await staff.getByRole("button", { name: "Thêm mã giảm giá" }).click();
    await schedule(staff, `Khách mới ${mark}`);
    await staff.getByRole("textbox", { name: "Mã giảm giá" }).fill(`GIAM-${mark}`);
    await staff.getByLabel("Giảm phần trăm").fill("10");
    await staff.getByLabel("Giảm tối đa").fill("50.000");
    await save(staff);
    await expect(staff.getByText("Giảm 10%, tối đa 50.000đ").first()).toBeVisible();

    await page.setViewportSize({ width: 360, height: 740 });
    await register(page, `khuyen-mai-${mark}@example.com`);
    await page.goto(`/san-pham/${mouse?.slug}`);
    await expect(page.getByText("Flash Sale, còn 1 sản phẩm giá này")).toBeVisible();
    await expect(page.getByText(/Còn 00:\d\d:\d\d/)).toBeVisible();
    await page.getByRole("link", { name: "Khuyến mãi", exact: true }).click();
    await page.getByRole("button", { name: `Thêm Bàn làm việc ${mark} vào giỏ` }).click();
    await page.getByRole("link", { name: "Giỏ hàng (2)" }).click();
    const cart = page.getByRole("region", { name: "Tạm tính" });
    await expect(cart).toContainText("1.400.000đ");
    await expect(cart).toContainText("-100.000đ");
    await page.getByRole("link", { name: "Đặt hàng" }).click();
    await addAddress(page);
    const summary = page.getByRole("region", { name: "Đơn hàng" });
    await expect(summary).toContainText("1.330.000đ");
    await page.getByRole("textbox", { name: "Mã giảm giá" }).fill("SAI");
    await page.getByRole("button", { name: "Áp dụng" }).click();
    await expect(page.getByText("Mã giảm giá không đúng hoặc đã hết hạn")).toBeVisible();
    await page.getByRole("textbox", { name: "Mã giảm giá" }).fill(`giam-${mark}`);
    await page.getByRole("button", { name: "Áp dụng" }).click();
    await expect(summary).toContainText("1.280.000đ");
    const overflow = await page.evaluate(
      () => document.documentElement.scrollWidth - document.documentElement.clientWidth,
    );
    expect(overflow).toBe(0);
    await page.getByRole("button", { name: "Đặt hàng" }).click();
    await expect(page.getByRole("heading", { name: /Đơn hàng DH/ })).toBeVisible();
    await expect(page.getByText("1.280.000đ")).toBeVisible();

    await page.goto(`/san-pham/${mouse?.slug}`);
    await expect(async () => {
      await page.reload();
      await expect(page.getByText("Flash Sale, còn")).toHaveCount(0);
    }).toPass({ timeout: 20_000 });
    await staff.reload();
    await expect(staff.getByText("đã bán 1/1").first()).toBeVisible();
    await staffDevice.close();
  },
);
