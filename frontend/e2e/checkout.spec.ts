import { expect, test } from "@playwright/test";
import { adminApi } from "./admin-api";
import { register } from "./register";

test(
  "customer confirms a new price, orders by transfer and gets one order on a 360px screen",
  { tag: "@dat-hang" },
  async ({ page, request, browser, baseURL }) => {
    test.setTimeout(60_000);
    const mark = String(Date.now());
    const name = `Bàn phím ${mark}`;
    const api = await adminApi(request, baseURL);
    const { saved } = await api.createProduct({
      sku: `ORDER-${mark}`,
      name,
      brand: `Hãng đơn ${mark}`,
      category: "phu-kien",
      listPrice: 400_000,
      stock: 2,
      active: true,
    });

    const staffDevice = await browser.newContext();
    const staff = await staffDevice.newPage();
    await staff.goto("/admin/phi-giao-hang");
    await staff.getByLabel("Email").fill(process.env.ADMIN_EMAIL ?? "");
    await staff.getByLabel("Mật khẩu").fill(process.env.ADMIN_PASSWORD ?? "");
    await staff.getByRole("button", { name: "Đăng nhập" }).click();
    await staff.getByLabel("Hà Nội").fill("30.000");
    await staff.getByRole("button", { name: "Lưu bảng phí" }).click();
    await expect(staff.getByText("Đã lưu phí giao hàng")).toBeVisible();

    await page.setViewportSize({ width: 360, height: 740 });
    await register(page, `dat-hang-${mark}@example.com`);
    await page.goto(`/san-pham/${saved?.slug}`);
    await page.getByRole("button", { name: "Thêm vào giỏ" }).click();
    await page.getByRole("link", { name: "Giỏ hàng (1)" }).click();
    await page.getByRole("link", { name: "Đặt hàng" }).click();
    await expect(page).toHaveURL("/dat-hang");

    await page.getByRole("button", { name: "Thêm địa chỉ" }).click();
    const dialog = page.getByRole("dialog");
    await dialog.getByLabel("Người nhận").fill("Lê An");
    await dialog.getByLabel("Số điện thoại").fill("0912345678");
    await dialog.getByLabel("Tỉnh, thành phố").selectOption("Hà Nội");
    await dialog.getByLabel("Phường, xã").fill("Hoàn Kiếm");
    await dialog.getByLabel("Số nhà, tên đường").fill("1 Tràng Tiền");
    await dialog.getByRole("button", { name: "Lưu địa chỉ" }).click();
    const summary = page.getByRole("region", { name: "Đơn hàng" });
    await expect(summary).toContainText("430.000đ");

    await staff.goto(`/admin/san-pham/${saved?.id}`);
    await staff.getByRole("button", { name: `Sửa ORDER-${mark}` }).click();
    await staff.getByLabel("Giá niêm yết").fill("450.000");
    await staff.getByRole("dialog").getByRole("button", { name: "Lưu biến thể" }).click();
    await expect(staff.getByRole("dialog")).toBeHidden();
    await staffDevice.close();

    await page.getByLabel("Chuyển khoản ngân hàng").check();
    await page.getByLabel("Xuất hóa đơn").check();
    const order = page.getByRole("button", { name: "Đặt hàng" });
    await order.click();
    await expect(page.getByText("Mã số thuế gồm 10, 12 hoặc 13 số")).toBeVisible();
    await page.getByLabel("Tên công ty hoặc cá nhân").fill("Công ty A");
    await page.getByLabel("Mã số thuế").fill("0123456789");
    await page.getByLabel("Địa chỉ trên hóa đơn").fill("Hà Nội");
    await page.getByLabel("Email nhận hóa đơn").fill("ketoan@example.com");
    await order.click();
    await expect(page.getByText("vừa thay đổi")).toBeVisible();
    await expect(summary).toContainText("480.000đ");
    const overflow = await page.evaluate(
      () => document.documentElement.scrollWidth - document.documentElement.clientWidth,
    );
    expect(overflow).toBe(0);

    const sent: string[] = [];
    page.on("response", (response) => {
      if (response.request().method() === "POST" && response.url().endsWith("/api/v1/orders")) {
        sent.push(String(response.status()));
      }
    });
    await order.dblclick();
    await expect(page).toHaveURL(/\/don-hang\/DH[2-9A-Z]{8}$/);
    expect(sent).toEqual(["201"]);
    const code = page.url().slice(-10);
    await expect(page.getByRole("heading", { name: `Đơn hàng ${code}` })).toBeVisible();
    await expect(page.getByText("0123456789", { exact: true })).toBeVisible();
    await expect(page.getByText(code, { exact: true })).toBeVisible();
    await expect(page.getByRole("link", { name: "Giỏ hàng", exact: true })).toBeVisible();

    await page.reload();
    await expect(page.getByText("Công ty A, mã số thuế 0123456789")).toBeVisible();
    await page.goto("/dat-hang");
    await expect(page.getByText("Giỏ hàng đang trống")).toBeVisible();
  },
);
