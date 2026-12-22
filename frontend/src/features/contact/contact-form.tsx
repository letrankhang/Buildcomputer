"use client";

import { zodResolver } from "@hookform/resolvers/zod";
import { useState } from "react";
import { useForm } from "react-hook-form";
import { z } from "zod";
import { Button } from "@/components/ui/button";
import { FormAlert } from "@/components/ui/form-alert";
import { Input } from "@/components/ui/input";
import { Textarea } from "@/components/ui/textarea";
import { emailField, optionalPhoneField, textField } from "@/lib/fields";
import { showApiError } from "@/lib/form-error";
import { http } from "@/lib/http";

const schema = z.object({
  name: textField("Nhập họ tên", 100),
  email: emailField,
  phone: optionalPhoneField,
  content: textField("Nhập nội dung", 3000),
});

export function ContactForm() {
  const [sent, setSent] = useState(false);
  const {
    register,
    handleSubmit,
    setError,
    formState: { errors, isSubmitting },
  } = useForm({
    resolver: zodResolver(schema),
    defaultValues: { name: "", email: "", phone: "", content: "" },
  });

  const submit = handleSubmit(async (values) => {
    try {
      await http.post("/contact", values);
      setSent(true);
    } catch (error) {
      showApiError(error, setError, ["name", "email", "phone", "content"]);
    }
  });

  if (sent) {
    return <p role="status">Đã gửi câu hỏi. Cửa hàng sẽ trả lời qua email bạn đã nhập.</p>;
  }
  return (
    <form method="post" onSubmit={submit} noValidate className="flex max-w-xl flex-col gap-4">
      <Input
        label="Họ tên"
        autoComplete="name"
        error={errors.name?.message}
        {...register("name")}
      />
      <Input
        label="Email"
        type="email"
        autoComplete="email"
        error={errors.email?.message}
        {...register("email")}
      />
      <Input
        label="Số điện thoại (không bắt buộc)"
        type="tel"
        autoComplete="tel"
        error={errors.phone?.message}
        {...register("phone")}
      />
      <Textarea label="Nội dung" error={errors.content?.message} {...register("content")} />
      <FormAlert message={errors.root?.message} />
      <Button type="submit" loading={isSubmitting} className="self-start">
        Gửi câu hỏi
      </Button>
    </form>
  );
}
