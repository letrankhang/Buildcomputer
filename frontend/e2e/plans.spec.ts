import { expect, test } from "@playwright/test";
import { createCompletePc } from "./pc-parts";

const money = (text: string) => Number(text.replace(/\D/g, ""));

test(
  "a visitor compares builds made for a budget and opens one on a 360px screen",
  { tag: "@goi-y-cau-hinh" },
  async ({ page, request, baseURL }) => {
    await createCompletePc(request, baseURL, String(Date.now()));
    await page.setViewportSize({ width: 360, height: 740 });
    await page.goto("/goi-y-cau-hinh");
    await page.getByLabel("Ngân sách").fill("1.000");
    await page.getByRole("button", { name: "Tìm cấu hình" }).click();
    await expect(page.getByText("bộ rẻ nhất đang còn hàng là")).toBeVisible();

    await page.getByLabel("Ngân sách").fill("6.000.000");
    await page.getByLabel("RAM ít nhất").selectOption("32 GB");
    await page.getByLabel("Ổ SSD ít nhất").selectOption("1 TB");
    await page.getByRole("button", { name: "Tìm cấu hình" }).click();
    const plans = page.getByRole("list", { name: "Phương án" });
    const total = plans.getByText(/^[\d.]+đ$/).first();
    await expect(total).toBeVisible();
    expect(money(await total.innerText())).toBeLessThanOrEqual(6_000_000);
    const overflow = await page.evaluate(
      () => document.documentElement.scrollWidth - document.documentElement.clientWidth,
    );
    expect(overflow, "FIX: let the plan cards wrap at 360px").toBe(0);

    await plans.getByRole("link", { name: "Mở và chỉnh bộ này: Cân bằng" }).click();
    await expect(page.getByText("Cấu hình đủ phần và tương thích.")).toBeVisible();
  },
);
