import type { components } from "./api-types";
import { http } from "./http";

export type Warehouse = components["schemas"]["WarehouseResponse"];

export const warehousesKey = ["admin", "warehouses"];

export async function getWarehouses(): Promise<Warehouse[]> {
  return (await http.get<Warehouse[]>("/admin/warehouses")).data;
}
