import type { components } from "@/lib/api-types";
import { http } from "@/lib/http";

type Schemas = components["schemas"];
export type Category = Schemas["CategoryResponse"];
export type Brand = Schemas["BrandResponse"];
export type Spec = Schemas["SpecResponse"];
export type SpecType = Spec["type"];

export const categoriesKey = ["admin", "categories"];
export const brandsKey = ["admin", "brands"];
export const specsKey = ["admin", "specs"];

type Path = "categories" | "brands" | "spec-definitions";

async function save(path: Path, id: number | undefined, body: unknown): Promise<void> {
  if (id === undefined) {
    await http.post(`/admin/${path}`, body);
  } else {
    await http.put(`/admin/${path}/${id}`, body);
  }
}

export async function remove(path: Path, id: number): Promise<void> {
  await http.delete(`/admin/${path}/${id}`);
}

export async function getCategories(): Promise<Category[]> {
  return (await http.get<Category[]>("/admin/categories")).data;
}

export const saveCategory = (id: number | undefined, body: Schemas["CategoryRequest"]) =>
  save("categories", id, body);

export async function getBrands(): Promise<Brand[]> {
  return (await http.get<Brand[]>("/admin/brands")).data;
}

export const saveBrand = (id: number | undefined, body: Schemas["BrandRequest"]) =>
  save("brands", id, body);

export async function getSpecs(categoryId: number): Promise<Spec[]> {
  return (await http.get<Spec[]>("/admin/spec-definitions", { params: { categoryId } })).data;
}

export const createSpec = (body: Schemas["CreateSpecRequest"]) =>
  save("spec-definitions", undefined, body);

export const updateSpec = (id: number, body: Schemas["SpecRequest"]) =>
  save("spec-definitions", id, body);
