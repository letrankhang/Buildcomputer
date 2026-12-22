import type { components } from "@/lib/api-types";
import { http } from "@/lib/http";
import type { Order } from "@/lib/orders";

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

export async function removeAssembly(id: number): Promise<Cart> {
  return (await http.delete<Cart>(`/cart/assemblies/${id}`)).data;
}

export async function getQuote(province: string): Promise<Schemas["ShippingQuote"]> {
  return (await http.get<Schemas["ShippingQuote"]>("/shipping/quote", { params: { province } }))
    .data;
}

export async function previewOrder(
  body: Schemas["PreviewRequest"],
): Promise<Schemas["OrderPreview"]> {
  return (await http.post<Schemas["OrderPreview"]>("/orders/preview", body)).data;
}

export async function placeOrder(key: string, body: Schemas["PlaceOrderRequest"]): Promise<Order> {
  const headers = { "Idempotency-Key": key };
  return (await http.post<Order>("/orders", body, { headers })).data;
}
