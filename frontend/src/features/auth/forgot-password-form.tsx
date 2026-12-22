"use client";

import { zodResolver } from "@hookform/resolvers/zod";
import { useRouter } from "next/navigation";
import { useState } from "react";
import { useForm } from "react-hook-form";
import { Button } from "@/components/ui/button";
import { Input } from "@/components/ui/input";
import { toast } from "@/components/ui/toaster";
import { forgotPassword, resetPassword } from "./api";
import { FormAlert } from "@/components/ui/form-alert";
import { showApiError } from "@/lib/form-error";
import { ResendCode } from "./resend-code";
import { forgotPasswordSchema, resetPasswordSchema } from "./schema";
import { useLeaveWhenLoggedIn } from "./use-leave-when-logged-in";

export function ForgotPasswordForm() {
  useLeaveWhenLoggedIn();
  const [sentTo, setSentTo] = useState<string>();
  const {
    register,
    handleSubmit,
    setError,
    formState: { errors, isSubmitting },
  } = useForm({ resolver: zodResolver(forgotPasswordSchema), defaultValues: { email: "" } });

  if (sentTo) {
    return <ResetStep email={sentTo} />;
  }

  const submit = handleSubmit(async ({ email }) => {
    try {
      await forgotPassword(email);
      setSentTo(email);
    } catch (error) {
      showApiError(error, setError, ["email"]);
    }
  });

  return (
    <form method="post" onSubmit={submit} noValidate className="mt-6 flex flex-col gap-4">
      <Input
        label="Email"
        type="email"
        autoComplete="username"
        error={errors.email?.message}
        {...register("email")}
      />
      <FormAlert message={errors.root?.message} />
      <Button type="submit" loading={isSubmitting}>
        Gửi mã xác nhận
      </Button>
    </form>
  );
}

function ResetStep({ email }: { email: string }) {
  const router = useRouter();
  const {
    register,
    handleSubmit,
    setError,
    formState: { errors, isSubmitting },
  } = useForm({
    resolver: zodResolver(resetPasswordSchema),
    defaultValues: { code: "", password: "" },
  });

  const submit = handleSubmit(async (values) => {
    try {
      await resetPassword({ email, ...values });
      toast.success("Đã đổi mật khẩu, vui lòng đăng nhập lại");
      router.replace("/dang-nhap");
    } catch (error) {
      showApiError(error, setError, ["code", "password"]);
    }
  });

  return (
    <form method="post" onSubmit={submit} noValidate className="mt-6 flex flex-col gap-4">
      <p className="break-words">
        Nếu <strong>{email}</strong> có tài khoản, bạn sẽ nhận được mã 6 số. Mã có hiệu lực trong 5
        phút.
      </p>
      <Input
        label="Mã xác nhận"
        inputMode="numeric"
        autoComplete="one-time-code"
        maxLength={6}
        autoFocus
        error={errors.code?.message}
        {...register("code")}
      />
      <Input
        label="Mật khẩu mới"
        type="password"
        autoComplete="new-password"
        placeholder="Ít nhất 10 ký tự"
        error={errors.password?.message}
        {...register("password")}
      />
      <FormAlert message={errors.root?.message} />
      <Button type="submit" loading={isSubmitting}>
        Đổi mật khẩu
      </Button>
      <ResendCode onResend={() => forgotPassword(email)} />
    </form>
  );
}
