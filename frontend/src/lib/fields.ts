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
