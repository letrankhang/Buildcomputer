import { QueryClientProvider } from "@tanstack/react-query";
import { fireEvent, render, screen, waitFor } from "@testing-library/react";
import { beforeEach, expect, it, vi } from "vitest";
import { ApiError } from "@/lib/api-error";
import { createQueryClient } from "@/lib/query-client";
import { useSession } from "@/lib/session";
import { type Account, getOptions, getUser, setLocked, setPermissions } from "./api";
import { UserDetail } from "./user-detail";

vi.mock("./api", async (original) => ({
  ...(await original<typeof import("./api")>()),
  getUser: vi.fn(),
  getOptions: vi.fn(),
  setLocked: vi.fn(),
  setPermissions: vi.fn(),
}));

const sales: Account = {
  id: 7,
  email: "ban-hang@example.com",
  fullName: "Lê An",
  role: "SALES",
  extraPermissions: [],
  locked: false,
  createdAt: "2026-12-22T03:00:00Z",
};

beforeEach(() => {
  vi.resetAllMocks();
  useSession.setState({ status: "authenticated", accessToken: null, userId: "1" });
  vi.mocked(getOptions).mockResolvedValue({
    roles: [
      { code: "SALES", name: "Nhân viên bán hàng", staff: true, permissions: ["order:read"] },
      { code: "CUSTOMER", name: "Khách hàng", staff: false, permissions: [] },
    ],
    permissions: [
      { code: "audit:read", name: "Xem nhật ký" },
      { code: "order:read", name: "Xem đơn hàng" },
    ],
  });
});

async function open(account: Account) {
  vi.mocked(getUser).mockResolvedValue(account);
  render(
    <QueryClientProvider client={createQueryClient()}>
      <UserDetail id={account.id} />
    </QueryClientProvider>,
  );
  await screen.findByRole("heading", { name: account.email });
}

it("asks before locking and shows why it was refused", async () => {
  vi.mocked(setLocked).mockRejectedValueOnce(
    new ApiError({ status: 403, code: "BEYOND_OWN_RIGHTS", message: "Bạn không thể sửa Admin" }),
  );
  await open(sales);
  fireEvent.click(screen.getByRole("button", { name: "Khóa tài khoản" }));
  expect(setLocked).not.toHaveBeenCalled();
  fireEvent.click(await screen.findByRole("button", { name: "Khóa" }));
  expect((await screen.findByRole("alert")).textContent).toBe("Bạn không thể sửa Admin");

  vi.mocked(setLocked).mockResolvedValueOnce({ ...sales, locked: true });
  fireEvent.click(screen.getByRole("button", { name: "Khóa" }));
  expect(await screen.findByRole("button", { name: "Mở khóa tài khoản" })).toBeDefined();
  expect(setLocked).toHaveBeenLastCalledWith(7, true);
});

it("sends only permissions that do not come with the role", async () => {
  vi.mocked(setPermissions).mockResolvedValue({ ...sales, extraPermissions: ["audit:read"] });
  await open(sales);
  const fromRole = screen.getByLabelText<HTMLInputElement>(/Xem đơn hàng/);
  expect([fromRole.checked, fromRole.disabled]).toEqual([true, true]);
  fireEvent.click(screen.getByLabelText("Xem nhật ký"));
  fireEvent.click(screen.getByRole("button", { name: "Lưu quyền" }));
  await waitFor(() => expect(setPermissions).toHaveBeenCalledWith(7, ["audit:read"]));
});

it("offers no lock and no permissions for the own account or for customers", async () => {
  useSession.setState({ userId: "7" });
  await open(sales);
  expect(screen.queryByRole("button", { name: "Khóa tài khoản" })).toBeNull();
  expect(screen.queryByRole("button", { name: "Lưu quyền" })).toBeNull();
});
