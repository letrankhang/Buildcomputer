import { render, screen } from "@testing-library/react";
import { expect, it } from "vitest";
import { Button } from "./button";
import { Input } from "./input";

it("disables and announces a loading button", () => {
  render(<Button loading>Lưu</Button>);
  const button = screen.getByRole<HTMLButtonElement>("button", { name: "Lưu" });
  expect(button.disabled).toBe(true);
  expect(button.getAttribute("aria-busy")).toBe("true");
});

it("does not submit a form by default", () => {
  render(<Button>Mở</Button>);
  expect(screen.getByRole("button").getAttribute("type")).toBe("button");
});

it("renders the child element with asChild", () => {
  render(
    <Button asChild>
      <a href="https://example.com">Liên hệ</a>
    </Button>,
  );
  expect(screen.getByRole("link", { name: "Liên hệ" }).getAttribute("href")).toBe(
    "https://example.com",
  );
  expect(screen.queryByRole("button")).toBeNull();
});

it("links the error message to the input", () => {
  render(<Input label="Họ tên" error="Không được để trống" />);
  const input = screen.getByLabelText("Họ tên");
  expect(input.getAttribute("aria-invalid")).toBe("true");
  const message = document.getElementById(input.getAttribute("aria-describedby") ?? "");
  expect(message?.textContent).toBe("Không được để trống");
});

it("has no error markup when the input is valid", () => {
  render(<Input label="Họ tên" />);
  const input = screen.getByLabelText("Họ tên");
  expect(input.hasAttribute("aria-invalid")).toBe(false);
  expect(input.hasAttribute("aria-describedby")).toBe(false);
});
