import { act, fireEvent, render, screen } from "@testing-library/react";
import { afterEach, beforeEach, expect, it, vi } from "vitest";
import { ApiError } from "@/lib/api-error";
import { confirmRegistration, useSession } from "@/lib/session";
import { startRegistration } from "./api";
import { RegisterForm } from "./register-form";

vi.mock("next/navigation", () => ({ useRouter: () => ({ replace: vi.fn() }) }));
vi.mock("./api");
vi.mock("@/lib/session", async (original) => ({
  ...(await original<typeof import("@/lib/session")>()),
  confirmRegistration: vi.fn(),
}));

const FORM = {
  fullName: "Người Mới",
  email: "a@example.com",
  password: "mat-khau-rieng-1",
  acceptPrivacy: true,
};

beforeEach(() => {
  vi.resetAllMocks();
  useSession.setState({ status: "anonymous", accessToken: null, userId: null });
});
afterEach(() => void vi.useRealTimers());

function type(label: string, value: string) {
  fireEvent.change(screen.getByLabelText(label), { target: { value } });
}

function submitForm() {
  type("Họ tên", FORM.fullName);
  type("Email", FORM.email);
  type("Mật khẩu", FORM.password);
  fireEvent.click(screen.getByLabelText("Tôi đồng ý với chính sách bảo mật"));
  fireEvent.click(screen.getByRole("button", { name: "Đăng ký" }));
}

it("needs consent and a long password", async () => {
  render(<RegisterForm />);
  type("Mật khẩu", "123456789");
  fireEvent.click(screen.getByRole("button", { name: "Đăng ký" }));
  await screen.findByText("Bạn cần đồng ý với chính sách bảo mật");
  await screen.findByText("Mật khẩu phải có từ 10 đến 128 ký tự");
  expect(startRegistration).not.toHaveBeenCalled();
});

it.each([
  [
    "Email",
    new ApiError({ status: 409, code: "EMAIL_TAKEN", message: "Email này đã có tài khoản" }),
    "Email này đã có tài khoản",
  ],
  [
    "Mật khẩu",
    new ApiError({
      status: 400,
      code: "VALIDATION_FAILED",
      message: "Dữ liệu chưa hợp lệ",
      errors: [{ field: "password", message: "Mật khẩu này quá phổ biến" }],
    }),
    "Mật khẩu này quá phổ biến",
  ],
])("shows an API error next to the field %s", async (label, error, message) => {
  vi.mocked(startRegistration).mockRejectedValueOnce(error);
  render(<RegisterForm />);
  submitForm();
  const shown = await screen.findByText(message);
  expect(screen.getByLabelText(label).getAttribute("aria-describedby")).toBe(shown.id);
});

it("confirms with the code, and keeps the form when going back", async () => {
  vi.mocked(confirmRegistration).mockRejectedValueOnce(
    new ApiError({ status: 400, code: "OTP_INVALID", message: "Mã không đúng" }),
  );
  render(<RegisterForm />);
  submitForm();
  fireEvent.change(await screen.findByLabelText("Mã xác nhận"), { target: { value: "012345" } });
  fireEvent.click(screen.getByRole("button", { name: "Hoàn tất đăng ký" }));
  await screen.findByText("Mã không đúng");
  expect(confirmRegistration).toHaveBeenCalledWith({ form: FORM, code: "012345" });

  fireEvent.click(screen.getByRole("button", { name: "Sửa thông tin" }));
  expect(screen.getByLabelText<HTMLInputElement>("Email").value).toBe(FORM.email);
  expect(screen.getByLabelText<HTMLInputElement>("Tôi đồng ý với chính sách bảo mật").checked).toBe(
    true,
  );
});

it("allows another code after a minute", async () => {
  vi.useFakeTimers({ shouldAdvanceTime: true });
  render(<RegisterForm />);
  submitForm();
  const button = await screen.findByRole<HTMLButtonElement>("button", { name: /Gửi lại mã sau/ });
  expect(button.disabled).toBe(true);
  await act(() => vi.advanceTimersByTimeAsync(61_000));
  fireEvent.click(screen.getByRole("button", { name: "Gửi lại mã" }));
  await screen.findByRole("button", { name: /Gửi lại mã sau/ });
  expect(startRegistration).toHaveBeenCalledTimes(2);
});
