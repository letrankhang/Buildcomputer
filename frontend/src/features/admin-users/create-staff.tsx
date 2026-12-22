"use client";

import { zodResolver } from "@hookform/resolvers/zod";
import { useQueryClient } from "@tanstack/react-query";
import { useState } from "react";
import { useForm } from "react-hook-form";
import { Button } from "@/components/ui/button";
import { Dialog, DialogContent, DialogTrigger } from "@/components/ui/dialog";
import { FormAlert } from "@/components/ui/form-alert";
import { Input } from "@/components/ui/input";
import { Select } from "@/components/ui/select";
import { toast } from "@/components/ui/toaster";
import { showApiError } from "@/lib/form-error";
import { type AccessOptions, createStaff, usersKey } from "./api";
import { staffSchema } from "./schema";

export function CreateStaff({ options }: { options: AccessOptions }) {
  const [open, setOpen] = useState(false);
  return (
    <Dialog open={open} onOpenChange={setOpen}>
      <DialogTrigger asChild>
        <Button>Thêm nhân viên</Button>
      </DialogTrigger>
      <DialogContent
        title="Thêm nhân viên"
        description="Nhân viên nhận email mời và tự đặt mật khẩu."
      >
        <StaffForm options={options} onCreated={() => setOpen(false)} />
      </DialogContent>
    </Dialog>
  );
}

function StaffForm({ options, onCreated }: { options: AccessOptions; onCreated: () => void }) {
  const queryClient = useQueryClient();
  const {
    register,
    handleSubmit,
    setError,
    formState: { errors, isSubmitting },
  } = useForm({
    resolver: zodResolver(staffSchema),
    defaultValues: { email: "", fullName: "", phone: "", role: "" },
  });

  const submit = handleSubmit(async ({ phone, ...values }) => {
    try {
      const { email } = await createStaff({ ...values, phone: phone || undefined });
      toast.success(`Đã tạo tài khoản và gửi lời mời tới ${email}`);
      void queryClient.invalidateQueries({ queryKey: usersKey });
      onCreated();
    } catch (error) {
      showApiError(error, setError, ["email", "fullName", "phone", "role"]);
    }
  });

  return (
    <form method="post" onSubmit={submit} noValidate className="flex flex-col gap-4">
      <Input label="Email" type="email" error={errors.email?.message} {...register("email")} />
      <Input label="Họ tên" error={errors.fullName?.message} {...register("fullName")} />
      <Input
        label="Số điện thoại (không bắt buộc)"
        type="tel"
        error={errors.phone?.message}
        {...register("phone")}
      />
      <Select label="Vai trò" error={errors.role?.message} {...register("role")}>
        <option value="">Chọn vai trò</option>
        {options.roles
          .filter(({ staff }) => staff)
          .map(({ code, name }) => (
            <option key={code} value={code}>
              {name}
            </option>
          ))}
      </Select>
      <FormAlert message={errors.root?.message} />
      <Button type="submit" loading={isSubmitting}>
        Tạo tài khoản
      </Button>
    </form>
  );
}
