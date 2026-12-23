import { expect, type Page, test } from "@playwright/test";
import { PROVINCES } from "../src/lib/provinces";
import { adminApi } from "./admin-api";
import { addAddress, loginStaff, register } from "./register";

const overflow = (page: Page) =>
  page.evaluate(() => document.documentElement.scrollWidth - document.documentElement.clientWidth);

test(
  "a customer compares products, saves one and reviews it after the order on a 360px screen",
  { tag: "@danh-gia" },
  async ({ page, request, browser, baseURL }) => {
    test.setTimeout(90_000);
    const mark = String(Date.now());
    const api = await adminApi(request, baseURL);
    await api.deliverEverywhereButCaoBang(Object.keys(PROVINCES));
    const product = (sku: string, name: string, listPrice: number, salePrice?: number) =>
      api.createProduct({
        sku: `${sku}-${mark}`,
        name: `${name} ${mark}`,
        brand: `Hãng ${name} ${mark}`,
        category: "phu-kien",
        listPrice,
        salePrice,
        stock: 3,
        active: true,
      });
    const { saved: first, variantId } = await product("TAI-NGHE", "Tai nghe", 500_000);
    const { saved: second } = await product("LOA", "Loa", 900_000, 800_000);

    await page.setViewportSize({ width: 360, height: 740 });
    await register(page, `danh-gia-${mark}@example.com`);
    await page.goto(`/san-pham/${second?.slug}`);
    await expect(page.getByText("Chưa có đánh giá.")).toBeVisible();
    await page.getByRole("button", { name: "Thêm vào so sánh" }).click();
    await page.getByRole("link", { name: "Phụ kiện" }).first().click();
    await page.getByRole("link", { name: `Tai nghe ${mark}` }).click();
    await page.getByRole("button", { name: "Thêm vào so sánh" }).click();
    await page.getByRole("button", { name: "Thêm vào yêu thích" }).click();
    await expect(page.getByRole("button", { name: "Bỏ yêu thích" })).toBeVisible();
    await page.getByRole("link", { name: "So sánh (2)" }).click();
    const brands = page.getByRole("row", { name: /Thương hiệu/ });
    await expect(brands).toContainText("Khác nhau");
    await expect(brands).toContainText(`Hãng Loa ${mark}`);
    await expect(page.getByRole("row", { name: /Bảo hành/ })).not.toContainText("Khác nhau");
    expect(await overflow(page), "FIX: keep the compare table inside its scroll box").toBe(0);

    await page.goto("/yeu-thich");
    await page.getByRole("link", { name: `Tai nghe ${mark}` }).click();
    await page.getByRole("button", { name: "Thêm vào giỏ" }).click();
    await page.getByRole("link", { name: "Giỏ hàng (1)" }).click();
    await page.getByRole("link", { name: "Đặt hàng" }).click();
    await addAddress(page);
    await page.getByRole("button", { name: "Đặt hàng" }).click();
    await expect(page.getByRole("heading", { name: /Đơn hàng DH/ })).toBeVisible();
    await expect(page.getByRole("heading", { name: "Đánh giá sản phẩm đã mua" })).toBeHidden();
    await api.completeOrder(page.url().split("/").at(-1) ?? "", { [variantId]: [`SN-${mark}`] });

    await page.reload();
    const form = page.getByRole("form", { name: `Đánh giá Tai nghe ${mark}` });
    await form.getByRole("button", { name: "Gửi đánh giá" }).click();
    await expect(form.getByText("Hãy chọn điểm")).toBeVisible();
    await form.getByRole("radio", { name: "4" }).check();
    await form.getByLabel("Nhận xét").fill(`Âm thanh tốt ${mark}`);
    expect(await overflow(page)).toBe(0);
    await form.getByRole("button", { name: "Gửi đánh giá" }).click();
    await expect(form).toBeHidden();

    const staffDevice = await browser.newContext({ viewport: { width: 360, height: 740 } });
    const staff = await staffDevice.newPage();
    await loginStaff(staff, "/admin/danh-gia");
    const review = staff.getByRole("listitem").filter({ hasText: `Âm thanh tốt ${mark}` });
    await review.getByRole("button", { name: "Trả lời" }).click();
    await staff.getByRole("dialog").getByLabel("Nội dung trả lời").fill("Cảm ơn bạn");
    await staff.getByRole("dialog").getByRole("button", { name: "Gửi trả lời" }).click();
    await expect(review).toContainText("Đã trả lời: Cảm ơn bạn");
    await review.getByRole("button", { name: "Duyệt" }).click();
    await expect(review).toBeHidden();
    await staffDevice.close();

    await expect(async () => {
      await page.goto(`/san-pham/${first?.slug}`);
      await expect(page.getByText("4,0/5, 1 đánh giá")).toBeVisible({ timeout: 2_000 });
    }).toPass({ timeout: 20_000 });
    await expect(page.getByText(`Âm thanh tốt ${mark}`)).toBeVisible();
    await expect(page.getByText("K. Thử")).toBeVisible();
    const data = await page.locator('script[type="application/ld+json"]').allTextContents();
    const jsonLd = data.map((text) => JSON.parse(text)).find((each) => each.offers);
    expect(jsonLd.aggregateRating).toMatchObject({ ratingValue: 4, reviewCount: 1 });
  },
);
