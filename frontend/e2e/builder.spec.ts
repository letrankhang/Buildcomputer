import { expect, test } from "@playwright/test";
import { adminApi } from "./admin-api";

const board = (socket: string) => ({
  socket,
  chipset: "B650",
  supported_cpu_series: ["Ryzen 7000"],
  ddr: "DDR5",
  ram_slots: 4,
  max_ram_gb: 192,
  board_size: "ATX",
  m2_nvme_slots: 2,
  m2_sata_slots: 0,
  sata_ports: 4,
  pcie_x16_slots: 1,
});

test(
  "customer builds a PC, sees a wrong socket and replaces the board on a 360px screen",
  { tag: "@build-pc" },
  async ({ page, request, baseURL }) => {
    const mark = Date.now();
    const api = await adminApi(request, baseURL);
    const add = (category: string, name: string, specs: object) =>
      api.createProduct({
        sku: `${name.replace(" ", "-")}-${mark}`,
        name: `${name} ${mark}`,
        brand: `Hãng ${name} ${mark}`,
        category,
        specs,
        active: true,
        stock: 5,
      });
    await add("cpu", "Ryzen", {
      socket: "AM5",
      cpu_series: "Ryzen 7000",
      tdp_w: 125,
      has_igpu: true,
      includes_cooler: true,
    });
    await add("mainboard", "Bo AM5", board("AM5"));
    await add("mainboard", "Bo AM4", board("AM4"));

    await page.setViewportSize({ width: 360, height: 740 });
    await page.goto("/");
    await page.getByRole("link", { name: "Build PC" }).click();
    const choose = async (button: string, part: string) => {
      await page.getByRole("button", { name: button }).click();
      await page.getByLabel("Tìm theo tên").fill(String(mark));
      await page.getByRole("button", { name: `Chọn ${part} ${mark}` }).click();
    };
    await choose("Chọn Mainboard", "Bo AM4");
    await page.getByRole("button", { name: "Chọn CPU" }).click();
    await page.getByLabel("Tìm theo tên").fill(String(mark));
    await expect(page.getByText("Không có linh kiện nào phù hợp.")).toBeVisible();
    await page.getByLabel("Hiện cả linh kiện không tương thích").check();
    await page.getByRole("button", { name: `Chọn Ryzen ${mark}` }).click();

    const summary = page.getByRole("region", { name: "Tổng kết cấu hình" });
    await expect(summary.getByText("CPU dùng socket AM5, Mainboard dùng AM4")).toBeVisible();
    await expect(summary.getByText("2.000.000đ")).toBeVisible();
    await expect(summary.getByText("khoảng 185W, nên chọn nguồn từ 250W")).toBeVisible();
    await choose("Xem Mainboard thay thế", "Bo AM5");
    await expect(summary.getByText("Không tương thích")).toBeHidden();
    await expect(summary.getByText("Còn thiếu: RAM, Ổ cứng, Nguồn, Vỏ máy.")).toBeVisible();

    await page.reload();
    await expect(page.getByRole("link", { name: `Bo AM5 ${mark}` })).toBeVisible();
    const overflow = await page.evaluate(
      () => document.documentElement.scrollWidth - document.documentElement.clientWidth,
    );
    expect(overflow).toBe(0);
  },
);
