import { expect, test } from "@playwright/test";
import { PROVINCES } from "../src/lib/provinces";
import { adminApi } from "./admin-api";
import { addAddress, loginStaff, register } from "./register";

const REJECTED_TAX_CODE = "0000000000";

test(
  "a completed order gets an e-invoice, and staff see the ones that failed",
  { tag: "@hoa-don" },
  async ({ page, request, browser, baseURL }) => {
    test.setTimeout(120_000);
    const mark = String(Date.now());
    const api = await adminApi(request, baseURL);
    await api.deliverEverywhereButCaoBang(Object.keys(PROVINCES));
    const { saved, variantId } = await api.createProduct({
      sku: `HOA-DON-${mark}`,
      name: `Bàn phím ${mark}`,
      brand: `Hãng ${mark}`,
      category: "phu-kien",
      listPrice: 500_000,
      stock: 5,
      active: true,
    });
    await page.setViewportSize({ width: 360, height: 740 });
    await register(page, `hoa-don-${mark}@example.com`);

    async function buy(taxCode: string) {
      await page.goto(`/san-pham/${saved?.slug}`);
      await page.getByRole("button", { name: "Thêm vào giỏ" }).click();
      await page.getByRole("link", { name: "Giỏ hàng (1)" }).click();
      await page.getByRole("link", { name: "Đặt hàng" }).click();
      if (taxCode === REJECTED_TAX_CODE) {
        await addAddress(page);
      }
      await page.getByLabel("Xuất hóa đơn", { exact: true }).check();
      await page.getByLabel("Tên công ty hoặc cá nhân").fill("Công ty Thử Nghiệm");
      await page.getByLabel("Mã số thuế").fill(taxCode);
      await page.getByLabel("Địa chỉ trên hóa đơn").fill("1 Tràng Tiền, Hà Nội");
      await page.getByLabel("Email nhận hóa đơn").fill("ke-toan@example.com");
      await page.getByRole("button", { name: "Đặt hàng" }).click();
      await expect(page.getByRole("heading", { name: /Đơn hàng DH/ })).toBeVisible();
      const code = page.url().split("/").at(-1) ?? "";
      await api.completeOrder(code, { [variantId]: [`${taxCode}-${mark}`] });
      return code;
    }

    const failed = await buy(REJECTED_TAX_CODE);
    const good = await buy("0101234567");

    await expect(async () => {
      await page.reload();
      await expect(page.getByText(/Hóa đơn điện tử số THU-/)).toBeVisible({ timeout: 2_000 });
    }).toPass({ timeout: 40_000 });
    const download = page.waitForEvent("download");
    await page.getByRole("button", { name: "Tải hóa đơn" }).click();
    expect((await download).suggestedFilename()).toMatch(/^hoa-don-THU-.*\.pdf$/);

    const staffDevice = await browser.newContext({ viewport: { width: 360, height: 740 } });
    const staff = await staffDevice.newPage();
    await loginStaff(staff, "/admin/hoa-don?status=FAILED");
    const row = staff.getByRole("listitem").filter({ hasText: failed });
    await expect(row.getByText("Mã số thuế người mua không tồn tại")).toBeVisible();
    await row.getByRole("button", { name: "Gửi lại" }).click();
    await expect(staff.getByText(/Đã đưa vào hàng chờ gửi/)).toBeVisible();
    await staff.getByLabel("Mã đơn hoặc số hóa đơn").fill(good);
    await staff.getByLabel("Trạng thái").selectOption("Tất cả");
    await staff.getByRole("button", { name: "Tìm hóa đơn" }).click();
    await expect(staff.getByRole("listitem").filter({ hasText: good })).toContainText("Đã lập");
    expect(
      await staff.evaluate(
        () => document.documentElement.scrollWidth - document.documentElement.clientWidth,
      ),
    ).toBe(0);
    await staff.goto("/admin");
    await expect(staff.getByRole("link", { name: /hóa đơn điện tử bị lỗi/ })).toBeVisible();
    await staffDevice.close();
  },
);
