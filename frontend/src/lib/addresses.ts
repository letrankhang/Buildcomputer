import type { components } from "./api-types";
import { http } from "./http";

export type Address = components["schemas"]["AddressResponse"];

export const addressesKey = ["me", "addresses"];

export async function getAddresses(): Promise<Address[]> {
  return (await http.get<Address[]>("/me/addresses")).data;
}
