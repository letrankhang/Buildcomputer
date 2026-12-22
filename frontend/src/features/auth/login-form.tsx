"use client";

import { zodResolver } from "@hookform/resolvers/zod";
import { useForm } from "react-hook-form";
import { Button } from "@/components/ui/button";
import { Input } from "@/components/ui/input";
import { login } from "@/lib/session";
import { FormAlert } from "@/components/ui/form-alert";
import { showApiError } from "@/lib/form-error";
import { loginSchema } from "./schema";
import { useLeaveWhenLoggedIn } from "./use-leave-when-logged-in";

export function LoginForm() {
  useLeaveWhenLoggedIn();
  const {
    register,
    handleSubmit,
    setError,
    formState: { errors, isSubmitting },
  } = useForm({
    resolver: zodResolver(loginSchema),
    defaultValues: { email: "", password: "" },
  });

  const submit = handleSubmit(async (values) => {
    try {
      await login(values);
    } catch (error) {
      showApiError(error, setError, ["email", "password"]);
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
      <Input
        label="Mật khẩu"
        type="password"
        autoComplete="current-password"
        error={errors.password?.message}
        {...register("password")}
      />
      <FormAlert message={errors.root?.message} />
      <Button type="submit" loading={isSubmitting}>
        Đăng nhập
      </Button>
    </form>
  );
}
