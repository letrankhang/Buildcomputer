import { fireEvent, render, screen, waitFor } from "@testing-library/react";
import { useState } from "react";
import { expect, it } from "vitest";
import { Button } from "./button";
import { Dialog, DialogContent, DialogTrigger } from "./dialog";

it("opens, moves focus inside and closes with Escape, returning focus", async () => {
  render(
    <Dialog>
      <DialogTrigger asChild>
        <Button>Xóa</Button>
      </DialogTrigger>
      <DialogContent title="Xóa địa chỉ?" description="Không thể hoàn tác.">
        <Button>Đồng ý</Button>
      </DialogContent>
    </Dialog>,
  );
  const trigger = screen.getByRole("button", { name: "Xóa" });
  trigger.focus();
  fireEvent.click(trigger);

  const dialog = await screen.findByRole("dialog", { name: "Xóa địa chỉ?" });
  await waitFor(() => expect(dialog.contains(document.activeElement)).toBe(true));
  expect(screen.getByText("Không thể hoàn tác.")).toBeTruthy();
  expect(screen.getByRole("button", { name: "Đóng" })).toBeTruthy();

  fireEvent.keyDown(document.activeElement!, { key: "Escape" });
  await waitFor(() => expect(screen.queryByRole("dialog")).toBeNull());
  await waitFor(() => expect(document.activeElement).toBe(trigger));
});

function PlainButtonDialog() {
  const [open, setOpen] = useState(false);
  return (
    <>
      <button type="button" onClick={() => setOpen(true)}>
        Chọn CPU
      </button>
      <Dialog open={open} onOpenChange={setOpen}>
        <DialogContent title="CPU" description="Chọn một CPU" />
      </Dialog>
    </>
  );
}

it("gives the focus back to a button that is no dialog trigger", async () => {
  render(<PlainButtonDialog />);
  const button = screen.getByRole("button", { name: "Chọn CPU" });
  button.focus();
  fireEvent.click(button);
  fireEvent.keyDown(await screen.findByRole("dialog"), { key: "Escape" });
  await waitFor(() => expect(document.activeElement).toBe(button));
});
