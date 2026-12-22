import type { components } from "@/lib/api-types";
import { http } from "@/lib/http";

type AuditPage = components["schemas"]["PageResponseAuditEntryResponse"];
export type AuditEntry = components["schemas"]["AuditEntryResponse"];

export type AuditFilter = {
  actor: string;
  action: string;
  from: string;
  to: string;
  page: number;
};

export async function getAuditLog({ from, to, ...filter }: AuditFilter): Promise<AuditPage> {
  const params = { ...filter, ...(from && { from }), ...(to && { to }) };
  return (await http.get<AuditPage>("/admin/audit-logs", { params })).data;
}
