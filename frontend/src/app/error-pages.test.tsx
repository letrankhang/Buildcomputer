import { fireEvent, render, screen } from "@testing-library/react";
import { expect, it, vi } from "vitest";
import ErrorPage from "./error";
import GlobalError from "./global-error";
import NotFound from "./not-found";

it("shows Vietnamese 404 with a link home", () => {
  render(<NotFound />);
  expect(screen.getByRole("heading", { level: 1 }).textContent).toBe("Không tìm thấy trang");
  expect(screen.getByRole("link", { name: "Về trang chủ" }).getAttribute("href")).toBe("/");
});

vi.mock("./fonts", () => ({ beVietnamPro: { variable: "font" } }));

// Why: reset() only re-renders the failed result; retry() also fetches the data again.
it("retries from the error page without showing the technical message", () => {
  const retry = vi.fn();
  render(<ErrorPage error={new Error("secret-db-detail")} retry={retry} />);
  expect(document.body.textContent).not.toContain("secret-db-detail");
  fireEvent.click(screen.getByRole("button", { name: "Thử lại" }));
  expect(retry).toHaveBeenCalledOnce();
});

it("retries from the global error page", () => {
  const retry = vi.fn();
  render(<GlobalError error={new Error("secret-db-detail")} retry={retry} />);
  fireEvent.click(screen.getByRole("button", { name: "Thử lại" }));
  expect(retry).toHaveBeenCalledOnce();
});
