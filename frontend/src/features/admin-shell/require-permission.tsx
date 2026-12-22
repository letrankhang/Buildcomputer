"use client";

import type { ReactNode } from "react";
import { usePermissions } from "@/lib/session";
import { NoAccess } from "./no-access";

export function RequirePermission({ name, children }: { name: string; children: ReactNode }) {
  return usePermissions().includes(name) ? children : <NoAccess />;
}
