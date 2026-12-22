import { useQueryClient } from "@tanstack/react-query";
import { useEffect } from "react";
import { followOtherTabs, restoreSession, useSession } from "./session";

export function useSessionSync() {
  const queryClient = useQueryClient();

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
}
