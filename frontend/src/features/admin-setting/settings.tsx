"use client";

import { zodResolver } from "@hookform/resolvers/zod";
import { useQuery, useQueryClient } from "@tanstack/react-query";
import { useForm } from "react-hook-form";
import { Button } from "@/components/ui/button";
import { FormAlert } from "@/components/ui/form-alert";
import { Input } from "@/components/ui/input";
import { LoadError } from "@/components/ui/load-error";
import { toast } from "@/components/ui/toaster";
import type { components } from "@/lib/api-types";
import { showApiError } from "@/lib/form-error";
import { http } from "@/lib/http";
import { settingsSchema } from "./schema";

type Settings = components["schemas"]["StoreSettings"];

const PATH = "/admin/settings";
const settingsKey = ["admin", "settings"];
const CONTACT = {
  name: "Tên cửa hàng",
  hotline: "Hotline",
  email: "Email liên hệ",
  address: "Địa chỉ cửa hàng",
} as const;
const BANK = {
  bankName: "Ngân hàng",
  bankAccount: "Số tài khoản",
  bankOwner: "Chủ tài khoản",
  transferHours: "Số giờ chờ chuyển khoản",
} as const;
const ASSEMBLY = { assemblyFee: "Phí lắp ráp mỗi bộ" } as const;

export function SettingsPage() {
  const settings = useQuery({
    queryKey: settingsKey,
    queryFn: async () => (await http.get<Settings>(PATH)).data,
  });
  if (settings.error) {
    return <LoadError error={settings.error} retry={() => void settings.refetch()} />;
  }
  if (!settings.data) {
    return <p className="text-ink-muted">Đang tải…</p>;
  }
  return (
    <>
      <h1 className="text-2xl font-semibold">Cấu hình cửa hàng</h1>
      <SettingsForm key={settings.data.version} settings={settings.data} />
    </>
  );
}

function SettingsForm({ settings }: { settings: Settings }) {
  const queryClient = useQueryClient();
  const {
    register,
    handleSubmit,
    setError,
    formState: { errors, isSubmitting },
  } = useForm({
    resolver: zodResolver(settingsSchema),
    defaultValues: {
      ...settings,
      transferHours: String(settings.transferHours),
      assemblyFee: settings.assemblyFee === undefined ? "" : String(settings.assemblyFee),
    },
  });

  const submit = handleSubmit(async (values) => {
    try {
      const body = { ...values, version: settings.version };
      queryClient.setQueryData(settingsKey, (await http.put<Settings>(PATH, body)).data);
      toast.success("Đã lưu cấu hình");
    } catch (error) {
      showApiError(error, setError, ["name", "hotline", "email", "address", "bankAccount"]);
    }
  });

  const inputs = (fields: Partial<Record<keyof typeof errors, string>>) =>
    Object.entries(fields).map(([field, label]) => {
      const name = field as keyof typeof CONTACT | keyof typeof BANK | keyof typeof ASSEMBLY;
      return <Input key={name} label={label} error={errors[name]?.message} {...register(name)} />;
    });

  return (
    <form method="post" onSubmit={submit} noValidate className="mt-6 flex max-w-xl flex-col gap-8">
      <fieldset className="flex flex-col gap-4">
        <legend className="mb-3 text-xl font-semibold">Liên hệ</legend>
        <p className="text-ink-muted">Hiện ở cuối mọi trang và trên phiếu bán hàng.</p>
        {inputs(CONTACT)}
      </fieldset>
      <fieldset className="flex flex-col gap-4">
        <legend className="mb-3 text-xl font-semibold">Nhận chuyển khoản</legend>
        <p className="text-ink-muted">
          Khách chỉ chọn được chuyển khoản khi có tài khoản. Đơn chưa trả tiền tự hủy sau số giờ
          chờ. Mọi thay đổi ở đây được ghi vào nhật ký.
        </p>
        {inputs(BANK)}
      </fieldset>
      <fieldset className="flex flex-col gap-4">
        <legend className="mb-3 text-xl font-semibold">Lắp ráp</legend>
        <p className="text-ink-muted">
          Tính một lần cho mỗi bộ máy. Bỏ trống nếu cửa hàng chưa nhận lắp ráp.
        </p>
        {inputs(ASSEMBLY)}
      </fieldset>
      <FormAlert message={errors.root?.message} />
      <Button type="submit" loading={isSubmitting} className="self-start">
        Lưu cấu hình
      </Button>
    </form>
  );
}
