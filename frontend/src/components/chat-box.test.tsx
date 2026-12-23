import { fireEvent, render, screen } from "@testing-library/react";
import { expect, it, vi } from "vitest";
import { ChatBox } from "./chat-box";

const sent = {
  id: 1,
  clientKey: "a",
  fromShop: false,
  content: "Còn hàng không?",
  sentAt: "2027-01-04T02:00:00Z",
};

function show(props: Partial<React.ComponentProps<typeof ChatBox>> = {}) {
  const calls = { onWrite: vi.fn(), onSendAgain: vi.fn() };
  render(
    <ChatBox messages={[]} waiting={[]} fromShop={false} empty="Trống" {...calls} {...props} />,
  );
  return calls;
}

it("shows a message once when it has already reached the shop", () => {
  show({ messages: [sent], waiting: [{ clientKey: "a", content: sent.content }] });
  expect(screen.getAllByText(sent.content)).toHaveLength(1);
  expect(screen.queryByText("Đang gửi…")).toBeNull();
});

it("keeps a message that failed and sends the same one again", () => {
  const failed = { clientKey: "b", content: "Alo", error: "Không kết nối được" };
  const { onSendAgain } = show({ waiting: [failed] });
  expect(screen.getByText(/Chưa gửi được: Không kết nối được/)).toBeDefined();
  fireEvent.click(screen.getByRole("button", { name: "Gửi lại" }));
  expect(onSendAgain).toHaveBeenCalledWith(failed);
});

it("sends with Enter, but not while a word is being composed or for a new line", () => {
  const { onWrite } = show();
  const box = screen.getByLabelText("Nhập tin nhắn");
  fireEvent.keyDown(box, { key: "Enter" });
  fireEvent.change(box, { target: { value: " Xin chào " } });
  fireEvent.keyDown(box, { key: "Enter", isComposing: true });
  fireEvent.keyDown(box, { key: "Enter", shiftKey: true });
  expect(onWrite).not.toHaveBeenCalled();
  fireEvent.keyDown(box, { key: "Enter" });
  expect(onWrite).toHaveBeenCalledExactlyOnceWith("Xin chào");
});
