import { expect, type Page, test } from "@playwright/test";
import { loginStaff, openFromAdminMenu } from "./register";

const SHOP = [
  "/",
  "/linh-kien",
  "/pc",
  "/build-pc",
  "/goi-y-cau-hinh",
  "/khuyen-mai",
  "/tin-tuc",
  "/lien-he",
  "/gio-hang",
  "/dang-nhap",
  "/dang-ky",
  "/quen-mat-khau",
  "/tim-kiem?q=khong-co-hang-nay",
  "/khong-co-trang-nay",
];
const ADMIN = ["/admin", "/admin/san-pham", "/admin/kho", "/admin/khuyen-mai", "/admin/cau-hinh"];

const findProblems = (page: Page) =>
  page.evaluate(() => {
    const problems: string[] = [];
    const root = document.documentElement;
    if (root.scrollWidth > root.clientWidth) {
      problems.push("FIX: let the widest element wrap; the page scrolls sideways at 320px");
    }
    const levels = [...document.querySelectorAll("h1, h2, h3, h4")].map(({ tagName }) =>
      Number(tagName[1]),
    );
    if (levels.filter((level) => level === 1).length !== 1) {
      problems.push("FIX: give the page exactly one h1");
    }
    if (levels.some((level, index) => level > (levels[index - 1] ?? 0) + 1)) {
      problems.push(`FIX: do not skip a heading level: ${levels.join(" ")}`);
    }
    for (const target of document.querySelectorAll("main a, main button, header a, footer a")) {
      const { width, height } = target.getBoundingClientRect();
      const inText = getComputedStyle(target).display === "inline";
      if (!inText && width > 1 && (width < 24 || height < 24)) {
        problems.push(`FIX: make this at least 24px wide and high: ${target.textContent}`);
      }
    }
    return problems;
  });

async function check(page: Page, path: string) {
  await page.goto(path);
  await expect(page.getByRole("heading", { level: 1 })).toBeVisible();
  expect(await findProblems(page), path).toEqual([]);
}

test(
  "every shop page fits a 320px screen, has ordered headings and targets one can hit",
  { tag: "@chat-luong-giao-dien" },
  async ({ page }) => {
    await page.setViewportSize({ width: 320, height: 640 });
    for (const path of SHOP) {
      await check(page, path);
    }
    await page.goto("/linh-kien");
    await expect(
      page.getByLabel("Danh mục").getByRole("link", { name: "Linh kiện" }),
    ).toHaveAttribute("aria-current", "page");
  },
);

test(
  "admin pages pass the same checks and the menu folds on a small screen",
  { tag: "@chat-luong-giao-dien" },
  async ({ page }) => {
    await page.setViewportSize({ width: 320, height: 640 });
    await loginStaff(page, "/admin");
    await expect(page.getByRole("heading", { level: 1, name: "Tổng quan" })).toBeVisible();
    for (const path of ADMIN) {
      await check(page, path);
    }
    await expect(page.getByRole("link", { name: "Nhật ký" })).toBeHidden();
    await openFromAdminMenu(page, "Nhật ký");
    await expect(page.getByRole("heading", { level: 1, name: "Nhật ký" })).toBeVisible();
    await expect(page.getByRole("link", { name: "Phí giao hàng" })).toBeHidden();
  },
);
