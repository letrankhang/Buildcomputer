import type { components } from "@/lib/api-types";
import { inTreeOrder } from "@/lib/categories";
import { http } from "@/lib/http";

type Schemas = components["schemas"];
export type Product = Schemas["ProductResponse"];
export type Variant = Schemas["VariantResponse"];
export type Spec = Schemas["SpecResponse"];
type Category = Schemas["CategoryResponse"];
type Brand = Schemas["BrandResponse"];
type ProductPage = Schemas["PageResponseProductSummary"];
type VariantRequest = Schemas["VariantRequest"];

export type ProductFilter = { q: string; categoryId: string; active: string; page: number };

export const productsKey = ["admin", "products"];
export const productKey = (id: number) => ["admin", "product", id];
export const categoriesKey = ["admin", "categories"];
export const brandsKey = ["admin", "brands"];
export const specsKey = (categoryId: number) => ["admin", "specs", categoryId];

export async function getProducts(filter: ProductFilter): Promise<ProductPage> {
  const params = Object.fromEntries(Object.entries(filter).filter(([, value]) => value !== ""));
  return (await http.get<ProductPage>("/admin/products", { params })).data;
}

export async function getProduct(id: number): Promise<Product> {
  return (await http.get<Product>(`/admin/products/${id}`)).data;
}

export async function getCategories(): Promise<Category[]> {
  return inTreeOrder((await http.get<Category[]>("/admin/categories")).data);
}

export async function getBrands(): Promise<Brand[]> {
  return (await http.get<Brand[]>("/admin/brands")).data;
}

export async function getSpecs(categoryId: number): Promise<Spec[]> {
  return (await http.get<Spec[]>("/admin/spec-definitions", { params: { categoryId } })).data;
}

export async function saveProduct(
  id: number | undefined,
  body: Schemas["ProductRequest"],
): Promise<Product> {
  const saved =
    id === undefined
      ? await http.post<Product>("/admin/products", body)
      : await http.put<Product>(`/admin/products/${id}`, body);
  return saved.data;
}

export async function deleteProduct(id: number): Promise<void> {
  await http.delete(`/admin/products/${id}`);
}

export async function createVariant(productId: number, body: VariantRequest): Promise<void> {
  await http.post(`/admin/products/${productId}/variants`, body);
}

export async function updateVariant(id: number, body: VariantRequest): Promise<void> {
  await http.put(`/admin/variants/${id}`, body);
}

export async function deleteVariant(id: number): Promise<void> {
  await http.delete(`/admin/variants/${id}`);
}

export async function addImage(productId: number, file: File): Promise<void> {
  const body = new FormData();
  body.set("file", file);
  await http.post(`/admin/products/${productId}/images`, body, { timeout: 60_000 });
}

export async function orderImages(productId: number, ids: number[]): Promise<void> {
  await http.put(`/admin/products/${productId}/images/order`, { ids });
}

export async function deleteImage(id: number): Promise<void> {
  await http.delete(`/admin/images/${id}`);
}
