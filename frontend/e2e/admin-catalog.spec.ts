import { expect, test } from "@playwright/test";
import { openFromAdminMenu } from "./register";

test(
  "admin arranges the catalog and shares one list of sockets on a 360px screen",
  { tag: "@danh-muc" },
  async ({ page, request }) => {
    const mark = Date.now();
    await page.setViewportSize({ width: 360, height: 740 });
    await page.goto("/admin/danh-muc");
    await page.getByLabel("Email").fill(process.env.ADMIN_EMAIL ?? "");
    await page.getByLabel("Mật khẩu").fill(process.env.ADMIN_PASSWORD ?? "");
    await page.getByRole("button", { name: "Đăng nhập" }).click();

    const dialog = page.getByRole("dialog");
    await page.getByRole("button", { name: "Thêm danh mục" }).click();
    await dialog.getByLabel("Tên", { exact: true }).fill(`Bàn phím ${mark}`);
    await dialog.getByLabel("Thuộc danh mục").selectOption("Phụ kiện");
    await dialog.getByRole("button", { name: "Lưu" }).click();
    await expect(page.getByText(`/ban-phim-${mark}`)).toBeVisible();
    const tree = await (await request.get("/api/v1/categories")).text();
    expect(tree).toContain(`ban-phim-${mark}`);

    await page.getByRole("button", { name: `Xóa Bàn phím ${mark}` }).click();
    await dialog.getByRole("button", { name: "Đồng ý xóa" }).click();
    await expect(page.getByText(`/ban-phim-${mark}`)).toBeHidden();

    await page.getByRole("link", { name: "Thông số của CPU" }).click();
    await page.getByRole("button", { name: "Sửa Socket" }).click();
    const options = dialog.getByLabel("Các giá trị");
    const socket = `Socket ${mark}`;
    await options.fill(`${await options.inputValue()}\n${socket}`);
    await dialog.getByRole("button", { name: "Lưu" }).click();
    await expect(dialog).toBeHidden();
    await expect(page.getByRole("button", { name: "Xóa Socket" })).toHaveCount(0);
    await page.getByRole("link", { name: "Tất cả danh mục" }).click();
    await page.getByRole("link", { name: "Thông số của Mainboard" }).click();
    await expect(page.getByText(socket)).toBeVisible();
    const overflow = await page.evaluate(
      () => document.documentElement.scrollWidth - document.documentElement.clientWidth,
    );
    expect(overflow).toBe(0);

    await openFromAdminMenu(page, "Thương hiệu");
    await page.getByRole("button", { name: "Thêm thương hiệu" }).click();
    await dialog.getByLabel("Tên", { exact: true }).fill(`Hãng ${mark}`);
    await dialog.getByRole("button", { name: "Lưu" }).click();
    await expect(page.getByRole("listitem").filter({ hasText: `Hãng ${mark}` })).toBeVisible();
  },
);
