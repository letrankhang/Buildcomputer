import { z } from "zod";

const PHONE = /^(?:\+84|0)(?:[ .-]?\d){9,10}$/;
const WRONG_PHONE = "Số điện thoại chưa đúng";

export const phoneField = z.string().trim().regex(PHONE, WRONG_PHONE);
export const optionalPhoneField = phoneField.or(z.string().trim().length(0, WRONG_PHONE));

export const emailField = z
  .string()
  .trim()
  .min(1, "Nhập email")
  .max(254, "Email quá dài")
  .pipe(z.email("Email chưa đúng"));

export const textField = (missing: string, max: number) =>
  z.string().trim().min(1, missing).max(max, `Tối đa ${max} ký tự`);

export const slugField = (max: number) =>
  z
    .string()
    .trim()
    .max(max, `Tối đa ${max} ký tự`)
    .regex(/^(?:[a-z0-9]+(?:-[a-z0-9]+)*)?$/, "Chỉ gồm chữ thường không dấu, số và dấu gạch ngang");

export const wholeNumberField = (min: number, max: number) =>
  z
    .string()
    .trim()
    .regex(/^\d{1,9}$/, `Nhập số từ ${min} đến ${max}`)
    .transform(Number)
    .refine((value) => value >= min && value <= max, `Nhập số từ ${min} đến ${max}`);

export const priceField = (min: number) =>
  z
    .string()
    .trim()
    .regex(/^(?:\d+|\d{1,3}(?:[. ]\d{3})+)$/, "Nhập số tiền, ví dụ 1.500.000")
    .transform((text) => Number(text.replace(/[.\s]/g, "")))
    .refine(
      (price) => price >= min && price <= 100_000_000_000,
      `Số tiền từ ${min} đồng đến 100 tỷ`,
    );
