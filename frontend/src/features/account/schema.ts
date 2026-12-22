import { z } from "zod";
import { optionalPhoneField, phoneField, textField } from "@/lib/fields";
import { type Province, PROVINCES } from "@/lib/provinces";

export const profileSchema = z.object({
  fullName: textField("Nhập họ tên", 100),
  phone: optionalPhoneField,
});

export const addressSchema = z.object({
  recipient: textField("Nhập tên người nhận", 100),
  phone: phoneField,
  province: z.custom<Province>(
    (value) => typeof value === "string" && Object.hasOwn(PROVINCES, value),
    "Chọn tỉnh thành",
  ),
  ward: textField("Nhập phường, xã", 100),
  street: textField("Nhập số nhà, tên đường", 200),
  makeDefault: z.boolean(),
});
