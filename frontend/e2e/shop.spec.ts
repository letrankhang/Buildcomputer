import { expect, type Page, test } from "@playwright/test";
import { adminApi } from "./admin-api";

const RAM = { ddr: "DDR5", form: "PC", capacity_gb: 32, modules: 2, speed_mhz: 6000 };

async function overflow(page: Page) {
  return page.evaluate(
    () => document.documentElement.scrollWidth - document.documentElement.clientWidth,
  );
}

test(
  "a customer finds a product by filter and search on a 360px screen, and search engines read it",
  { tag: "@cua-hang" },
  async ({ page, request, browser, baseURL }) => {
    const mark = String(Date.now());
    const name = `Bộ nhớ Đỏ ${mark}`;
    await page.setContent('<div style="width:900px;height:900px;background:teal">RAM</div>');
    const picture = await page.screenshot();
    const api = await adminApi(request, baseURL);
    const { change, saved } = await api.createProduct({
      sku: `SHOP-${mark}`,
      name,
      brand: `Hãng ${mark}`,
      category: "ram",
      specs: RAM,
      listPrice: 2_345_000,
      description: "Chạy êm </script> & bền",
      active: true,
      picture,
    });
    const address = `/san-pham/${saved?.slug}`;

    await page.setViewportSize({ width: 360, height: 740 });
    await expect(async () => {
      await page.goto("/");
      await expect(page.getByRole("main").getByRole("link", { name })).toBeVisible({
        timeout: 500,
      });
    }).toPass({ timeout: 15_000 });
    await page.getByLabel("Danh mục").getByRole("link", { name: "Linh kiện" }).click();
    await page.getByRole("main").getByRole("link", { name: "RAM", exact: true }).click();
    await expect(page.getByRole("heading", { level: 1, name: "RAM" })).toBeVisible();
    await page.getByText("Lọc và sắp xếp").click();
    await page.getByLabel(`Hãng ${mark} (1)`).check();
    await page.getByLabel(/^32 GB/).check();
    await page.getByLabel("Từ", { exact: true }).fill("2.000.000");
    await page.getByRole("button", { name: "Xem kết quả" }).click();
    await expect(page.getByText("1 sản phẩm", { exact: true })).toBeVisible();
    await expect(page.locator('link[rel="canonical"]')).toHaveAttribute("href", /\/ram$/);
    expect(await overflow(page)).toBe(0);

    const search = page.getByRole("searchbox", { name: "Tìm sản phẩm" });
    await search.fill(`bo nho do ${mark}`);
    const hint = page.getByRole("list", { name: "Gợi ý" }).getByRole("link");
    await expect(hint).toHaveCount(1);
    await page.keyboard.press("Escape");
    await expect(hint).toHaveCount(0);
    await search.press("Enter");
    await expect(page).toHaveURL(/\/tim-kiem\?q=/);
    await page.getByRole("main").getByRole("link", { name }).click();
    await expect(page).toHaveURL(address);
    await expect(page.getByText("Hết hàng")).toBeVisible();
    expect(await overflow(page)).toBe(0);

    const plain = await browser.newContext({ javaScriptEnabled: false });
    const reader = await plain.newPage();
    await reader.goto(address);
    await expect(reader.getByRole("heading", { level: 1, name })).toBeVisible();
    await expect(reader.getByText("2.345.000đ")).toBeVisible();
    await expect(reader.getByText("Chạy êm </script> & bền")).toBeVisible();
    await expect(reader.getByText("6000 MHz")).toBeVisible();
    const data = await reader.locator('script[type="application/ld+json"]').allTextContents();
    expect(data.map((text) => JSON.parse(text))).toContainEqual(
      expect.objectContaining({
        name,
        description: "Chạy êm </script> & bền",
        offers: [expect.objectContaining({ price: 2_345_000, priceCurrency: "VND" })],
      }),
    );
    await plain.close();
    expect(await (await request.get("/sitemap.xml")).text()).toContain(address);

    const slug = `ten-moi-${mark}`;
    await change({ active: true, slug, name: `Tên Mới ${mark}` });
    const open = (path: string) => request.get(path, { maxRedirects: 0 });
    await expect.poll(async () => (await open(address)).status(), { timeout: 15_000 }).toBe(308);
    expect((await open(address)).headers().location).toContain(`/san-pham/${slug}`);
    await change({ active: false, slug });
    await expect
      .poll(async () => (await open(`/san-pham/${slug}`)).status(), { timeout: 15_000 })
      .toBe(404);
  },
);

test(
  "the main content shows within 2.5 seconds on a slow 4G line",
  { tag: "@cua-hang" },
  async ({ page, request, baseURL }) => {
    const mark = `lcp-${Date.now()}`;
    await page.setContent('<div style="width:1200px;height:1200px;background:teal">RAM</div>');
    const picture = await page.screenshot({ fullPage: true });
    const api = await adminApi(request, baseURL);
    const { saved } = await api.createProduct({
      sku: mark,
      name: `Bộ nhớ ${mark}`,
      brand: `Hãng ${mark}`,
      category: "ram",
      specs: RAM,
      active: true,
      picture,
    });
    const session = await page.context().newCDPSession(page);
    await session.send("Network.enable");
    await session.send("Network.emulateNetworkConditions", {
      offline: false,
      latency: 150,
      downloadThroughput: (1.6 * 1024 * 1024) / 8,
      uploadThroughput: (750 * 1024) / 8,
    });
    await page.setViewportSize({ width: 390, height: 844 });
    for (const path of ["/", "/ram", `/san-pham/${saved?.slug}`]) {
      await page.goto(path, { waitUntil: "networkidle" });
      const time = await page.evaluate(
        () =>
          new Promise<number>((resolve) => {
            new PerformanceObserver((list) =>
              resolve(list.getEntries().at(-1)?.startTime ?? 0),
            ).observe({ type: "largest-contentful-paint", buffered: true });
          }),
      );
      expect(time, path).toBeGreaterThan(0);
      expect(time, path).toBeLessThanOrEqual(2500);
      test.info().annotations.push({ type: "LCP", description: `${path}: ${Math.round(time)} ms` });
    }
  },
);
