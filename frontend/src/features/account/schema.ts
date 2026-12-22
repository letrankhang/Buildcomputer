import { z } from "zod";
import { type Province, PROVINCES } from "./provinces";

const PHONE = /^(?:\+84|0)(?:[ .-]?\d){9,10}$/;
const phone = z.string().trim().regex(PHONE, "Số điện thoại chưa đúng");

const text = (missing: string, max: number) =>
  z.string().trim().min(1, missing).max(max, `Tối đa ${max} ký tự`);

export const profileSchema = z.object({
  fullName: text("Nhập họ tên", 100),
  phone: phone.or(z.string().trim().length(0, "Số điện thoại chưa đúng")),
});

export const addressSchema = z.object({
  recipient: text("Nhập tên người nhận", 100),
  phone,
  province: z.custom<Province>(
    (value) => typeof value === "string" && Object.hasOwn(PROVINCES, value),
    "Chọn tỉnh thành",
  ),
  ward: text("Nhập phường, xã", 100),
  street: text("Nhập số nhà, tên đường", 200),
  makeDefault: z.boolean(),
});
