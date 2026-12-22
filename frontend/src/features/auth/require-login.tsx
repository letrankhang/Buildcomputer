"use client";

import { usePathname, useRouter } from "next/navigation";
import { Fragment, type ReactNode, useEffect } from "react";
import { useSession } from "@/lib/session";
import { loginPath } from "./next-path";

export function RequireLogin({ children }: { children: ReactNode }) {
  const router = useRouter();
  const pathname = usePathname();
  const status = useSession((session) => session.status);
  const userId = useSession((session) => session.userId);

  useEffect(() => {
    if (status === "anonymous") {
      router.replace(loginPath(pathname));
    }
  }, [status, pathname, router]);

  if (status !== "authenticated") {
    return (
      <p role="status" className="text-ink-muted">
        Đang tải…
      </p>
    );
  }
  // Why: a form filled in for one account must not stay open for the next one.
  return <Fragment key={userId}>{children}</Fragment>;
}
