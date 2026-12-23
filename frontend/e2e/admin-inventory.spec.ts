import { expect, type Page, test } from "@playwright/test";
import { adminApi } from "./admin-api";
import { openFromAdminMenu } from "./register";

const email = process.env.ADMIN_EMAIL ?? "";
const password = process.env.ADMIN_PASSWORD ?? "";

async function addLine(page: Page, sku: string) {
  await page.getByLabel("Thêm sản phẩm theo tên hoặc mã SKU").fill(sku);
  await page.getByRole("button", { name: "Tìm sản phẩm" }).click();
  await page.getByRole("button", { name: `${sku} Bàn phím` }).click();
}

async function approve(page: Page) {
  await page.getByRole("button", { name: "Duyệt phiếu" }).click();
  await page.getByRole("dialog").getByRole("button", { name: "Đồng ý duyệt" }).click();
}

test(
  "stock follows a receipt, an issue with serials and a count on a 360px screen",
  { tag: "@kho" },
  async ({ page, request, baseURL }) => {
    const sku = `KB-${Date.now()}`;
    const api = await adminApi(request, baseURL);
    await api.createProduct({
      sku,
      name: `Bàn phím ${sku}`,
      brand: `Hãng ${sku}`,
      category: "phu-kien",
    });
    await page.setViewportSize({ width: 360, height: 740 });
    await page.goto("/admin/nha-cung-cap");
    await page.getByLabel("Email").fill(email);
    await page.getByLabel("Mật khẩu").fill(password);
    await page.getByRole("button", { name: "Đăng nhập" }).click();
    const dialog = page.getByRole("dialog");
    await page.getByRole("button", { name: "Thêm nhà cung cấp" }).click();
    await dialog.getByLabel("Tên nhà cung cấp").fill(`NCC ${sku}`);
    await dialog.getByRole("button", { name: "Lưu" }).click();
    await expect(dialog).toBeHidden();

    await openFromAdminMenu(page, "Phiếu kho");
    await page.getByRole("link", { name: "Lập phiếu nhập" }).click();
    await page.getByLabel("Nhà cung cấp").selectOption(`NCC ${sku}`);
    await addLine(page, sku);
    await page.getByLabel("Số lượng").fill("10");
    await page.getByLabel("Giá nhập").fill("700.000");
    await page.getByRole("button", { name: "Lưu phiếu" }).click();
    await expect(page.getByText("Chờ duyệt")).toBeVisible();
    await approve(page);
    await expect(page.getByText("Đã duyệt", { exact: true })).toBeVisible();

    await page.goto("/admin/phieu-kho/moi?type=ISSUE");
    await page.getByLabel("Lý do xuất").fill("Hàng trưng bày");
    await addLine(page, sku);
    await page.getByLabel("Số lượng").fill("2");
    await page.getByLabel("Serial").fill("sn-1");
    await page.getByRole("button", { name: "Lưu phiếu" }).click();
    await approve(page);
    await expect(dialog.getByRole("alert")).toContainText("cần đủ 2 serial, hiện có 1");
    await page.keyboard.press("Escape");
    await page.getByRole("button", { name: "Sửa phiếu" }).click();
    await page.getByLabel("Serial").fill("sn-1\nsn-2");
    await page.getByRole("button", { name: "Lưu phiếu" }).click();
    await approve(page);
    await expect(page.getByText("Đã duyệt", { exact: true })).toBeVisible();

    await page.goto("/admin/phieu-kho/moi?type=STOCKTAKE");
    await addLine(page, sku);
    await expect(page.getByLabel("Số đếm được")).toHaveValue("8");
    await page.getByLabel("Số đếm được").fill("7");
    await page.getByRole("button", { name: "Lưu phiếu" }).click();
    await expect(page.getByText("Hãy nhập lý do chênh lệch")).toBeVisible();
    await page.getByLabel("Lý do chênh lệch").fill("Mất 1 cái");
    await page.getByRole("button", { name: "Lưu phiếu" }).click();
    await approve(page);
    await expect(page.getByText("Đã duyệt", { exact: true })).toBeVisible();

    await page.goto(`/admin/kho?q=${sku}`);
    await expect(page.getByRole("row").filter({ hasText: sku })).toContainText("707");
    await page.getByRole("button", { name: `Báo khi ${sku} còn 0` }).click();
    await dialog.getByLabel("Báo khi còn").fill("7");
    await dialog.getByRole("button", { name: "Lưu" }).click();
    await expect(page.getByText("Sắp hết", { exact: true })).toBeVisible();
    const overflow = await page.evaluate(
      () => document.documentElement.scrollWidth - document.documentElement.clientWidth,
    );
    expect(overflow).toBe(0);

    await page.getByRole("link", { name: sku }).click();
    await expect(page.getByRole("listitem").filter({ hasText: sku })).toHaveCount(3);
    await expect(page.getByText("-1 (8 → 7)")).toBeVisible();
  },
);
