"use client";

import { QueryClientProvider } from "@tanstack/react-query";
import { type ReactNode, useEffect, useState } from "react";
import { Toaster } from "@/components/ui/toaster";
import { createQueryClient } from "@/lib/query-client";
import { followOtherTabs, restoreSession, useSession } from "@/lib/session";

export function Providers({ children }: { children: ReactNode }) {
  // Why: a client must never be shared between requests on the server.
  const [queryClient] = useState(createQueryClient);

  useEffect(() => {
    // Why: whoever uses this browser next must not see data of the previous account.
    const stopWatching = useSession.subscribe((now, before) => {
      if (before.userId !== null && now.userId !== before.userId) {
        queryClient.getMutationCache().clear();
        void queryClient.resetQueries();
      }
    });
    const stopFollowing = followOtherTabs();
    void restoreSession();
    return () => {
      stopWatching();
      stopFollowing();
    };
  }, [queryClient]);

  return (
    <QueryClientProvider client={queryClient}>
      {children}
      <Toaster />
    </QueryClientProvider>
  );
}
