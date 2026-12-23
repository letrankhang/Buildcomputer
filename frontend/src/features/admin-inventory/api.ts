import type { components } from "@/lib/api-types";
import { http } from "@/lib/http";

type Schemas = components["schemas"];
export type Stock = Schemas["StockResponse"];
export type Supplier = Schemas["SupplierResponse"];
export type StockDocument = Schemas["DocumentResponse"];
export type DocumentRequest = Schemas["DocumentRequest"];
export type DocumentType = StockDocument["type"];
export type DocumentStatus = StockDocument["status"];

export const stockKey = ["admin", "stock"];
export const documentsKey = ["admin", "stock-documents"];
export const documentKey = (id: number) => [...documentsKey, id];
export const suppliersKey = ["admin", "suppliers"];

type Params = Record<string, string | number | boolean>;

async function getPage<T>(path: string, params: Params): Promise<T> {
  const filled = Object.fromEntries(Object.entries(params).filter(([, value]) => value !== ""));
  return (await http.get<T>(path, { params: filled })).data;
}

export const getStocks = (params: Params) =>
  getPage<Schemas["PageResponseStockResponse"]>("/admin/stocks", params);

export const getMovements = (params: Params) =>
  getPage<Schemas["PageResponseMovementResponse"]>("/admin/stock-movements", params);

export const getDocuments = (params: Params) =>
  getPage<Schemas["PageResponseDocumentSummary"]>("/admin/stock-documents", params);

export const onHandAt = (stock: Stock, warehouseId: number) =>
  stock.warehouses.find((place) => place.warehouseId === warehouseId)?.onHand ?? 0;

export async function setThreshold(variantId: number, lowThreshold: number): Promise<void> {
  await http.put(`/admin/stocks/${variantId}/threshold`, { lowThreshold });
}

export async function getDocument(id: number): Promise<StockDocument> {
  return (await http.get<StockDocument>(`/admin/stock-documents/${id}`)).data;
}

export async function saveDocument(
  id: number | undefined,
  body: DocumentRequest,
): Promise<StockDocument> {
  const saved =
    id === undefined
      ? await http.post<StockDocument>("/admin/stock-documents", body)
      : await http.put<StockDocument>(`/admin/stock-documents/${id}`, body);
  return saved.data;
}

export async function saveTransfer(
  id: number | undefined,
  body: Schemas["TransferRequest"],
): Promise<StockDocument> {
  const saved =
    id === undefined
      ? await http.post<StockDocument>("/admin/stock-transfers", body)
      : await http.put<StockDocument>(`/admin/stock-transfers/${id}`, body);
  return saved.data;
}

export async function saveWarehouse(
  id: number | undefined,
  body: Schemas["WarehouseRequest"],
): Promise<void> {
  if (id === undefined) {
    await http.post("/admin/warehouses", body);
  } else {
    await http.put(`/admin/warehouses/${id}`, body);
  }
}

export async function closeDocument(
  { id, version }: StockDocument,
  action: "approve" | "cancel",
): Promise<StockDocument> {
  return (await http.post<StockDocument>(`/admin/stock-documents/${id}/${action}`, { version }))
    .data;
}

export async function getSuppliers(): Promise<Supplier[]> {
  return (await http.get<Supplier[]>("/admin/suppliers")).data;
}

export async function saveSupplier(
  id: number | undefined,
  body: Schemas["SupplierRequest"],
): Promise<void> {
  if (id === undefined) {
    await http.post("/admin/suppliers", body);
  } else {
    await http.put(`/admin/suppliers/${id}`, body);
  }
}

export async function deleteSupplier(id: number): Promise<void> {
  await http.delete(`/admin/suppliers/${id}`);
}
