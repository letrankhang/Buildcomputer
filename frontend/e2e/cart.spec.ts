import { expect, test } from "@playwright/test";
import { adminApi } from "./admin-api";
import { register } from "./register";

test(
  "admin sets the fees and a guest keeps the cart through sign-up on a 360px screen",
  { tag: "@gio-hang" },
  async ({ page, request, browser, baseURL }) => {
    test.setTimeout(60_000);
    const mark = String(Date.now());
    const name = `Chuột ${mark}`;
    const api = await adminApi(request, baseURL);
    const { saved } = await api.createProduct({
      sku: `CART-${mark}`,
      name,
      brand: `Hãng giỏ ${mark}`,
      category: "phu-kien",
      listPrice: 250_000,
      stock: 3,
      active: true,
    });

    const staffDevice = await browser.newContext({ viewport: { width: 360, height: 740 } });
    const staff = await staffDevice.newPage();
    await staff.goto("/admin/phi-giao-hang");
    await staff.getByLabel("Email").fill(process.env.ADMIN_EMAIL ?? "");
    await staff.getByLabel("Mật khẩu").fill(process.env.ADMIN_PASSWORD ?? "");
    await staff.getByRole("button", { name: "Đăng nhập" }).click();
    await staff.getByLabel("Mức phí chung").fill("30.000");
    await staff.getByRole("button", { name: "Điền vào các ô trống" }).click();
    await staff.getByLabel("Cao Bằng").fill("");
    await staff.getByRole("button", { name: "Lưu bảng phí" }).click();
    await expect(staff.getByText("Đã lưu phí giao hàng")).toBeVisible();
    await staffDevice.close();

    await page.setViewportSize({ width: 360, height: 740 });
    await page.goto(`/san-pham/${saved?.slug}`);
    await page.getByRole("button", { name: "Thêm vào giỏ" }).click();
    await page.getByRole("link", { name: "Giỏ hàng (1)" }).click();
    await expect(page).toHaveURL("/gio-hang");
    await page.reload();
    const more = page.getByRole("button", { name: `Thêm một ${name}` });
    const quantity = page.getByLabel(`Số lượng ${name}`);
    await more.click();
    await expect(quantity).toHaveText("2");
    await more.click();
    await expect(quantity).toHaveText("3");
    await more.click();
    await expect(page.getByText("Chỉ còn 3 sản phẩm")).toBeVisible();
    await expect(quantity).toHaveText("3");

    await page.getByLabel("Xem phí giao tới").selectOption("Cao Bằng");
    await expect(page.getByText("Cửa hàng chưa giao tới tỉnh thành này")).toBeVisible();
    await page.getByLabel("Xem phí giao tới").selectOption("Hà Nội");
    await expect(page.getByLabel("Tạm tính")).toContainText("780.000đ");
    const overflow = await page.evaluate(
      () => document.documentElement.scrollWidth - document.documentElement.clientWidth,
    );
    expect(overflow).toBe(0);

    await register(page, `gio-hang-${mark}@example.com`);
    await page.getByRole("link", { name: "Giỏ hàng (3)" }).click();
    await expect(quantity).toHaveText("3");
    await page.getByRole("button", { name: "Đăng xuất" }).click();
    await expect(page.getByText("Giỏ hàng đang trống")).toBeVisible();
    await expect(page.getByRole("link", { name: "Giỏ hàng", exact: true })).toBeVisible();
  },
);
