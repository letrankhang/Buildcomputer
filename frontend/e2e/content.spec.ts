import { expect, type Page, test } from "@playwright/test";
import { latestMail, loginStaff, register } from "./register";

const overflow = (page: Page) =>
  page.evaluate(() => document.documentElement.scrollWidth - document.documentElement.clientWidth);

test(
  "a writer publishes an article and a banner without a developer",
  { tag: "@tin-tuc" },
  async ({ page }) => {
    const mark = String(Date.now());
    const picture = { mimeType: "image/png", buffer: await page.screenshot() };
    await page.setViewportSize({ width: 360, height: 740 });
    await loginStaff(page, "/admin/bai-viet");
    await page.getByRole("link", { name: "Viết bài mới" }).click();
    await page.getByLabel("Tiêu đề").fill(`Chọn nguồn máy tính ${mark}`);
    await page.getByLabel("Tóm tắt, hiện trong danh sách và trên Google").fill("Chọn đủ công suất");
    const content = page.getByRole("textbox", { name: "Nội dung" });
    await content.click();
    await page.getByRole("button", { name: "Mục lớn" }).click();
    await page.keyboard.type("Tính công suất");
    await page.keyboard.press("Enter");
    await page.keyboard.type("Xem công cụ");
    await page.keyboard.press("Shift+Home");
    await page.getByRole("button", { name: "Đường dẫn" }).click();
    await page.getByLabel("Địa chỉ").fill("javascript:alert(1)");
    await page.getByRole("button", { name: "Lưu đường dẫn" }).click();
    await expect(page.getByText("Đường dẫn bắt đầu bằng https:// hoặc /")).toBeVisible();
    await page.getByLabel("Địa chỉ").fill("/build-pc");
    await page.getByRole("button", { name: "Lưu đường dẫn" }).click();
    await page
      .getByLabel("Ảnh bìa (không bắt buộc)")
      .setInputFiles({ name: "bia.png", ...picture });
    await page.getByLabel("Đăng lên website").check();
    expect(await overflow(page)).toBe(0);
    await page.getByRole("button", { name: "Lưu bài viết" }).click();
    await expect(page.getByText(/Đã đăng, sửa lúc/).first()).toBeVisible();

    await page.goto("/admin/banner");
    await page.getByRole("button", { name: "Thêm banner" }).click();
    await page.getByLabel("Tên banner, đọc cho người không xem được ảnh").fill(`Banner ${mark}`);
    await page.getByLabel("Thứ tự").fill("0");
    await page.getByLabel("Ảnh", { exact: true }).setInputFiles({ name: "b.png", ...picture });
    await page.getByRole("button", { name: "Lưu banner" }).click();
    await expect(page.getByRole("heading", { name: `Banner ${mark}` })).toBeVisible();

    await expect(async () => {
      await page.goto("/");
      await expect(page.getByRole("img", { name: `Banner ${mark}` })).toBeVisible({
        timeout: 2_000,
      });
    }).toPass({ timeout: 40_000 });
    await page.getByRole("link", { name: `Chọn nguồn máy tính ${mark}` }).click();
    await expect(page.getByRole("heading", { name: "Tính công suất", level: 2 })).toBeVisible();
    await expect(page.getByRole("link", { name: "Xem công cụ" })).toHaveAttribute(
      "href",
      "/build-pc",
    );
    expect(await overflow(page)).toBe(0);
  },
);

test(
  "a customer writes to the shop and staff record the answer",
  { tag: "@lien-he" },
  async ({ page }) => {
    const mark = String(Date.now());
    await page.setViewportSize({ width: 360, height: 740 });
    await page.goto("/");
    await page.getByRole("link", { name: "Gửi câu hỏi cho cửa hàng" }).click();
    await page.getByLabel("Họ tên").fill(`Khách ${mark}`);
    await page.getByLabel("Nội dung").fill("Cửa hàng có lắp máy tại nhà không?");
    await page.getByRole("button", { name: "Gửi câu hỏi" }).click();
    await expect(page.getByText("Nhập email")).toBeVisible();
    await page.getByLabel("Email").fill(`khach-${mark}@example.com`);
    await page.getByRole("button", { name: "Gửi câu hỏi" }).click();
    await expect(page.getByText(/Đã gửi câu hỏi/)).toBeVisible();
    await loginStaff(page, "/admin/lien-he");
    const message = page.getByRole("listitem").filter({ hasText: `Khách ${mark}` });
    await message.getByRole("button", { name: "Đã xử lý" }).click();
    await page.getByLabel("Kết quả").fill("Đã trả lời qua email");
    await page.getByRole("button", { name: "Lưu kết quả" }).click();
    await expect(message).toBeHidden();
    await page.getByLabel("Xem liên hệ đã xử lý").check();
    await expect(message).toContainText("Đã trả lời qua email");
  },
);

test(
  "a promotion mail reaches a customer who agreed, who can stop it from the mail",
  { tag: "@email-khuyen-mai" },
  async ({ page, browser }) => {
    test.setTimeout(90_000);
    const mark = String(Date.now());
    const email = `nhan-tin-${mark}@example.com`;
    await page.setViewportSize({ width: 360, height: 740 });
    await register(page, email);
    await page.goto("/tai-khoan");
    const agree = page.getByLabel("Nhận email khuyến mãi");
    await expect(agree).not.toBeChecked();
    await agree.click();
    await expect(agree).toBeChecked();

    const staffDevice = await browser.newContext({ viewport: { width: 360, height: 740 } });
    const staff = await staffDevice.newPage();
    await loginStaff(staff, "/admin/email");
    await staff.getByRole("button", { name: "Soạn email" }).click();
    await staff.getByLabel("Tiêu đề email").fill(`Giảm giá ${mark}`);
    await staff.getByLabel("Nội dung email").fill("Giảm giá cuối tuần");
    await staff.getByRole("button", { name: "Lưu email" }).click();
    const campaign = staff.getByRole("listitem").filter({ hasText: `Giảm giá ${mark}` });
    await campaign.getByRole("button", { name: "Gửi cho khách" }).click();
    await staff.getByRole("button", { name: "Đồng ý gửi" }).click();
    await expect(campaign).toContainText("Đã gửi xong", { timeout: 40_000 });
    await staffDevice.close();

    const mail = await latestMail(email);
    expect(mail).toContain(`[QC] Giảm giá ${mark}`);
    const path = /\/huy-nhan-tin\?ma=[0-9a-f-]{36}/.exec(mail)?.[0] ?? "";
    const mailbox = await browser.newContext();
    const opened = await mailbox.newPage();
    await opened.goto(path);
    await opened.getByRole("button", { name: "Hủy nhận tin" }).click();
    await expect(opened.getByText(/Đã hủy/)).toBeVisible();
    await mailbox.close();
    await page.reload();
    await expect(agree).toBeEnabled();
    await expect(agree).not.toBeChecked();
  },
);
