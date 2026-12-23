import { expect, test } from "@playwright/test";
import { openFromAdminMenu } from "./register";

test(
  "admin puts a product with two variants and a sale price on the site on a 360px screen",
  { tag: "@san-pham" },
  async ({ page }) => {
    const mark = Date.now();
    await page.setViewportSize({ width: 360, height: 740 });
    await page.goto("/admin/thuong-hieu");
    await page.getByLabel("Email").fill(process.env.ADMIN_EMAIL ?? "");
    await page.getByLabel("Mật khẩu").fill(process.env.ADMIN_PASSWORD ?? "");
    await page.getByRole("button", { name: "Đăng nhập" }).click();
    const dialog = page.getByRole("dialog");
    await page.getByRole("button", { name: "Thêm thương hiệu" }).click();
    await dialog.getByLabel("Tên", { exact: true }).fill(`Hãng RAM ${mark}`);
    await dialog.getByRole("button", { name: "Lưu" }).click();
    await expect(dialog).toBeHidden();

    await openFromAdminMenu(page, "Sản phẩm");
    await page.getByRole("link", { name: "Thêm sản phẩm" }).click();
    await page.getByLabel("Tên sản phẩm").fill(`RAM thử ${mark}`);
    await page.getByLabel("Danh mục").selectOption("RAM");
    await page.getByLabel("Thương hiệu").selectOption(`Hãng RAM ${mark}`);
    await page.getByRole("button", { name: "Lưu sản phẩm" }).click();
    await expect(page.getByText("Chưa có biến thể nào")).toBeVisible();

    await page.getByRole("button", { name: "Thêm biến thể" }).click();
    await dialog.getByLabel("Mã SKU").fill(`ram-${mark}-16`);
    await dialog.getByLabel("Giá niêm yết").fill("2.000.000");
    await dialog.getByLabel("Giá khuyến mãi").fill("1.500.000");
    await dialog.getByLabel("Bắt đầu").fill("2020-01-01T00:00");
    await dialog.getByLabel("Kết thúc").fill("2120-01-01T00:00");
    await dialog.getByRole("button", { name: "Lưu biến thể" }).click();
    await expect(dialog.getByText("Hãy nhập Chuẩn RAM")).toBeVisible();
    await dialog.getByLabel("Chuẩn RAM").selectOption("DDR5");
    await dialog.getByLabel("Loại").selectOption("PC");
    await dialog.getByLabel("Tổng dung lượng").fill("16");
    await dialog.getByLabel("Số thanh trong bộ").fill("1");
    await dialog.getByLabel("Tốc độ").fill("5600");
    await dialog.getByRole("button", { name: "Lưu biến thể" }).click();
    await expect(dialog).toBeHidden();
    await expect(page.getByText("1.500.000đ", { exact: true })).toBeVisible();

    await page.getByRole("button", { name: "Thêm biến thể" }).click();
    await expect(dialog.getByLabel("Chuẩn RAM")).toHaveValue("DDR5");
    await dialog.getByLabel("Mã SKU").fill(`ram-${mark}-32`);
    await dialog.getByLabel("Tổng dung lượng").fill("32");
    await dialog.getByRole("button", { name: "Lưu biến thể" }).click();
    await expect(dialog).toBeHidden();
    await expect(page.getByText(`RAM-${mark}-32`)).toBeVisible();

    const upload = page.getByLabel("Tải ảnh lên");
    await upload.setInputFiles({
      name: "fake.jpg",
      mimeType: "image/jpeg",
      buffer: Buffer.from("not an image"),
    });
    await expect(page.getByText("fake.jpg: Tệp này không phải ảnh JPEG hoặc PNG")).toBeVisible();
    const photo = { mimeType: "image/png", buffer: await page.screenshot() };
    await upload.setInputFiles([
      { name: "a.png", ...photo },
      { name: "b.png", ...photo },
    ]);
    await expect(page.getByText("Đang tải ảnh lên…")).toBeHidden({ timeout: 20_000 });
    const second = page.getByRole("img", { name: `Ảnh 2 của RAM thử ${mark}` });
    await expect(second).toBeVisible();
    await expect(second).toHaveJSProperty("naturalHeight", 400);
    const source = await second.getAttribute("src");
    await page.getByRole("button", { name: "Đưa ảnh 2 lên trước" }).click();
    const first = page.getByRole("img", { name: `Ảnh 1 của RAM thử ${mark}` });
    await expect(first).toHaveAttribute("src", source!);
    await page.getByRole("button", { name: "Xóa ảnh 2" }).click();
    await dialog.getByRole("button", { name: "Đồng ý xóa" }).click();
    await expect(second).toHaveCount(0);

    await page.getByLabel("Hiện trên website").check();
    const published = page.waitForResponse((response) => response.request().method() === "PUT");
    await page.getByRole("button", { name: "Lưu sản phẩm" }).click();
    expect((await published).status()).toBe(200);
    const overflow = await page.evaluate(
      () => document.documentElement.scrollWidth - document.documentElement.clientWidth,
    );
    expect(overflow).toBe(0);

    await page.goto(`/admin/san-pham?q=ram-${mark}-32&active=true`);
    const row = page.getByRole("row").filter({ hasText: `RAM thử ${mark}` });
    await expect(row).toContainText("1.500.000đ");
  },
);
