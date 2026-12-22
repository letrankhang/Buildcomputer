"use client";

import { Toaster as Sonner } from "sonner";

export { toast } from "sonner";

export function Toaster() {
  return (
    <Sonner
      position="top-right"
      richColors
      closeButton
      containerAriaLabel="Thông báo"
      toastOptions={{ closeButtonAriaLabel: "Đóng" }}
    />
  );
}
