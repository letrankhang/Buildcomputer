"use client";

import { QueryClientProvider } from "@tanstack/react-query";
import { type ReactNode, useState } from "react";
import { Toaster } from "@/components/ui/toaster";
import { createQueryClient } from "@/lib/query-client";
import { useSessionSync } from "@/lib/use-session-sync";

export function Providers({ children }: { children: ReactNode }) {
  // Why: a client must never be shared between requests on the server.
  const [queryClient] = useState(createQueryClient);

  return (
    <QueryClientProvider client={queryClient}>
      <SessionSync />
      {children}
      <Toaster />
    </QueryClientProvider>
  );
}

function SessionSync() {
  useSessionSync();
  return null;
}
