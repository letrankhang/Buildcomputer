import { expect, type Page, test } from "@playwright/test";
import { PROVINCES } from "../src/lib/provinces";
import { adminApi } from "./admin-api";
import { createCompletePc } from "./pc-parts";
import { addAddress, loginStaff, register } from "./register";

async function step(page: Page, open: string, agree: string, note?: string) {
  await page.getByRole("button", { name: open, exact: true }).click();
  const dialog = page.getByRole("dialog");
  if (note) {
    await dialog.getByRole("textbox").fill(note);
  }
  await dialog.getByRole("button", { name: agree }).click();
  await expect(dialog).toBeHidden();
}

test(
  "a computer is bought with assembly, gets a new part after a failed test and is shipped on a 360px screen",
  { tag: "@lap-rap" },
  async ({ page, request, browser, baseURL }) => {
    test.setTimeout(90_000);
    const mark = String(Date.now());
    const items = await createCompletePc(request, baseURL, mark);
    await (await adminApi(request, baseURL)).deliverEverywhereButCaoBang(Object.keys(PROVINCES));

    await page.setViewportSize({ width: 360, height: 740 });
    await register(page, `lap-rap-${mark}@example.com`);
    const parts = items.map(({ slot, variantId }) => `${slot}:${variantId}:1`);
    await page.goto(`/build-pc?${parts.map((part) => `pc=${part}`).join("&")}`);
    await page.getByRole("button", { name: "Thêm cả bộ vào giỏ" }).click();
    await page.getByLabel("Lắp ráp và kiểm tra, thêm 500.000đ").check();
    await page.getByRole("button", { name: "Thêm vào giỏ", exact: true }).click();
    await expect(page.getByText("Phí lắp ráp 1 bộ")).toBeVisible();
    await page.getByRole("link", { name: "Đặt hàng" }).click();
    await addAddress(page);
    const summary = page.getByRole("region", { name: "Đơn hàng" });
    await expect(summary).toContainText("6.530.000đ");
    await summary.getByRole("button", { name: "Đặt hàng" }).click();
    await expect(page).toHaveURL(/\/don-hang\/DH/);
    const code = new URL(page.url()).pathname.split("/").at(-1) ?? "";

    const device = await browser.newContext({ viewport: { width: 360, height: 740 } });
    const staff = await device.newPage();
    await loginStaff(staff, `/admin/don-hang/${code}`);
    await step(staff, "Xác nhận đơn", "Đồng ý xác nhận");
    const ticket = staff.getByRole("region", { name: "Phiếu lắp ráp" });
    await expect(ticket).toContainText("Chờ linh kiện");
    await expect(staff.getByRole("button", { name: "Giao máy" })).toHaveCount(0);

    await staff.getByRole("button", { name: "Giao linh kiện" }).click();
    for (const { slot } of items) {
      await staff.getByLabel(`Serial ${slot} ${mark}`).fill(`${slot}-A`);
    }
    await staff.getByRole("button", { name: "Xuất linh kiện" }).click();
    await expect(ticket).toContainText("Đang lắp");
    await step(staff, "Nhận phiếu", "Đồng ý nhận");
    await step(staff, "Lắp xong", "Bắt đầu kiểm tra");
    await step(staff, "Chưa đạt", "Quay lại bước lắp", "RAM báo lỗi");

    await staff.getByRole("button", { name: "Thay linh kiện lỗi" }).click();
    await staff.getByLabel("Linh kiện", { exact: true }).selectOption(`RAM ${mark}`);
    await staff.getByLabel("Serial món thay").fill("RAM-B");
    await staff.getByLabel("Lỗi gặp phải").fill("Báo lỗi khi kiểm tra");
    await staff.getByRole("button", { name: "Thay linh kiện", exact: true }).click();
    await expect(staff.getByText(`RAM ${mark}: RAM-B`)).toBeVisible();
    await step(staff, "Lắp xong", "Bắt đầu kiểm tra");
    await step(staff, "Kiểm tra đạt", "Xác nhận đạt", "Chạy 2 giờ, ổn định");

    await staff.getByRole("button", { name: "Giao máy" }).click();
    await staff.getByLabel("Tạo vận đơn").selectOption("Nhập tay mã vận đơn");
    await staff.getByLabel("Đơn vị vận chuyển").fill("GHN");
    await staff.getByLabel("Mã vận đơn").fill(`VD-${mark}`);
    await staff.getByRole("button", { name: "Xác nhận giao" }).click();
    await expect(staff.getByText("Đang giao, chưa thanh toán")).toBeVisible();
    const overflow = await staff.evaluate(
      () => document.documentElement.scrollWidth - document.documentElement.clientWidth,
    );
    expect(overflow).toBe(0);
    await staff.goto("/admin/lap-rap");
    await expect(staff.getByRole("link", { name: code })).toBeVisible();
    await device.close();
  },
);

test(
  "admin sells a ready computer whose stock is that of its parts",
  { tag: "@lap-rap" },
  async ({ page, request, baseURL }) => {
    const mark = String(Date.now());
    const items = await createCompletePc(request, baseURL, mark);
    const api = await adminApi(request, baseURL);
    await api.createTemplate(`Mẫu bộ ${mark}`, "OFFICE", items);
    const { saved } = await api.createProduct({
      sku: `PC-${mark}`,
      name: `PC văn phòng ${mark}`,
      brand: `Hãng PC ${mark}`,
      category: "pc",
      active: true,
    });

    await loginStaff(page, "/admin/mau-cau-hinh");
    const template = page.getByRole("listitem").filter({ hasText: `Mẫu bộ ${mark}` });
    await template.getByRole("button", { name: "Dùng cho PC bộ" }).click();
    await page.getByLabel("Mã SKU của PC bộ").fill(`PC-${mark}`);
    await page.getByRole("button", { name: "Lưu cách ghép" }).click();
    await expect(page.getByRole("listitem").filter({ hasText: `PC-${mark}` })).toContainText(
      "Bán được 5 bộ",
    );
    await page.goto(`/san-pham/${saved?.slug}`);
    await expect(page.getByRole("button", { name: "Thêm vào giỏ" })).toBeEnabled();
  },
);
