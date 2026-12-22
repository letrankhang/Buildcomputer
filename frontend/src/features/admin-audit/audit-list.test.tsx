import { QueryClientProvider } from "@tanstack/react-query";
import { fireEvent, render, screen } from "@testing-library/react";
import { expect, it, vi } from "vitest";
import { createQueryClient } from "@/lib/query-client";
import { getAuditLog } from "./api";
import { AuditList } from "./audit-list";

const push = vi.hoisted(() => vi.fn());
vi.mock("next/navigation", () => ({
  useRouter: () => ({ push }),
  useSearchParams: () => new URLSearchParams("action=ACCOUNT_LOCKED&page=1"),
}));
vi.mock("./api", () => ({ getAuditLog: vi.fn() }));

it("explains a change in words and filters through the address", async () => {
  vi.mocked(getAuditLog).mockResolvedValue({
    items: [
      {
        id: 1,
        createdAt: "2026-12-22T03:00:00Z",
        actorEmail: "admin@example.com",
        action: "ACCOUNT_LOCKED",
        targetType: "ACCOUNT",
        targetId: "7",
        targetLabel: "ban-hang@example.com",
        ip: "127.0.0.1",
        changes: [{ field: "locked", before: "false", after: "true" }],
      },
    ],
    page: 1,
    size: 20,
    total: 21,
  });
  render(
    <QueryClientProvider client={createQueryClient()}>
      <AuditList />
    </QueryClientProvider>,
  );
  expect(await screen.findByText("Khóa tài khoản: ban-hang@example.com")).toBeDefined();
  expect(screen.getByText("Bị khóa: không → có")).toBeDefined();
  expect(getAuditLog).toHaveBeenCalledWith({
    actor: "",
    action: "ACCOUNT_LOCKED",
    from: "",
    to: "",
    page: 1,
  });

  fireEvent.change(screen.getByLabelText("Email người làm"), { target: { value: "admin" } });
  fireEvent.click(screen.getByRole("button", { name: "Lọc" }));
  expect(push).toHaveBeenCalledWith("/admin/nhat-ky?actor=admin&action=ACCOUNT_LOCKED");
});
