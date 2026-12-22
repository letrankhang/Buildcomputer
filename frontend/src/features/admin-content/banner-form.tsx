"use client";

import { zodResolver } from "@hookform/resolvers/zod";
import { useQueryClient } from "@tanstack/react-query";
import { useForm } from "react-hook-form";
import { Button } from "@/components/ui/button";
import { Checkbox } from "@/components/ui/checkbox";
import { FormAlert } from "@/components/ui/form-alert";
import { Input } from "@/components/ui/input";
import { toast } from "@/components/ui/toaster";
import { errorMessage, showApiError } from "@/lib/form-error";
import { toLocalInput } from "@/lib/format";
import { type Banner, bannersKey, saveBanner, sendImage } from "./api";
import { ImageInput } from "./image-input";
import { bannerSchema } from "./schema";

export function BannerForm({ banner, onSaved }: { banner?: Banner; onSaved: () => void }) {
  const queryClient = useQueryClient();
  const {
    register,
    handleSubmit,
    setError,
    formState: { errors, isSubmitting },
  } = useForm({
    resolver: zodResolver(bannerSchema),
    defaultValues: {
      title: banner?.title ?? "",
      link: banner?.link ?? "/khuyen-mai",
      position: String(banner?.position ?? 1),
      active: banner?.active ?? true,
      startsAt: banner?.startsAt ? toLocalInput(banner.startsAt) : "",
      endsAt: banner?.endsAt ? toLocalInput(banner.endsAt) : "",
      image: undefined,
    },
  });

  const submit = handleSubmit(async ({ image, ...values }) => {
    let id: number;
    try {
      id = await saveBanner(banner?.id, values);
    } catch (error) {
      showApiError(error, setError, ["title", "link", "position"]);
      return;
    }
    toast.success("Đã lưu banner");
    if (image) {
      try {
        await sendImage(`banners/${id}/image`, image);
      } catch (error) {
        toast.error(`Chưa lưu được ảnh: ${errorMessage(error)}`);
      }
    }
    await queryClient.invalidateQueries({ queryKey: bannersKey });
    onSaved();
  });

  return (
    <form method="post" onSubmit={submit} noValidate className="flex flex-col gap-4">
      <Input
        label="Tên banner, đọc cho người không xem được ảnh"
        error={errors.title?.message}
        {...register("title")}
      />
      <Input label="Mở trang" error={errors.link?.message} {...register("link")} />
      <Input
        label="Thứ tự"
        inputMode="numeric"
        error={errors.position?.message}
        {...register("position")}
      />
      <div className="grid gap-4 sm:grid-cols-2">
        <Input
          label="Bắt đầu (không bắt buộc)"
          type="datetime-local"
          error={errors.startsAt?.message}
          {...register("startsAt")}
        />
        <Input
          label="Kết thúc (không bắt buộc)"
          type="datetime-local"
          error={errors.endsAt?.message}
          {...register("endsAt")}
        />
      </div>
      <ImageInput
        label={banner?.imageUrl ? "Đổi ảnh" : "Ảnh"}
        error={errors.image?.message}
        {...register("image")}
      />
      <Checkbox label="Đang bật" {...register("active")} />
      <FormAlert message={errors.root?.message} />
      <Button type="submit" loading={isSubmitting} className="self-start">
        Lưu banner
      </Button>
    </form>
  );
}
