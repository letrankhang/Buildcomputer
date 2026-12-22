import { QueryClient, QueryClientProvider } from "@tanstack/react-query";
import { fireEvent, render, screen, waitFor } from "@testing-library/react";
import { expect, it, vi } from "vitest";
import { ApiError } from "@/lib/api-error";
import { ReasonAction } from "./reason-action";

it("asks for a reason, keeps a failure on screen and closes when it worked", async () => {
  const onConfirm = vi
    .fn()
    .mockRejectedValueOnce(
      new ApiError({ status: 409, code: "ORDER_STATUS", message: "Đơn đã được giao" }),
    )
    .mockResolvedValue(undefined);
  render(
    <QueryClientProvider client={new QueryClient()}>
      <ReasonAction
        trigger={{ children: "Hủy đơn" }}
        title="Hủy?"
        description="Không khôi phục được"
        confirm="Đồng ý"
        onConfirm={onConfirm}
      />
    </QueryClientProvider>,
  );
  fireEvent.click(screen.getByRole("button", { name: "Hủy đơn" }));
  fireEvent.click(screen.getByRole("button", { name: "Đồng ý" }));
  expect(screen.getByText("Hãy nhập lý do")).toBeDefined();
  expect(onConfirm).not.toHaveBeenCalled();

  fireEvent.change(screen.getByLabelText("Lý do"), { target: { value: " Đổi\ný " } });
  fireEvent.click(screen.getByRole("button", { name: "Đồng ý" }));
  await screen.findByText("Đơn đã được giao");
  expect(onConfirm.mock.calls[0]?.[0]).toBe("Đổi ý");

  fireEvent.click(screen.getByRole("button", { name: "Đồng ý" }));
  await waitFor(() => expect(screen.queryByRole("dialog")).toBeNull());
});
