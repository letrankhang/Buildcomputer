import type { components } from "@/lib/api-types";
import { http } from "@/lib/http";

type Schemas = components["schemas"];
export type Account = Schemas["AccountResponse"];
export type AccessOptions = Schemas["AccessOptions"];
type AccountPage = Schemas["PageResponseAccountSummary"];

export type UserFilter = { q: string; role: string; locked: string; page: number };

export const usersKey = ["admin", "users"];
export const userKey = (id: number) => ["admin", "user", id];
export const optionsKey = ["admin", "access-options"];

export async function getUsers({ locked, ...filter }: UserFilter): Promise<AccountPage> {
  const params = { ...filter, ...(locked && { locked }) };
  return (await http.get<AccountPage>("/admin/users", { params })).data;
}

export async function getUser(id: number): Promise<Account> {
  return (await http.get<Account>(`/admin/users/${id}`)).data;
}

export async function getOptions(): Promise<AccessOptions> {
  return (await http.get<AccessOptions>("/admin/access-options")).data;
}

export async function createStaff(body: Schemas["CreateStaffRequest"]): Promise<Account> {
  return (await http.post<Account>("/admin/users", body)).data;
}

export async function updateUser(
  id: number,
  body: Schemas["UpdateAccountRequest"],
): Promise<Account> {
  return (await http.patch<Account>(`/admin/users/${id}`, body)).data;
}

export async function setLocked(id: number, locked: boolean): Promise<Account> {
  return (await http.put<Account>(`/admin/users/${id}/lock`, { locked })).data;
}

export async function setPermissions(id: number, permissions: string[]): Promise<Account> {
  return (await http.put<Account>(`/admin/users/${id}/permissions`, { permissions })).data;
}
