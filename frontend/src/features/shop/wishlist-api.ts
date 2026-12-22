import type { components } from "@/lib/api-types";
import { http } from "@/lib/http";

type Card = components["schemas"]["ProductCard"];

export const wishlistKey = (userId: string | null) => ["wishlist", userId];

export async function getWishlist(): Promise<Card[]> {
  return (await http.get<Card[]>("/wishlist")).data;
}

export async function setWished(productId: number, wished: boolean): Promise<Card[]> {
  const path = `/wishlist/${productId}`;
  return (await (wished ? http.put<Card[]>(path) : http.delete<Card[]>(path))).data;
}
