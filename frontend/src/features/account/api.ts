import type { components } from "@/lib/api-types";
import { http } from "@/lib/http";

type Schemas = components["schemas"];
export type Profile = Schemas["ProfileResponse"];
export type Address = Schemas["AddressResponse"];
export type AddressInput = Schemas["AddressRequest"];

export const profileKey = ["me", "profile"];
export const addressesKey = ["me", "addresses"];

export async function getProfile(): Promise<Profile> {
  return (await http.get<Profile>("/me")).data;
}

export async function updateProfile(body: Schemas["UpdateProfileRequest"]): Promise<Profile> {
  return (await http.patch<Profile>("/me", body)).data;
}

export async function getAddresses(): Promise<Address[]> {
  return (await http.get<Address[]>("/me/addresses")).data;
}

export async function saveAddress(id: number | undefined, body: AddressInput): Promise<void> {
  if (id === undefined) {
    await http.post("/me/addresses", body);
  } else {
    await http.put(`/me/addresses/${id}`, body);
  }
}

export async function deleteAddress(id: number): Promise<void> {
  await http.delete(`/me/addresses/${id}`);
}
