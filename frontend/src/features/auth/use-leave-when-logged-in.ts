import { useRouter } from "next/navigation";
import { useEffect } from "react";
import { useSession } from "@/lib/session";

export function useLeaveWhenLoggedIn() {
  const router = useRouter();
  const authenticated = useSession((session) => session.status === "authenticated");

  useEffect(() => {
    if (authenticated) {
      router.replace("/");
    }
  }, [authenticated, router]);
}
