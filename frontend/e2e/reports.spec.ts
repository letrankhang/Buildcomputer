import { readFileSync } from "node:fs";
import { expect, test } from "@playwright/test";
import { PROVINCES } from "../src/lib/provinces";
import { adminApi } from "./admin-api";
import { addAddress, loginStaff, register } from "./register";

test(
  "a completed order shows in the business report and its files on a 360px screen",
  { tag: "@bao-cao-kinh-doanh" },
  async ({ page, request, browser, baseURL }) => {
    test.setTimeout(90_000);
    const mark = String(Date.now());
    const api = await adminApi(request, baseURL);
    await api.deliverEverywhereButCaoBang(Object.keys(PROVINCES));
    const { saved, variantId } = await api.createProduct({
      sku: `BAO-CAO-${mark}`,
      name: `Chuột ${mark}`,
      brand: `Hãng ${mark}`,
      category: "phu-kien",
      listPrice: 90_000_000,
      stock: 1,
      active: true,
    });
    await register(page, `bao-cao-${mark}@example.com`);
    await page.goto(`/san-pham/${saved?.slug}`);
    await page.getByRole("button", { name: "Thêm vào giỏ" }).click();
    await page.getByRole("link", { name: "Giỏ hàng (1)" }).click();
    await page.getByRole("link", { name: "Đặt hàng" }).click();
    await addAddress(page);
    await page.getByRole("button", { name: "Đặt hàng" }).click();
    await expect(page.getByRole("heading", { name: /Đơn hàng DH/ })).toBeVisible();
    await api.completeOrder(page.url().split("/").at(-1) ?? "", {
      [variantId]: [`BC-${mark}`],
    });

    const staffDevice = await browser.newContext({ viewport: { width: 360, height: 740 } });
    const staff = await staffDevice.newPage();
    await loginStaff(staff, "/admin/bao-cao");
    await expect(staff.getByRole("row", { name: new RegExp(`BAO-CAO-${mark}`) })).toContainText(
      "90.000.000đ",
    );
    await expect(staff.getByRole("row", { name: new RegExp(`bao-cao-${mark}@`) })).toBeVisible();
    expect(
      await staff.evaluate(
        () => document.documentElement.scrollWidth - document.documentElement.clientWidth,
      ),
    ).toBe(0);
    for (const [label, start] of [
      ["Tải Excel", "PK"],
      ["Tải PDF", "%PDF"],
    ] as const) {
      const download = staff.waitForEvent("download");
      await staff.getByRole("button", { name: label }).click();
      const file = readFileSync(await (await download).path());
      expect(file.subarray(0, start.length).toString("latin1")).toBe(start);
    }
    await staff.getByLabel("Từ ngày").fill("2020-01-01");
    await staff.getByLabel("Đến ngày").fill("2020-01-31");
    await staff.getByRole("button", { name: "Xem báo cáo" }).click();
    await expect(staff.getByText("Chưa bán được sản phẩm nào trong khoảng này.")).toBeVisible();
    await staffDevice.close();
  },
);
