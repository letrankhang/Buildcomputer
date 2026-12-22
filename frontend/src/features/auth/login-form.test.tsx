import { fireEvent, render, screen, waitFor } from "@testing-library/react";
import { beforeEach, expect, it, vi } from "vitest";
import { ApiError } from "@/lib/api-error";
import { login, useSession } from "@/lib/session";
import { LoginForm } from "./login-form";

const replace = vi.hoisted(() => vi.fn());
vi.mock("next/navigation", () => ({ useRouter: () => ({ replace }) }));
vi.mock("@/lib/session", async (original) => ({
  ...(await original<typeof import("@/lib/session")>()),
  login: vi.fn(),
}));

beforeEach(() => {
  vi.clearAllMocks();
  useSession.setState({ status: "anonymous", accessToken: null, userId: null });
});

function submit(email: string, password: string) {
  fireEvent.change(screen.getByLabelText("Email"), { target: { value: email } });
  fireEvent.change(screen.getByLabelText("Mật khẩu"), { target: { value: password } });
  fireEvent.click(screen.getByRole("button", { name: "Đăng nhập" }));
}

it("explains missing and wrong fields without calling the API", async () => {
  render(<LoginForm />);
  submit("khong-phai-email", "");
  expect(await screen.findByText("Email chưa đúng")).toBeDefined();
  expect(screen.getByText("Nhập mật khẩu")).toBeDefined();
  expect(login).not.toHaveBeenCalled();
});

it("shows the reason given by the API and allows another try", async () => {
  vi.mocked(login).mockRejectedValueOnce(
    new ApiError({
      status: 401,
      code: "INVALID_CREDENTIALS",
      message: "Email hoặc mật khẩu chưa đúng",
    }),
  );
  render(<LoginForm />);
  submit(" a@example.com ", "sai");
  expect((await screen.findByRole("alert")).textContent).toBe("Email hoặc mật khẩu chưa đúng");
  expect(login).toHaveBeenCalledWith({ email: "a@example.com", password: "sai" });

  submit("a@example.com", "dung");
  await waitFor(() => expect(login).toHaveBeenCalledTimes(2));
  await waitFor(() => expect(screen.queryByRole("alert")).toBeNull());
});

it("leaves the page once logged in", () => {
  useSession.setState({ status: "authenticated", accessToken: "x", userId: "1" });
  render(<LoginForm />);
  expect(replace).toHaveBeenCalledWith("/");
});
