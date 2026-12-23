import { expect, test } from "@playwright/test";

test(
  "the home page tells search engines what the shop sells and leads to every part",
  { tag: "@trang-chu" },
  async ({ page }) => {
    const problems: string[] = [];
    page.on("pageerror", (error) => problems.push(error.message));
    await page.setViewportSize({ width: 360, height: 740 });
    await page.goto("/");
    await expect(page).toHaveTitle(/PC, laptop, linh kiện/);
    await expect(page.locator('meta[name="description"]')).toHaveAttribute("content", /linh kiện/);
    await expect(page.locator('link[rel="canonical"]')).toHaveCount(1);
    const picture = await page.locator('meta[property="og:image"]').getAttribute("content");
    expect((await page.request.get(new URL(picture ?? "").pathname)).ok()).toBe(true);
    const data = await page.locator('script[type="application/ld+json"]').first().textContent();
    expect(JSON.stringify(JSON.parse(data ?? ""))).toContain("WebSite");
    await expect(page.getByRole("heading", { level: 1 })).toHaveCount(1);
    await expect(page.getByRole("navigation", { name: "Linh kiện" }).getByRole("link")).toHaveCount(
      8,
    );
    expect(
      await page.evaluate(
        () => document.documentElement.scrollWidth - document.documentElement.clientWidth,
      ),
    ).toBe(0);
    await page
      .getByRole("navigation", { name: "Linh kiện" })
      .getByRole("link", { name: "Card đồ họa" })
      .click();
    await expect(page.getByRole("heading", { level: 1, name: "Card đồ họa" })).toBeVisible();
    expect(problems).toEqual([]);
  },
);

test(
  "the shop keeps one typeface, one accent color and a machine in the first screen",
  { tag: "@trang-chu" },
  async ({ page }) => {
    await page.setViewportSize({ width: 1440, height: 900 });
    await page.goto("/");
    const seen = await page.evaluate(() => {
      const fonts = new Set<string>();
      const accents = new Set<string>();
      for (const element of document.querySelectorAll("body *:not(svg *)")) {
        const { fontFamily, backgroundColor } = getComputedStyle(element);
        fonts.add(fontFamily);
        const [red = 0, green = 0, blue = 0] = backgroundColor.match(/^rgb\((.*)\)$/)?.[1]
          ? backgroundColor.slice(4, -1).split(",").map(Number)
          : [];
        if (Math.max(red, green, blue) - Math.min(red, green, blue) > 12) {
          accents.add(backgroundColor);
        }
      }
      return { fonts: fonts.size, accents: accents.size };
    });
    expect(seen.fonts, "FIX: use --font-sans everywhere").toBe(1);
    expect(seen.accents, "FIX: --color-primary is the only accent").toBeLessThanOrEqual(1);
    await expect(page.locator(".stage")).toBeInViewport({ ratio: 0.5 });
    await page.mouse.wheel(0, 2_000);
    await expect(page.getByRole("banner")).toBeInViewport();
  },
);
