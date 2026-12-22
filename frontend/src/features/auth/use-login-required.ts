import { usePathname, useRouter } from "next/navigation";
import { useEffect } from "react";
import { useSession } from "@/lib/session";
import { loginPath } from "@/lib/next-path";

export function useLoginRequired() {
  const router = useRouter();
  const pathname = usePathname();
  const status = useSession((session) => session.status);

  useEffect(() => {
    if (status === "anonymous") {
      router.replace(loginPath(pathname));
    }
  }, [status, pathname, router]);

  return status === "authenticated";
}
