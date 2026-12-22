import { z } from "zod";
import { emailField, priceField, textField, wholeNumberField } from "@/lib/fields";

const optional = (max: number) => z.string().trim().max(max, `Tối đa ${max} ký tự`);

export const settingsSchema = z
  .object({
    name: textField("Nhập tên cửa hàng", 100),
    hotline: optional(20).regex(/^[0-9+ .()-]*$/, "Số điện thoại chưa đúng"),
    email: z.literal("").or(emailField),
    address: optional(300),
    bankName: optional(100),
    bankAccount: optional(30).regex(/^[A-Za-z0-9]*$/, "Số tài khoản chỉ gồm chữ và số"),
    bankOwner: optional(100),
    transferHours: wholeNumberField(1, 168),
    assemblyFee: z
      .literal("")
      .transform(() => undefined)
      .or(priceField(0).refine((fee) => fee <= 100_000_000, "Tối đa 100 triệu đồng")),
  })
  .superRefine((values, context) => {
    const bank = ["bankName", "bankAccount", "bankOwner"] as const;
    if (bank.some((field) => values[field])) {
      for (const field of bank.filter((name) => !values[name])) {
        const message = "Nhập đủ ba ô tài khoản, hoặc bỏ trống cả ba";
        context.addIssue({ code: "custom", path: [field], message });
      }
    }
  });
