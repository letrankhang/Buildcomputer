import { QueryClientProvider } from "@tanstack/react-query";
import { fireEvent, render, screen, waitFor } from "@testing-library/react";
import { beforeEach, expect, it, vi } from "vitest";
import { type Address, getAddresses } from "@/lib/addresses";
import { ApiError } from "@/lib/api-error";
import { createQueryClient } from "@/lib/query-client";
import { AddressBook } from "./address-book";
import { deleteAddress, getProfile, saveAddress, updateProfile } from "./api";
import { ProfileSection } from "./profile-form";

vi.mock("./api", async (original) => ({
  ...(await original<typeof import("./api")>()),
  getProfile: vi.fn(),
  updateProfile: vi.fn(),
  saveAddress: vi.fn(),
  deleteAddress: vi.fn(),
}));

vi.mock("@/lib/addresses", async (original) => ({
  ...(await original<typeof import("@/lib/addresses")>()),
  getAddresses: vi.fn(),
}));

const home: Address = {
  id: 7,
  recipient: "Lê An",
  phone: "0912345678",
  province: "HA_NOI",
  ward: "Phường Hoàn Kiếm",
  street: "1 Tràng Tiền",
  isDefault: true,
};

beforeEach(() => {
  vi.resetAllMocks();
});

function show(section: React.ReactNode) {
  render(<QueryClientProvider client={createQueryClient()}>{section}</QueryClientProvider>);
}

function fill(label: string, value: string) {
  fireEvent.change(screen.getByLabelText(label), { target: { value } });
}

it("saves the profile and leaves out an empty phone number", async () => {
  vi.mocked(getProfile).mockResolvedValue({
    email: "a@example.com",
    fullName: "Cũ",
    phone: "0912345678",
  });
  vi.mocked(updateProfile).mockResolvedValue({ email: "a@example.com", fullName: "Mới" });
  show(<ProfileSection />);
  await screen.findByLabelText("Họ tên");

  fill("Họ tên", " Mới ");
  fill("Số điện thoại (không bắt buộc)", "123");
  fireEvent.click(screen.getByRole("button", { name: "Lưu hồ sơ" }));
  expect(await screen.findByText("Số điện thoại chưa đúng")).toBeDefined();
  expect(updateProfile).not.toHaveBeenCalled();

  fill("Số điện thoại (không bắt buộc)", "");
  fireEvent.click(screen.getByRole("button", { name: "Lưu hồ sơ" }));
  await waitFor(() =>
    expect(updateProfile).toHaveBeenCalledWith({ fullName: "Mới", phone: undefined }),
  );
});

it("names every missing field of a new address, then sends it once complete", async () => {
  vi.mocked(getAddresses).mockResolvedValue([]);
  vi.mocked(saveAddress).mockResolvedValue();
  show(<AddressBook />);
  await screen.findByText("Bạn chưa lưu địa chỉ nào.");
  fireEvent.click(screen.getByRole("button", { name: "Thêm địa chỉ" }));
  fireEvent.click(await screen.findByRole("button", { name: "Lưu địa chỉ" }));
  for (const message of ["Nhập tên người nhận", "Chọn tỉnh thành", "Nhập phường, xã"]) {
    expect(await screen.findByText(message)).toBeDefined();
  }
  expect(saveAddress).not.toHaveBeenCalled();

  fill("Người nhận", home.recipient);
  fill("Số điện thoại", home.phone);
  fill("Tỉnh, thành phố", home.province);
  fill("Phường, xã", home.ward);
  fill("Số nhà, tên đường", home.street);
  fireEvent.click(screen.getByRole("button", { name: "Lưu địa chỉ" }));
  await waitFor(() => expect(screen.queryByRole("dialog")).toBeNull());
  expect(saveAddress).toHaveBeenCalledWith(undefined, {
    recipient: home.recipient,
    phone: home.phone,
    province: home.province,
    ward: home.ward,
    street: home.street,
    makeDefault: false,
  });
  expect(getAddresses).toHaveBeenCalledTimes(2);
});

it("asks before deleting and keeps the reason of a failure on screen", async () => {
  vi.mocked(getAddresses).mockResolvedValue([home]);
  vi.mocked(deleteAddress).mockRejectedValueOnce(
    new ApiError({ status: 404, code: "ADDRESS_NOT_FOUND", message: "Không tìm thấy địa chỉ này" }),
  );
  show(<AddressBook />);
  expect(await screen.findByText("1 Tràng Tiền, Phường Hoàn Kiếm, Hà Nội")).toBeDefined();
  fireEvent.click(screen.getByRole("button", { name: "Xóa địa chỉ của Lê An" }));
  expect(deleteAddress).not.toHaveBeenCalled();
  fireEvent.click(await screen.findByRole("button", { name: "Xóa địa chỉ" }));
  expect((await screen.findByRole("alert")).textContent).toBe("Không tìm thấy địa chỉ này");
  expect(deleteAddress).toHaveBeenCalledWith(7);
});
