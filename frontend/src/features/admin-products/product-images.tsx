"use client";

import { useMutation, useQueryClient } from "@tanstack/react-query";
import Image from "next/image";
import { type ChangeEvent, useId } from "react";
import { Button } from "@/components/ui/button";
import { ConfirmDelete } from "@/components/ui/confirm-delete";
import { FormAlert } from "@/components/ui/form-alert";
import { errorMessage } from "@/lib/form-error";
import { addImage, deleteImage, orderImages, type Product, productKey } from "./api";

const MAX_BYTES = 5 * 1024 * 1024;

async function uploadAll(productId: number, files: File[]) {
  const failed: string[] = [];
  for (const file of files) {
    if (file.size > MAX_BYTES) {
      failed.push(`${file.name}: ảnh lớn hơn 5 MB`);
      continue;
    }
    try {
      await addImage(productId, file);
    } catch (error) {
      failed.push(`${file.name}: ${errorMessage(error)}`);
    }
  }
  return failed;
}

export function ProductImages({ product }: { product: Product }) {
  const inputId = useId();
  const queryClient = useQueryClient();
  const refresh = () => queryClient.invalidateQueries({ queryKey: productKey(product.id) });
  const upload = useMutation({
    mutationFn: (files: File[]) => uploadAll(product.id, files),
    onSettled: refresh,
  });
  const order = useMutation({
    mutationFn: (ids: number[]) => orderImages(product.id, ids),
    onSettled: refresh,
  });
  const ids = product.images.map(({ id }) => id);

  function choose(event: ChangeEvent<HTMLInputElement>) {
    const files = [...(event.target.files ?? [])];
    event.target.value = "";
    if (files.length > 0) {
      upload.mutate(files);
    }
  }

  function moveForward(index: number) {
    order.mutate(ids.with(index - 1, ids[index]!).with(index, ids[index - 1]!));
  }

  return (
    <section aria-labelledby="images" className="mt-10">
      <h2 id="images" className="text-xl font-semibold">
        Ảnh
      </h2>
      <p id={`${inputId}-help`} className="mt-1 text-sm text-ink-muted">
        Ảnh đầu tiên là ảnh đại diện. Nhận JPEG và PNG, mỗi ảnh tối đa 5 MB, tối đa 20 ảnh.
      </p>
      <label htmlFor={inputId} className="mt-3 block text-sm font-medium">
        Tải ảnh lên
      </label>
      <input
        id={inputId}
        type="file"
        multiple
        accept="image/jpeg,image/png"
        aria-describedby={`${inputId}-help`}
        disabled={upload.isPending}
        onChange={choose}
        className="mt-1.5 block w-full rounded-control border border-line-strong bg-surface p-2"
      />
      <p role="status" className="mt-2 text-sm">
        {upload.isPending && "Đang tải ảnh lên…"}
      </p>
      <FormAlert
        message={
          upload.data?.length
            ? upload.data.join("; ")
            : order.error
              ? errorMessage(order.error)
              : undefined
        }
      />
      <ul className="mt-3 grid grid-cols-2 gap-4 sm:grid-cols-3 lg:grid-cols-4">
        {product.images.map((image, index) => (
          <li key={image.id} className="flex flex-col gap-2">
            <Image
              src={image.smallUrl}
              alt={`Ảnh ${index + 1} của ${product.name}`}
              width={400}
              height={400}
              unoptimized
              className="aspect-square w-full rounded-control border border-line bg-white object-contain"
            />
            <span className="flex flex-wrap gap-2">
              {index > 0 && (
                <Button
                  variant="secondary"
                  size="sm"
                  aria-label={`Đưa ảnh ${index + 1} lên trước`}
                  disabled={order.isPending}
                  onClick={() => moveForward(index)}
                >
                  Lên trước
                </Button>
              )}
              <ConfirmDelete
                name={`ảnh ${index + 1}`}
                onDelete={async () => {
                  await deleteImage(image.id);
                  await refresh();
                }}
              />
            </span>
          </li>
        ))}
      </ul>
    </section>
  );
}
