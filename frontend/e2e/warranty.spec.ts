import { expect, type Page, test } from "@playwright/test";
import { PROVINCES } from "../src/lib/provinces";
import { adminApi } from "./admin-api";
import { addAddress, loginStaff, register } from "./register";

const overflow = (page: Page) =>
  page.evaluate(() => document.documentElement.scrollWidth - document.documentElement.clientWidth);

async function agree(page: Page, name: string) {
  await page.getByRole("dialog").getByRole("button", { name }).click();
  await expect(page.getByRole("dialog")).toBeHidden();
}

test(
  "a product is replaced under warranty, then returned for money on a 360px screen",
  { tag: "@bao-hanh" },
  async ({ page, request, browser, baseURL }) => {
    test.setTimeout(120_000);
    const mark = String(Date.now());
    const api = await adminApi(request, baseURL);
    await api.deliverEverywhereButCaoBang(Object.keys(PROVINCES));
    const { saved, variantId } = await api.createProduct({
      sku: `BAO-HANH-${mark}`,
      name: `Màn hình ${mark}`,
      brand: `Hãng ${mark}`,
      category: "phu-kien",
      listPrice: 3_000_000,
      stock: 3,
      active: true,
    });

    await page.setViewportSize({ width: 360, height: 740 });
    await register(page, `bao-hanh-${mark}@example.com`);
    await page.goto(`/san-pham/${saved?.slug}`);
    await page.getByRole("button", { name: "Thêm vào giỏ" }).click();
    await page.getByRole("link", { name: "Giỏ hàng (1)" }).click();
    await page.getByRole("link", { name: "Đặt hàng" }).click();
    await addAddress(page);
    await page.getByRole("button", { name: "Đặt hàng" }).click();
    await expect(page.getByRole("heading", { name: /Đơn hàng DH/ })).toBeVisible();
    const order = page.url();
    await api.completeOrder(order.split("/").at(-1) ?? "", { [variantId]: [`CU-${mark}`] });

    await page.reload();
    await page.getByRole("button", { name: `Yêu cầu cho CU-${mark}` }).click();
    const form = page.getByRole("dialog");
    await form.getByLabel("Yêu cầu", { exact: true }).selectOption("Bảo hành");
    await form.getByRole("button", { name: "Gửi yêu cầu" }).click();
    await expect(form.getByText("Hãy mô tả lỗi")).toBeVisible();
    await form.getByLabel("Mô tả lỗi").fill("Màn hình bị sọc");
    await form.getByLabel(/Ảnh chụp lỗi/).setInputFiles({
      name: "soc.png",
      mimeType: "image/png",
      buffer: await page.screenshot(),
    });
    await form.getByRole("button", { name: "Gửi yêu cầu" }).click();
    await expect(page.getByRole("heading", { name: /Bảo hành BH\d+/ })).toBeVisible();
    await expect(page.getByRole("img", { name: "Ảnh lỗi 1" })).toBeVisible();
    expect(await overflow(page)).toBe(0);

    const staffDevice = await browser.newContext({ viewport: { width: 360, height: 740 } });
    const staff = await staffDevice.newPage();
    async function openTicket(serial: string) {
      await staff.goto("/admin/bao-hanh");
      await staff.getByLabel("Serial, mã đơn hoặc số điện thoại").fill(serial);
      await staff.getByRole("button", { name: "Tìm" }).click();
      await staff.getByRole("link", { name: "Mở phiếu đang xử lý" }).click();
      await staff.getByRole("button", { name: "Nhận xử lý" }).click();
      await agree(staff, "Đồng ý nhận");
    }
    await loginStaff(staff, "/admin/bao-hanh");
    await expect(staff.getByRole("heading", { name: "Bảo hành, đổi trả" })).toBeVisible();
    await openTicket(`cu-${mark}`);
    await staff.getByRole("button", { name: "Ghi nhật ký sửa chữa" }).click();
    await staff.getByLabel("Nội dung").fill("Tấm nền hỏng");
    await agree(staff, "Lưu ghi chú");
    await staff.getByRole("button", { name: "Đổi sản phẩm mới" }).click();
    await staff.getByLabel("Serial sản phẩm mới").fill(`MOI-${mark}`);
    await agree(staff, "Đổi và hoàn tất");
    await expect(staff.getByText("Hoàn tất", { exact: true })).toBeVisible();

    await page.reload();
    await expect(page.getByText(`Đã đổi sản phẩm mới, serial MOI-${mark}`)).toBeVisible();
    await expect(page.getByText("Tấm nền hỏng")).toBeHidden();
    await page.goto(order);
    await page.getByRole("button", { name: `Yêu cầu cho MOI-${mark}` }).click();
    await form.getByLabel("Lý do đổi trả").selectOption("Giao sai hàng");
    await form.getByLabel("Mô tả lỗi").fill("Không đúng mẫu đã đặt");
    await form.getByRole("button", { name: "Gửi yêu cầu" }).click();
    await expect(page.getByRole("heading", { name: /Đổi trả DT\d+/ })).toBeVisible();

    await openTicket(`MOI-${mark}`);
    await expect(staff.getByText("Các phiếu trước của sản phẩm này")).toBeVisible();
    await staff.getByRole("button", { name: "Nhận hàng để hoàn tiền" }).click();
    await staff.getByLabel("Tình trạng hàng nhận về").selectOption("Còn tốt, đưa về tồn bán");
    await agree(staff, "Đồng ý nhận hàng");
    await staff.getByRole("button", { name: "Hoàn tiền" }).click();
    await expect(staff.getByLabel("Số tiền hoàn (đồng)")).toHaveValue("3.000.000");
    await agree(staff, "Yêu cầu hoàn tiền");
    expect(await overflow(staff)).toBe(0);
    await staff.getByRole("link", { name: /^DH/ }).click();
    await staff.getByRole("button", { name: "Duyệt hoàn tiền 3.000.000đ" }).click();
    await agree(staff, "Đã hoàn tiền");
    await expect(staff.getByText("Hoàn thành, đã hoàn một phần")).toBeVisible();
    await staffDevice.close();

    await page.reload();
    await expect(page.getByText("Hoàn tiền 3.000.000đ")).toBeVisible();
  },
);
