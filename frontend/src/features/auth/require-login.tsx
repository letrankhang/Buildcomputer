"use client";

import { Fragment, type ReactNode } from "react";
import { useSession } from "@/lib/session";
import { useLoginRequired } from "./use-login-required";

export function RequireLogin({ children }: { children: ReactNode }) {
  const loggedIn = useLoginRequired();
  const userId = useSession((session) => session.userId);

  if (!loggedIn) {
    return (
      <p role="status" className="text-ink-muted">
        Đang tải…
      </p>
    );
  }
  // Why: a form filled in for one account must not stay open for the next one.
  return <Fragment key={userId}>{children}</Fragment>;
}
