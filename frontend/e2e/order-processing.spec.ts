import { randomUUID } from "node:crypto";
import { expect, type Page, test } from "@playwright/test";
import { PROVINCES } from "../src/lib/provinces";
import { adminApi } from "./admin-api";
import { PASSWORD, register } from "./register";

async function confirm(page: Page, open: string, agree: string) {
  await page.getByRole("button", { name: open, exact: true }).click();
  await page.getByRole("dialog").getByRole("button", { name: agree }).click();
  await expect(page.getByRole("dialog")).toBeHidden();
}

test(
  "staff ship and finish one order while the customer cancels another on a 360px screen",
  { tag: "@xu-ly-don" },
  async ({ page, request, browser, baseURL }) => {
    test.setTimeout(60_000);
    const mark = String(Date.now());
    const email = `xu-ly-${mark}@example.com`;
    const api = await adminApi(request, baseURL);
    await api.deliverEverywhereButCaoBang(Object.keys(PROVINCES));
    const { variantId } = await api.createProduct({
      sku: `SHIP-${mark}`,
      name: `Màn hình ${mark}`,
      brand: `Hãng giao ${mark}`,
      category: "phu-kien",
      listPrice: 200_000,
      stock: 3,
      active: true,
    });
    await page.setViewportSize({ width: 360, height: 740 });
    await register(page, email);

    const origin = { Origin: baseURL ?? "" };
    const login = await request.post("/api/v1/auth/login", {
      data: { email, password: PASSWORD },
      headers: origin,
    });
    const headers = { ...origin, Authorization: `Bearer ${(await login.json()).accessToken}` };
    const address = await request.post("/api/v1/me/addresses", {
      headers,
      data: {
        recipient: `Lê ${mark}`,
        phone: "0912345678",
        province: "HA_NOI",
        ward: "Hoàn Kiếm",
        street: "1 Tràng Tiền",
        makeDefault: true,
      },
    });
    const { id: addressId } = await address.json();
    async function order(paymentMethod: string): Promise<string> {
      const response = await request.post("/api/v1/orders", {
        headers: { ...headers, "Idempotency-Key": randomUUID() },
        data: {
          addressId,
          paymentMethod,
          note: "",
          lines: [{ variantId, quantity: 1 }],
          expectedTotal: 230_000,
        },
      });
      expect(response.status(), await response.text()).toBe(201);
      return (await response.json()).code;
    }
    const kept = await order("COD");
    const dropped = await order("BANK_TRANSFER");

    const staffDevice = await browser.newContext({ viewport: { width: 360, height: 740 } });
    const staff = await staffDevice.newPage();
    await staff.goto("/admin/don-hang");
    await staff.getByLabel("Email").fill(process.env.ADMIN_EMAIL ?? "");
    await staff.getByLabel("Mật khẩu").fill(process.env.ADMIN_PASSWORD ?? "");
    await staff.getByRole("button", { name: "Đăng nhập" }).click();
    await staff.getByLabel("Mã đơn, tên hoặc số điện thoại").fill(`lê ${mark}`);
    await staff.getByRole("button", { name: "Tìm đơn" }).click();
    await expect(staff.getByRole("link", { name: dropped })).toBeVisible();
    await staff.getByRole("link", { name: kept }).click();
    await confirm(staff, "Xác nhận đơn", "Đồng ý xác nhận");

    await staff.getByRole("button", { name: "Xuất kho và giao" }).click();
    const dialog = staff.getByRole("dialog");
    await dialog.getByLabel("Tạo vận đơn").selectOption("Nhập tay mã vận đơn");
    await dialog.getByLabel("Đơn vị vận chuyển").fill("GHN");
    await dialog.getByLabel("Mã vận đơn").fill(`VD-${mark}`);
    await dialog.getByRole("button", { name: "Xác nhận giao" }).click();
    await expect(dialog.getByText("Cần 1 serial, đang có 0")).toBeVisible();
    await dialog.getByLabel("Serial").fill(`sn-${mark}`);
    await dialog.getByRole("button", { name: "Xác nhận giao" }).click();
    await expect(dialog).toBeHidden();
    await expect(staff.getByRole("button", { name: "Hoàn thành" })).toHaveCount(0);
    await confirm(staff, "Đã nhận tiền", "Xác nhận đã nhận");
    const revenue = await api.revenueToday();
    await confirm(staff, "Hoàn thành", "Đồng ý hoàn thành");
    await expect(staff.getByText("Hoàn thành, đã thanh toán")).toBeVisible();
    expect((await api.revenueToday()) - revenue).toBeGreaterThanOrEqual(200_000);
    const download = staff.waitForEvent("download");
    await staff.getByRole("button", { name: "Tải phiếu bán hàng" }).click();
    expect((await download).suggestedFilename()).toBe(`phieu-ban-hang-${kept}.pdf`);
    const overflow = await staff.evaluate(
      () => document.documentElement.scrollWidth - document.documentElement.clientWidth,
    );
    expect(overflow).toBe(0);

    await page.goto("/tai-khoan");
    await page.getByRole("link", { name: "Đơn hàng của bạn" }).click();
    await page.getByRole("link", { name: kept }).click();
    await expect(page.getByText(`GHN, mã vận đơn VD-${mark}`)).toBeVisible();
    await expect(page.getByRole("button", { name: "Hủy đơn" })).toHaveCount(0);
    await page.getByRole("link", { name: "Tất cả đơn hàng" }).click();
    await page.getByRole("link", { name: dropped }).click();
    await page.getByRole("button", { name: "Hủy đơn" }).click();
    await page.getByLabel("Lý do").fill("Đặt nhầm");
    await page.getByRole("button", { name: "Đồng ý hủy" }).click();
    await expect(page.getByText("Lý do: Đặt nhầm")).toBeVisible();

    await staff.goto(`/admin/kho?q=SHIP-${mark}`);
    const cells = staff.getByRole("row", { name: `SHIP-${mark}` }).getByRole("cell");
    await expect(cells.nth(1)).toHaveText("2");
    await expect(cells.nth(2)).toHaveText("0");
    await staffDevice.close();
  },
);
