"use client";

import { useMutation } from "@tanstack/react-query";
import { errorMessage } from "@/lib/form-error";
import { Button } from "./ui/button";
import { FormAlert } from "./ui/form-alert";

type DownloadButtonProps = {
  label: string;
  fileName: string;
  getFile: () => Promise<Blob>;
  size?: "sm";
};

export function DownloadButton({ label, fileName, getFile, size }: DownloadButtonProps) {
  const download = useMutation({
    mutationFn: getFile,
    onSuccess: (file) => {
      const link = document.createElement("a");
      link.href = URL.createObjectURL(file);
      link.download = fileName;
      link.click();
      URL.revokeObjectURL(link.href);
    },
  });
  return (
    <>
      <Button
        variant="secondary"
        size={size}
        loading={download.isPending}
        onClick={() => download.mutate()}
      >
        {label}
      </Button>
      <FormAlert message={download.error ? errorMessage(download.error) : undefined} />
    </>
  );
}
