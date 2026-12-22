import { z } from "zod";
import { emailField, optionalPhoneField, textField } from "@/lib/fields";

export const accountSchema = z.object({
  fullName: textField("Nhập họ tên", 100),
  phone: optionalPhoneField,
  role: z.string().min(1, "Chọn vai trò"),
});

export const staffSchema = accountSchema.extend({ email: emailField });
