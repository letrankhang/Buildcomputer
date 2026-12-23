import { randomUUID } from "node:crypto";
import { expect, test } from "@playwright/test";
import { PROVINCES } from "../src/lib/provinces";
import { adminApi } from "./admin-api";
import { loginStaff, PASSWORD, register } from "./register";

test(
  "a carrier gives the tracking code, reports the journey, and can be replaced by hand",
  { tag: "@hanh-trinh" },
  async ({ page, request, browser, baseURL }) => {
    test.setTimeout(120_000);
    const mark = String(Date.now());
    const email = `van-don-${mark}@example.com`;
    const api = await adminApi(request, baseURL);
    await api.deliverEverywhereButCaoBang(Object.keys(PROVINCES));
    const { variantId } = await api.createProduct({
      sku: `VD-${mark}`,
      name: `Bàn phím ${mark}`,
      brand: `Hãng ${mark}`,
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

    async function order(phone: string): Promise<string> {
      const address = await request.post("/api/v1/me/addresses", {
        headers,
        data: {
          recipient: "Lê An",
          phone,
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
          lines: [{ variantId, quantity: 1 }],
          expectedTotal: 230_000,
        },
      });
      expect(placed.status(), await placed.text()).toBe(201);
      return (await placed.json()).code;
    }
    const delivered = await order("0912345678");
    const refused = await order("0900000000");

    const staff = await (
      await browser.newContext({ baseURL, viewport: { width: 360, height: 740 } })
    ).newPage();
    await loginStaff(staff, `/admin/don-hang/${delivered}`);

    async function ship(code: string) {
      await staff.goto(`/admin/don-hang/${code}`);
      await staff.getByRole("button", { name: "Xác nhận đơn" }).click();
      await staff.getByRole("dialog").getByRole("button", { name: "Đồng ý xác nhận" }).click();
      await staff.getByRole("button", { name: "Xuất kho và giao" }).click();
      const dialog = staff.getByRole("dialog");
      await dialog.getByLabel("Serial").fill(`sn-${code}`);
      await dialog.getByRole("button", { name: "Xác nhận giao" }).click();
      await expect(dialog).toBeHidden();
    }

    await expect(staff.getByRole("heading", { name: `Đơn ${delivered}` })).toBeVisible();
    await ship(delivered);
    const tracking = staff.getByText(/Hãng thử nghiệm, THU/);
    await expect(tracking).toBeVisible({ timeout: 30_000 });
    const code = (await tracking.innerText()).split(", ").at(-1);
    for (const [status, place] of [
      ["PICKED_UP", "Kho Hà Nội"],
      ["DELIVERING", "Hoàn Kiếm"],
    ]) {
      const sent = await request.post(
        `/api/v1/fake-carrier/${code}?${new URLSearchParams({ status, place } as never)}`,
      );
      expect(sent.status()).toBe(204);
    }
    await page.goto(`/don-hang/${delivered}`);
    const steps = page
      .locator("section", { has: page.getByRole("heading", { name: "Hành trình giao hàng" }) })
      .getByRole("listitem");
    await expect(steps).toHaveCount(2);
    await expect(steps.first()).toContainText("Đang giao tới người nhận");

    await ship(refused);
    await expect(staff.getByText(/chưa tạo được vận đơn: Số điện thoại/)).toBeVisible({
      timeout: 30_000,
    });
    const overflow = await staff.evaluate(
      () => document.documentElement.scrollWidth - document.documentElement.clientWidth,
    );
    expect(overflow, "FIX: let the parcel panel wrap at 360px").toBe(0);
    await staff.getByLabel("Đơn vị vận chuyển").fill("GHN");
    await staff.getByRole("textbox", { name: "Mã vận đơn" }).fill(`GHN-${mark}`);
    await staff.getByRole("button", { name: "Lưu mã vận đơn" }).click();
    await expect(staff.getByText(`GHN, GHN-${mark}`)).toBeVisible();
    await expect(staff.getByText("Chưa có mã vận đơn")).toBeHidden();
    await staff.context().close();
  },
);
