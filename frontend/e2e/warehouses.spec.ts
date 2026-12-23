import { randomUUID } from "node:crypto";
import { expect, type Page, test } from "@playwright/test";
import { PROVINCES } from "../src/lib/provinces";
import { adminApi } from "./admin-api";
import { loginStaff, PASSWORD, register } from "./register";

async function expectNoOverflow(page: Page, what: string) {
  const overflow = await page.evaluate(
    () => document.documentElement.scrollWidth - document.documentElement.clientWidth,
  );
  expect(overflow, `FIX: let ${what} wrap at 360px`).toBe(0);
}

test(
  "goods move between warehouses and an order leaves from the one staff choose",
  { tag: "@nhieu-kho" },
  async ({ page, request, browser, baseURL }) => {
    test.setTimeout(120_000);
    const mark = String(Date.now());
    const sku = `NK-${mark}`;
    const warehouse = `Kho ${mark}`;
    const email = `nhieu-kho-${mark}@example.com`;
    const api = await adminApi(request, baseURL);
    await api.deliverEverywhereButCaoBang(Object.keys(PROVINCES));
    const { variantId } = await api.createProduct({
      sku,
      name: `Bàn phím ${mark}`,
      brand: `Hãng ${mark}`,
      category: "phu-kien",
      listPrice: 200_000,
      stock: 3,
      active: true,
    });

    const staff = await (
      await browser.newContext({ baseURL, viewport: { width: 360, height: 740 } })
    ).newPage();
    const dialog = staff.getByRole("dialog");
    await loginStaff(staff, "/admin/dia-diem-kho");
    await staff.getByRole("button", { name: "Thêm kho" }).click();
    await dialog.getByLabel("Tên kho").fill(warehouse);
    await dialog.getByLabel("Địa chỉ").fill("Quận 7, TP.HCM");
    await dialog.getByRole("button", { name: "Lưu" }).click();
    await expect(staff.getByText(warehouse, { exact: true })).toBeVisible();

    await staff.goto("/admin/phieu-kho");
    await staff.getByRole("link", { name: "Chuyển kho" }).click();
    await staff.getByLabel("Đến kho").selectOption(warehouse);
    await staff.getByLabel("Thêm sản phẩm theo tên hoặc mã SKU").fill(sku);
    await staff.getByRole("button", { name: "Tìm sản phẩm" }).click();
    await staff.getByRole("button", { name: `${sku} Bàn phím` }).click();
    await staff.getByLabel("Số lượng").fill("2");
    await expectNoOverflow(staff, "the transfer form");
    await staff.getByRole("button", { name: "Lưu phiếu" }).click();
    await staff.getByRole("button", { name: "Duyệt phiếu" }).click();
    await dialog.getByRole("button", { name: "Đồng ý duyệt" }).click();
    await expect(staff.getByText("Đã duyệt", { exact: true })).toBeVisible();

    await staff.goto(`/admin/kho?q=${sku}`);
    const places = staff.getByRole("list", { name: `${sku} theo kho` }).getByRole("listitem");
    await expect(places).toHaveText(["Kho chính: 1", `${warehouse}: 2`]);
    await expect(staff.getByRole("cell", { name: "3", exact: true }).first()).toBeVisible();
    await expectNoOverflow(staff, "the stock list");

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
        recipient: "Lê An",
        phone: "0912345678",
        province: "HA_NOI",
        ward: "Hoàn Kiếm",
        street: "1 Tràng Tiền",
        makeDefault: true,
      },
    });
    const placed = await request.post("/api/v1/orders", {
      headers: { ...headers, "Idempotency-Key": randomUUID() },
      data: {
        addressId: (await address.json()).id,
        paymentMethod: "COD",
        note: "",
        lines: [{ variantId, quantity: 3 }],
        expectedTotal: 630_000,
      },
    });
    expect(placed.status(), await placed.text()).toBe(201);
    const { code } = await placed.json();

    await staff.goto(`/admin/don-hang/${code}`);
    await expect(staff.getByText("Hàng đang giữ ở 2 kho")).toBeVisible();
    await expectNoOverflow(staff, "the warehouse panel");
    await staff.getByLabel("Xuất từ kho").selectOption(warehouse);
    await staff.getByRole("button", { name: "Chọn kho này" }).click();
    await expect(staff.getByText(`${warehouse} đang giữ đủ hàng của đơn này.`)).toBeVisible();
    await staff.getByRole("button", { name: "Xác nhận đơn" }).click();
    await dialog.getByRole("button", { name: "Đồng ý xác nhận" }).click();
    await staff.getByRole("button", { name: "Xuất kho và giao" }).click();
    const provider = dialog.getByLabel("Tạo vận đơn");
    await dialog.getByLabel("Serial").fill(`a-${mark}\nb-${mark}\nc-${mark}`);
    if (await provider.isVisible()) {
      await provider.selectOption({ label: "Nhập tay mã vận đơn" });
    }
    await dialog.getByLabel("Đơn vị vận chuyển").fill("GHN");
    await dialog.getByRole("textbox", { name: "Mã vận đơn" }).fill(`GHN-${mark}`);
    await dialog.getByRole("button", { name: "Xác nhận giao" }).click();
    await expect(dialog).toBeHidden();

    await staff.goto(`/admin/kho?q=${sku}`);
    await expect(places).toHaveText(["Kho chính: 0", `${warehouse}: 0`]);
    await staff.context().close();
  },
);
