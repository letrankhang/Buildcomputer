import { useRouter } from "next/navigation";
import { useEffect } from "react";
import { useSession } from "@/lib/session";
import { nextPath } from "@/lib/next-path";

export function useLeaveWhenLoggedIn() {
  const router = useRouter();
  const authenticated = useSession((session) => session.status === "authenticated");

  useEffect(() => {
    if (authenticated) {
      router.replace(nextPath(window.location.search, window.location.origin));
    }
  }, [authenticated, router]);
}
