"use client";

import { zodResolver } from "@hookform/resolvers/zod";
import { useRouter } from "next/navigation";
import { useEffect } from "react";
import { useForm } from "react-hook-form";
import { Button } from "@/components/ui/button";
import { Input } from "@/components/ui/input";
import { ApiError } from "@/lib/api-error";
import { login, useSession } from "@/lib/session";
import { loginSchema } from "./schema";

export function LoginForm() {
  const router = useRouter();
  const authenticated = useSession((session) => session.status === "authenticated");
  const {
    register,
    handleSubmit,
    setError,
    formState: { errors, isSubmitting },
  } = useForm({
    resolver: zodResolver(loginSchema),
    defaultValues: { email: "", password: "" },
  });

  // Also covers people who open this page while already logged in.
  useEffect(() => {
    if (authenticated) {
      router.replace("/");
    }
  }, [authenticated, router]);

  const submit = handleSubmit(async (values) => {
    try {
      await login(values);
    } catch (error) {
      setError("root", {
        message:
          error instanceof ApiError ? error.message : "Không đăng nhập được, vui lòng thử lại",
      });
    }
  });

  return (
    // "post" keeps the password out of the address if the form is sent before the page is ready.
    <form method="post" onSubmit={submit} noValidate className="mt-6 flex flex-col gap-4">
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
        autoComplete="current-password"
        error={errors.password?.message}
        {...register("password")}
      />
      {errors.root && (
        <p role="alert" className="text-sm text-danger">
          {errors.root.message}
        </p>
      )}
      <Button type="submit" loading={isSubmitting}>
        Đăng nhập
      </Button>
    </form>
  );
}
