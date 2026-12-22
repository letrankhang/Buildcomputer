import { z } from "zod";

const email = z
  .string()
  .trim()
  .min(1, "Nhập email")
  .max(254, "Email quá dài")
  .pipe(z.email("Email chưa đúng"));

const newPassword = z
  .string()
  .min(10, "Mật khẩu phải có từ 10 đến 128 ký tự")
  .max(128, "Mật khẩu phải có từ 10 đến 128 ký tự");

const code = z
  .string()
  .trim()
  .regex(/^\d{6}$/, "Mã gồm 6 chữ số");

export const loginSchema = z.object({
  email,
  password: z.string().min(1, "Nhập mật khẩu").max(128, "Mật khẩu dài tối đa 128 ký tự"),
});

export const registerSchema = z.object({
  fullName: z.string().trim().min(1, "Nhập họ tên").max(100, "Họ tên dài tối đa 100 ký tự"),
  email,
  password: newPassword,
  acceptPrivacy: z.boolean().refine(Boolean, "Bạn cần đồng ý với chính sách bảo mật"),
});

export const codeSchema = z.object({ code });

export const forgotPasswordSchema = z.object({ email });

export const resetPasswordSchema = z.object({ code, password: newPassword });
