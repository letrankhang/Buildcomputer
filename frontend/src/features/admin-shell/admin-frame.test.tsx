import { render, screen } from "@testing-library/react";
import { beforeEach, expect, it, vi } from "vitest";
import { useSession } from "@/lib/session";
import { AdminFrame } from "./admin-frame";

vi.mock("next/navigation", () => ({ usePathname: () => "/admin" }));

function show(permissions: string[]) {
  const accessToken = `h.${btoa(JSON.stringify({ sub: "1", permissions }))}.s`;
  useSession.setState({ status: "authenticated", accessToken, userId: "1" });
  render(<AdminFrame menu={null}>Nội dung quản trị</AdminFrame>);
}

beforeEach(() => useSession.setState({ accessToken: null }));

it("shows nothing of the administration without a permission", () => {
  show([]);
  expect(screen.queryByText("Nội dung quản trị")).toBeNull();
  expect(screen.queryByRole("navigation")).toBeNull();
});

it("lists only the sections the person may use", () => {
  show(["audit:read"]);
  expect(screen.getByText("Nội dung quản trị")).toBeDefined();
  expect(screen.queryByRole("link", { name: "Tài khoản" })).toBeNull();
  expect(screen.getByRole("link", { name: "Nhật ký" })).toBeDefined();
});
