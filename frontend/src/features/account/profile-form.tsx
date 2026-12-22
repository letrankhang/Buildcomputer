"use client";

import { zodResolver } from "@hookform/resolvers/zod";
import { useQuery, useQueryClient } from "@tanstack/react-query";
import { useForm } from "react-hook-form";
import { Button } from "@/components/ui/button";
import { Input } from "@/components/ui/input";
import { toast } from "@/components/ui/toaster";
import { FormAlert } from "@/components/ui/form-alert";
import { showApiError } from "@/lib/form-error";
import { getProfile, type Profile, profileKey, updateProfile } from "./api";
import { LoadError } from "@/components/ui/load-error";
import { profileSchema } from "./schema";

export function ProfileSection() {
  const profile = useQuery({ queryKey: profileKey, queryFn: getProfile });
  return (
    <section aria-labelledby="ho-so" className="max-w-md">
      <h2 id="ho-so" className="text-lg font-semibold">
        Hồ sơ
      </h2>
      {profile.data ? (
        <ProfileForm profile={profile.data} />
      ) : profile.error ? (
        <LoadError error={profile.error} retry={() => void profile.refetch()} />
      ) : (
        <p className="mt-4 text-ink-muted">Đang tải…</p>
      )}
    </section>
  );
}

const toForm = ({ fullName, phone }: Profile) => ({ fullName, phone: phone ?? "" });

function ProfileForm({ profile }: { profile: Profile }) {
  const queryClient = useQueryClient();
  const {
    register,
    handleSubmit,
    setError,
    reset,
    formState: { errors, isSubmitting },
  } = useForm({ resolver: zodResolver(profileSchema), defaultValues: toForm(profile) });

  const submit = handleSubmit(async ({ fullName, phone }) => {
    try {
      const saved = await updateProfile({ fullName, phone: phone || undefined });
      queryClient.setQueryData(profileKey, saved);
      reset(toForm(saved));
      toast.success("Đã lưu hồ sơ");
    } catch (error) {
      showApiError(error, setError, ["fullName", "phone"]);
    }
  });

  return (
    <form method="post" onSubmit={submit} noValidate className="mt-4 flex flex-col gap-4">
      <Input label="Email" type="email" value={profile.email} disabled readOnly />
      <Input
        label="Họ tên"
        autoComplete="name"
        error={errors.fullName?.message}
        {...register("fullName")}
      />
      <Input
        label="Số điện thoại (không bắt buộc)"
        type="tel"
        autoComplete="tel"
        error={errors.phone?.message}
        {...register("phone")}
      />
      <FormAlert message={errors.root?.message} />
      <Button type="submit" loading={isSubmitting} className="self-start">
        Lưu hồ sơ
      </Button>
    </form>
  );
}
