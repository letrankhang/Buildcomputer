import { z } from "zod";
import { emailField, textField } from "@/lib/fields";

const invoice = z.object({
  name: textField("Nhập tên công ty hoặc cá nhân", 200),
  taxCode: z
    .string()
    .trim()
    .regex(/^(?:\d{10}(?:-\d{3})?|\d{12})$/, "Mã số thuế gồm 10, 12 hoặc 13 số"),
  address: textField("Nhập địa chỉ", 300),
  email: emailField,
});

type InvoiceInput = z.input<typeof invoice>;

export const checkoutSchema = (withInvoice: boolean) =>
  z.object({
    paymentMethod: z.enum(["COD", "BANK_TRANSFER", "ONLINE"], "Chọn cách thanh toán"),
    note: z.string().trim().max(500, "Tối đa 500 ký tự"),
    invoice: withInvoice ? invoice : z.custom<InvoiceInput>().transform(() => undefined),
  });

type CheckoutSchema = ReturnType<typeof checkoutSchema>;
export type CheckoutInput = z.input<CheckoutSchema>;
export type CheckoutValues = z.output<CheckoutSchema>;
