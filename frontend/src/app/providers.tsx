"use client";

import { QueryClientProvider } from "@tanstack/react-query";
import { type ReactNode, useEffect, useState } from "react";
import { Toaster } from "@/components/ui/toaster";
import { createQueryClient } from "@/lib/query-client";
import { followOtherTabs, restoreSession, useSession } from "@/lib/session";

export function Providers({ children }: { children: ReactNode }) {
  // One client per browser session; never shared between requests on the server.
  const [queryClient] = useState(createQueryClient);

  useEffect(() => {
    // Whoever uses this browser next must not see data loaded for the previous account.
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
