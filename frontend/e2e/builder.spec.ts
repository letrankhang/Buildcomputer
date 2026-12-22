import { expect, test } from "@playwright/test";
import { createPart } from "./pc-parts";

test(
  "customer builds a PC, sees a wrong socket and replaces the board on a 360px screen",
  { tag: "@build-pc" },
  async ({ page, request, baseURL }) => {
    const mark = String(Date.now());
    await createPart(request, baseURL, "CPU", mark);
    await createPart(request, baseURL, "MAINBOARD", `AM5-${mark}`);
    await createPart(request, baseURL, "MAINBOARD", `AM4-${mark}`, { socket: "AM4" });

    await page.setViewportSize({ width: 360, height: 740 });
    await page.goto("/");
    await page.getByRole("link", { name: "Build PC" }).click();
    const choose = async (button: string, part: string) => {
      await page.getByRole("button", { name: button }).click();
      await page.getByLabel("Tìm theo tên").fill(mark);
      await page.getByRole("button", { name: `Chọn ${part}${mark}` }).click();
    };
    await choose("Chọn Mainboard", "MAINBOARD AM4-");
    await page.getByRole("button", { name: "Chọn CPU", exact: true }).click();
    await page.getByLabel("Tìm theo tên").fill(mark);
    await expect(page.getByText("Không có linh kiện nào phù hợp.")).toBeVisible();
    await page.getByLabel("Hiện cả linh kiện không tương thích").check();
    await page.getByRole("button", { name: `Chọn CPU ${mark}` }).click();

    const summary = page.getByRole("region", { name: "Tổng kết cấu hình" });
    await expect(summary.getByText("CPU dùng socket AM5, Mainboard dùng AM4")).toBeVisible();
    await expect(summary.getByText("2.000.000đ")).toBeVisible();
    await expect(summary.getByText("khoảng 185W, nên chọn nguồn từ 250W")).toBeVisible();
    await choose("Xem Mainboard thay thế", "MAINBOARD AM5-");
    await expect(summary.getByText("Không tương thích")).toBeHidden();
    await expect(summary.getByText("Còn thiếu: RAM, Ổ cứng, Nguồn, Vỏ máy.")).toBeVisible();

    await page.reload();
    await expect(page.getByRole("link", { name: `MAINBOARD AM5-${mark}` })).toBeVisible();
    const overflow = await page.evaluate(
      () => document.documentElement.scrollWidth - document.documentElement.clientWidth,
    );
    expect(overflow).toBe(0);
  },
);
