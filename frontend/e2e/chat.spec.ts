import { expect, type Page, test } from "@playwright/test";
import { loginStaff, openFromAdminMenu, register } from "./register";

const overflow = (page: Page) =>
  page.evaluate(() => document.documentElement.scrollWidth - document.documentElement.clientWidth);

async function send(page: Page, text: string) {
  await page.getByLabel("Nhập tin nhắn").fill(text);
  await page.keyboard.press("Enter");
}

test(
  "a customer and an employee chat, and no message is lost when the network drops",
  { tag: "@chat" },
  async ({ page, browser, baseURL }) => {
    test.setTimeout(90_000);
    const mark = Date.now();
    await page.setViewportSize({ width: 360, height: 740 });
    await register(page, `chat-${mark}@example.com`);
    const live = page
      .waitForEvent("websocket")
      .then((socket) => socket.waitForEvent("framereceived"));
    await page.getByRole("button", { name: "Chat" }).click();
    expect((await live).payload, "FIX: let nginx upgrade /api/v1/chat").toBe("changed");
    const shopLog = page.getByRole("log", { name: "Tin nhắn" });
    await send(page, `RAM này có hợp không ${mark}`);
    await expect(shopLog.getByText("Đang gửi…")).toBeHidden();
    expect(await overflow(page), "FIX: keep the chat box inside a 360px screen").toBe(0);

    const staff = await (await browser.newContext({ baseURL })).newPage();
    await staff.setViewportSize({ width: 360, height: 740 });
    await loginStaff(staff, "/admin");
    await openFromAdminMenu(staff, "Chat");
    await staff.getByRole("button", { name: new RegExp(`RAM này có hợp không ${mark}`) }).click();
    await send(staff, "Có, bạn nhé");
    await expect(staff.getByText("Bạn đang phụ trách")).toBeVisible();
    expect(await overflow(staff)).toBe(0);
    await expect(shopLog.getByText("Có, bạn nhé")).toBeVisible();

    await page.context().setOffline(true);
    await send(page, "Tin gửi lúc mất mạng");
    await expect(shopLog.getByText("Tin gửi lúc mất mạng")).toBeVisible();
    await send(staff, "Tin của cửa hàng lúc khách mất mạng");
    await expect(staff.getByText("Đang gửi…")).toBeHidden();
    await page.context().setOffline(false);

    await expect(shopLog.getByText("Tin của cửa hàng lúc khách mất mạng")).toBeVisible({
      timeout: 30_000,
    });
    await expect(staff.getByRole("log").getByText("Tin gửi lúc mất mạng")).toBeVisible({
      timeout: 30_000,
    });
    await expect(shopLog.getByText("Đang gửi…")).toBeHidden();
    await expect(shopLog.getByText("Tin gửi lúc mất mạng")).toHaveCount(1);

    await page.getByRole("button", { name: "Đóng chat" }).click();
    await send(staff, "Bạn cần gì thêm không");
    await expect(page.getByRole("button", { name: /1 tin mới/ })).toBeVisible();
    await page.reload();
    await page.getByRole("button", { name: "Chat" }).click();
    await expect(shopLog.getByText("Bạn cần gì thêm không")).toBeVisible();
    await staff.context().close();
  },
);
