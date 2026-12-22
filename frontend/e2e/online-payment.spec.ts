import { expect, test } from "@playwright/test";
import { PROVINCES } from "../src/lib/provinces";
import { adminApi } from "./admin-api";
import { addAddress, loginStaff, register } from "./register";

test(
  "customer leaves the gateway, tries again and pays while staff see both on a 360px screen",
  { tag: "@thanh-toan" },
  async ({ page, request, browser, baseURL }) => {
    test.setTimeout(60_000);
    const mark = String(Date.now());
    const api = await adminApi(request, baseURL);
    await api.deliverEverywhereButCaoBang(Object.keys(PROVINCES));
    const { saved } = await api.createProduct({
      sku: `PAY-${mark}`,
      name: `Tai nghe ${mark}`,
      brand: `Hãng trả ${mark}`,
      category: "phu-kien",
      listPrice: 300_000,
      stock: 1,
      active: true,
    });

    await page.setViewportSize({ width: 360, height: 740 });
    await register(page, `tra-online-${mark}@example.com`);
    await page.goto(`/san-pham/${saved?.slug}`);
    await page.getByRole("button", { name: "Thêm vào giỏ" }).click();
    await page.getByRole("link", { name: "Giỏ hàng (1)" }).click();
    await page.getByRole("link", { name: "Đặt hàng" }).click();
    await addAddress(page);
    await page.getByLabel("Thanh toán online").check();
    await page.getByRole("button", { name: "Đặt hàng" }).click();
    await expect(page).toHaveURL(/\/don-hang\/DH/);
    const code = page.url().split("/").at(-1) ?? "";

    const pay = page.getByRole("button", { name: "Trả qua Cổng thử nghiệm" });
    await pay.click();
    await page.getByRole("button", { name: "Không trả" }).click();
    await expect(page).toHaveURL(`/don-hang/${code}/thanh-toan`);
    await expect(page.getByRole("heading", { name: "Đang chờ kết quả" })).toBeVisible();
    const overflow = await page.evaluate(
      () => document.documentElement.scrollWidth - document.documentElement.clientWidth,
    );
    expect(overflow).toBe(0);
    await pay.click();
    await page.getByRole("button", { name: "Trả tiền" }).click();
    await expect(page.getByRole("heading", { name: "Đã thanh toán" })).toBeVisible();
    await page.getByRole("link", { name: "Xem đơn hàng" }).click();
    await expect(page.getByText("Thanh toán online, đã thanh toán")).toBeVisible();
    await expect(pay).toHaveCount(0);

    const staffDevice = await browser.newContext({ viewport: { width: 360, height: 740 } });
    const staff = await staffDevice.newPage();
    await loginStaff(staff, `/admin/don-hang/${code}`);
    await expect(staff.getByText("330.000đ, không thành công")).toBeVisible();
    await expect(staff.getByText("330.000đ, đã ghi nhận")).toBeVisible();
    await expect(staff.getByRole("button", { name: "Đã nhận tiền" })).toHaveCount(0);
    await expect(staff.getByRole("button", { name: "Xác nhận đơn" })).toBeVisible();
    await staffDevice.close();
  },
);
