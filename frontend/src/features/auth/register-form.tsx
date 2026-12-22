"use client";

import { zodResolver } from "@hookform/resolvers/zod";
import Link from "next/link";
import { useState } from "react";
import { useForm } from "react-hook-form";
import type { z } from "zod";
import { Button } from "@/components/ui/button";
import { Input } from "@/components/ui/input";
import { confirmRegistration } from "@/lib/session";
import { startRegistration } from "./api";
import { FormAlert } from "@/components/ui/form-alert";
import { showApiError } from "@/lib/form-error";
import { ResendCode } from "./resend-code";
import { codeSchema, registerSchema } from "./schema";
import { useLeaveWhenLoggedIn } from "./use-leave-when-logged-in";

type Registration = z.infer<typeof registerSchema>;

export function RegisterForm() {
  useLeaveWhenLoggedIn();
  const [editing, setEditing] = useState(true);
  const {
    register,
    handleSubmit,
    setError,
    getValues,
    formState: { errors, isSubmitting },
  } = useForm({
    resolver: zodResolver(registerSchema),
    defaultValues: { fullName: "", email: "", password: "", acceptPrivacy: false },
  });
  const [sent, setSent] = useState<Registration>();

  if (sent && !editing) {
    return <ConfirmStep form={sent} onBack={() => setEditing(true)} />;
  }

  const submit = handleSubmit(async (values) => {
    try {
      await startRegistration(values);
      setSent(values);
      setEditing(false);
    } catch (error) {
      showApiError(error, setError, ["fullName", "email", "password", "acceptPrivacy"]);
    }
  });

  return (
    <form method="post" onSubmit={submit} noValidate className="mt-6 flex flex-col gap-4">
      <Input
        label="Họ tên"
        autoComplete="name"
        error={errors.fullName?.message}
        {...register("fullName")}
      />
      <Input
        label="Email"
        type="email"
        autoComplete="username"
        error={errors.email?.message}
        {...register("email")}
      />
      <Input
        label="Mật khẩu"
        type="password"
        autoComplete="new-password"
        placeholder="Ít nhất 10 ký tự"
        error={errors.password?.message}
        {...register("password")}
      />
      <div className="flex flex-col gap-1.5">
        <div className="flex items-start gap-3 text-sm">
          <input
            id="accept-privacy"
            type="checkbox"
            defaultChecked={getValues("acceptPrivacy")}
            aria-invalid={errors.acceptPrivacy ? true : undefined}
            aria-describedby={errors.acceptPrivacy ? "accept-privacy-error" : undefined}
            className="mt-0.5 size-5 shrink-0"
            {...register("acceptPrivacy")}
          />
          <p>
            <label htmlFor="accept-privacy">Tôi đồng ý với chính sách bảo mật</label>{" "}
            <Link href="/chinh-sach-bao-mat" target="_blank" className="underline">
              (xem nội dung)
            </Link>
          </p>
        </div>
        {errors.acceptPrivacy && (
          <p id="accept-privacy-error" className="text-sm text-danger">
            {errors.acceptPrivacy.message}
          </p>
        )}
      </div>
      <FormAlert message={errors.root?.message} />
      <Button type="submit" loading={isSubmitting}>
        Đăng ký
      </Button>
    </form>
  );
}

function ConfirmStep({ form, onBack }: { form: Registration; onBack: () => void }) {
  const {
    register,
    handleSubmit,
    setError,
    formState: { errors, isSubmitting },
  } = useForm({ resolver: zodResolver(codeSchema), defaultValues: { code: "" } });

  const submit = handleSubmit(async ({ code }) => {
    try {
      await confirmRegistration({ form, code });
    } catch (error) {
      showApiError(error, setError, ["code"]);
    }
  });

  return (
    <form method="post" onSubmit={submit} noValidate className="mt-6 flex flex-col gap-4">
      <p className="break-words">
        Chúng tôi đã gửi mã 6 số tới <strong>{form.email}</strong>. Mã có hiệu lực trong 5 phút.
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
      <FormAlert message={errors.root?.message} />
      <Button type="submit" loading={isSubmitting}>
        Hoàn tất đăng ký
      </Button>
      <ResendCode onResend={() => startRegistration(form)} />
      <Button type="button" variant="ghost" onClick={onBack}>
        Sửa thông tin
      </Button>
    </form>
  );
}
