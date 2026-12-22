import type { components } from "@/lib/api-types";
import { http } from "@/lib/http";

type Schemas = components["schemas"];
export type Cart = Schemas["CartResponse"];
export type CartLine = Schemas["CartLine"];

export async function getCart(): Promise<Cart> {
  return (await http.get<Cart>("/cart")).data;
}

export async function mergeGuestCart(): Promise<Schemas["MergeResponse"]> {
  return (await http.post<Schemas["MergeResponse"]>("/cart/merge")).data;
}

export async function addToCart(variantId: number, quantity: number): Promise<Cart> {
  return (await http.post<Cart>("/cart/items", { variantId, quantity })).data;
}

export async function setQuantity(variantId: number, quantity: number): Promise<Cart> {
  return (await http.put<Cart>(`/cart/items/${variantId}`, { quantity })).data;
}

export async function removeFromCart(variantId: number): Promise<Cart> {
  return (await http.delete<Cart>(`/cart/items/${variantId}`)).data;
}

export async function getQuote(province: string): Promise<Schemas["ShippingQuote"]> {
  return (await http.get<Schemas["ShippingQuote"]>("/shipping/quote", { params: { province } }))
    .data;
}
