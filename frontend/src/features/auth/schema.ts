import { z } from "zod";

export const loginSchema = z.object({
  email: z.string().trim().min(1, "Nhập email").pipe(z.email("Email chưa đúng")),
  password: z.string().min(1, "Nhập mật khẩu").max(128, "Mật khẩu dài tối đa 128 ký tự"),
});
