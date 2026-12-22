import { create } from "zustand";

export const MAX_COMPARED = 4;

export type Compared = { id: number; group: number; name: string };

export const useCompareList = create<{ products: Compared[] }>(() => ({ products: [] }));

export const comparePath = (ids: number[]) => `/so-sanh?${ids.map((id) => `ids=${id}`).join("&")}`;

export function clearCompareList() {
  useCompareList.setState({ products: [] });
}

export function toggleCompared(product: Compared): string | undefined {
  const { products } = useCompareList.getState();
  if (products.some(({ id }) => id === product.id)) {
    useCompareList.setState({ products: products.filter(({ id }) => id !== product.id) });
    return undefined;
  }
  if (products.length >= MAX_COMPARED) {
    return `Chỉ so sánh được tối đa ${MAX_COMPARED} sản phẩm. Hãy bỏ bớt một sản phẩm.`;
  }
  if (products.some(({ group }) => group !== product.group)) {
    return "Chỉ so sánh được các sản phẩm cùng danh mục. Hãy bỏ danh sách đang so sánh trước.";
  }
  useCompareList.setState({ products: [...products, product] });
  return undefined;
}
