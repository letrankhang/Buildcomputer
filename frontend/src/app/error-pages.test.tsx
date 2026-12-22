import { fireEvent, render, screen } from "@testing-library/react";
import { expect, it, vi } from "vitest";
import ErrorPage from "./error";
import NotFound from "./not-found";

it("shows Vietnamese 404 with a link home", () => {
  render(<NotFound />);
  expect(screen.getByRole("heading", { level: 1 }).textContent).toBe("Không tìm thấy trang");
  expect(screen.getByRole("link", { name: "Về trang chủ" }).getAttribute("href")).toBe("/");
});

it("retries from the error page without showing the technical message", () => {
  const reset = vi.fn();
  render(<ErrorPage error={new Error("secret-db-detail")} reset={reset} />);
  expect(document.body.textContent).not.toContain("secret-db-detail");
  fireEvent.click(screen.getByRole("button", { name: "Thử lại" }));
  expect(reset).toHaveBeenCalledOnce();
});
