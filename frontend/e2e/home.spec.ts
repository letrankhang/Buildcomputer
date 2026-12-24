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
  "every page keeps to one typeface, the named colors, the named corners and flat surfaces",
  { tag: "@trang-chu" },
  async ({ page }) => {
    await page.setViewportSize({ width: 1440, height: 900 });
    for (const path of ["/", "/linh-kien", "/build-pc", "/dang-nhap"]) {
      await page.goto(path);
      const seen = await page.evaluate(() => {
        const rules = (list: CSSRuleList): CSSRule[] =>
          [...list].flatMap((rule) =>
            "cssRules" in rule ? [rule, ...rules(rule.cssRules as CSSRuleList)] : [rule],
          );
        const names = [...document.styleSheets]
          .flatMap((sheet) => rules(sheet.cssRules))
          .flatMap((rule) => (rule instanceof CSSStyleRule ? [...rule.style] : []))
          .filter((name) => name.startsWith("--color-"));
        const probe = document.body.appendChild(document.createElement("i"));
        const tokens = new Set(
          names.map((name) => {
            probe.style.backgroundColor = `var(${name})`;
            return getComputedStyle(probe).backgroundColor;
          }),
        );
        probe.remove();
        const fonts = new Set<string>();
        const strange = new Set<string>();
        const round = new Set<string>();
        const raised = new Set<string>();
        for (const element of document.querySelectorAll("body *:not(svg *)")) {
          const style = getComputedStyle(element);
          fonts.add(style.fontFamily);
          if (style.backgroundColor.startsWith("rgb(") && !tokens.has(style.backgroundColor)) {
            strange.add(`${style.backgroundColor} on ${element.className}`);
          }
          const corner = parseFloat(style.borderTopLeftRadius);
          if (![0, 10, 20, 28].includes(corner) && corner < 999) {
            round.add(`${corner}px on ${element.className}`);
          }
          if (/gradient/.test(style.backgroundImage) || /[1-9]\d*px/.test(style.boxShadow)) {
            raised.add(String(element.className));
          }
        }
        return { fonts: [...fonts], strange: [...strange], round: [...round], raised: [...raised] };
      });
      expect(
        seen.fonts.length,
        `FIX: on ${path} use only --font-sans, found ${seen.fonts.join(" | ")}`,
      ).toBe(1);
      expect(seen.strange, `FIX: on ${path} use a --color-* name from globals.css`).toEqual([]);
      expect(
        seen.round,
        `FIX: on ${path} use rounded-control, rounded-float, rounded-panel or rounded-full`,
      ).toEqual([]);
      expect(seen.raised, `FIX: on ${path} remove the shadow or gradient`).toEqual([]);
    }
  },
);

test(
  "the first screen shows the machine, the way to every part and the shop's mark",
  { tag: "@trang-chu" },
  async ({ page }) => {
    await page.setViewportSize({ width: 1440, height: 900 });
    await page.goto("/");
    await expect(page.locator(".stage")).toBeInViewport({ ratio: 0.9 });
    const parts = page.getByRole("navigation", { name: "Linh kiện" }).getByRole("link");
    for (const link of await parts.all()) {
      await expect(link).toBeInViewport({ ratio: 1 });
    }
    await parts.first().hover();
    await expect(page.locator('.stage [data-part="GPU"]')).toHaveCSS("opacity", "0.25");
    await expect(page.locator('.stage [data-part="CPU"]')).toHaveCSS("opacity", "1");
    for (const icon of await page.locator('link[rel="icon"], link[rel="apple-touch-icon"]').all()) {
      const address = new URL((await icon.getAttribute("href")) ?? "", page.url());
      expect((await page.request.get(address.pathname + address.search)).ok()).toBe(true);
    }
    await page.mouse.wheel(0, 2_000);
    await expect(page.getByRole("banner")).toBeInViewport();
  },
);
