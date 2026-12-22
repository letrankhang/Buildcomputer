import type { components } from "@/lib/api-types";
import { http } from "@/lib/http";

type Schemas = components["schemas"];

export async function startRegistration(form: Schemas["RegisterRequest"]): Promise<void> {
  await http.post("/auth/register", form);
}

export async function forgotPassword(email: string): Promise<void> {
  await http.post("/auth/password/forgot", { email });
}

export async function resetPassword(body: Schemas["ResetPasswordRequest"]): Promise<void> {
  await http.post("/auth/password/reset", body);
}
