"use client";

import { useQuery, useQueryClient } from "@tanstack/react-query";
import Image from "next/image";
import { useState } from "react";
import { Button } from "@/components/ui/button";
import { ConfirmDelete } from "@/components/ui/confirm-delete";
import { Dialog, DialogContent, DialogTrigger } from "@/components/ui/dialog";
import { LoadError } from "@/components/ui/load-error";
import { formatDateTime } from "@/lib/format";
import { type Banner, bannersKey, getBanners, remove } from "./api";
import { BannerForm } from "./banner-form";

export function AdminBanners() {
  const queryClient = useQueryClient();
  const banners = useQuery({ queryKey: bannersKey, queryFn: getBanners });
  return (
    <div className="max-w-3xl">
      <div className="flex flex-wrap items-center justify-between gap-3">
        <h1 className="text-2xl font-semibold">Banner trang chủ</h1>
        <BannerDialog title="Thêm banner" />
      </div>
      <p className="mt-2 text-ink-muted">
        Trang chủ hiện tối đa 5 banner đang bật, có ảnh và trong thời gian chạy, số thứ tự nhỏ đứng
        trước.
      </p>
      {banners.error && <LoadError error={banners.error} retry={() => void banners.refetch()} />}
      {banners.data?.length === 0 && <p className="mt-6">Chưa có banner nào.</p>}
      <ul className="mt-6 flex flex-col gap-4">
        {banners.data?.map((banner) => (
          <li key={banner.id} className="rounded-panel bg-surface-muted p-5 sm:p-7">
            {banner.imageUrl ? (
              <Image
                src={banner.imageUrl}
                alt=""
                width={800}
                height={300}
                className="aspect-[8/3] w-full max-w-md rounded-control object-cover"
              />
            ) : (
              <p className="text-danger">Chưa có ảnh nên chưa hiện</p>
            )}
            <h2 className="mt-2 font-semibold wrap-anywhere">{banner.title}</h2>
            <p className="text-sm wrap-anywhere text-ink-muted">{describe(banner)}</p>
            <div className="mt-3 flex gap-2">
              <BannerDialog title={`Sửa ${banner.title}`} banner={banner} />
              <ConfirmDelete
                name={banner.title}
                onDelete={async () => {
                  await remove("banners", banner.id);
                  await queryClient.invalidateQueries({ queryKey: bannersKey });
                }}
              />
            </div>
          </li>
        ))}
      </ul>
    </div>
  );
}

function describe({ position, active, link, startsAt, endsAt }: Banner) {
  return [
    `Thứ tự ${position}`,
    active ? "đang bật" : "đang tắt",
    `mở ${link}`,
    startsAt && `từ ${formatDateTime(startsAt)}`,
    endsAt && `đến ${formatDateTime(endsAt)}`,
  ]
    .filter(Boolean)
    .join(", ");
}

function BannerDialog({ title, banner }: { title: string; banner?: Banner }) {
  const [open, setOpen] = useState(false);
  return (
    <Dialog open={open} onOpenChange={setOpen}>
      <DialogTrigger asChild>
        <Button size="sm" variant={banner ? "secondary" : "primary"}>
          {title}
        </Button>
      </DialogTrigger>
      <DialogContent title={title} description="Ảnh nên có tỉ lệ 8:3, ví dụ 1600 x 600.">
        <BannerForm banner={banner} onSaved={() => setOpen(false)} />
      </DialogContent>
    </Dialog>
  );
}
