"use client";

import { Toaster as Sonner } from "sonner";

export { toast } from "sonner";

export function Toaster() {
  return (
    <Sonner
      position="bottom-right"
      offset={{ bottom: 88 }}
      mobileOffset={{ bottom: 88 }}
      richColors
      closeButton
      containerAriaLabel="Thông báo"
      toastOptions={{ closeButtonAriaLabel: "Đóng" }}
    />
  );
}
