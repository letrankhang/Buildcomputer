import { type APIRequestContext, expect } from "@playwright/test";

type Item = { id: number; slug: string; version: number };
type NewProduct = {
  sku: string;
  name: string;
  brand: string;
  category: string;
  specs?: object;
  listPrice?: number;
  salePrice?: number;
  description?: string;
  active?: boolean;
  picture?: Buffer;
  stock?: number;
};

export async function adminApi(request: APIRequestContext, baseURL = "") {
  const origin = { Origin: baseURL };
  const login = await request.post("/api/v1/auth/login", {
    data: { email: process.env.ADMIN_EMAIL, password: process.env.ADMIN_PASSWORD },
    headers: origin,
  });
  expect(login.ok()).toBe(true);
  const headers = { ...origin, Authorization: `Bearer ${(await login.json()).accessToken}` };

  async function send(method: string, path: string, options: object = {}): Promise<Item> {
    const response = await request.fetch(`/api/v1/admin/${path}`, { method, headers, ...options });
    expect(response.ok(), await response.text()).toBe(true);
    return response.json();
  }

  async function createProduct(product: NewProduct) {
    const list = await request.get("/api/v1/admin/categories", { headers });
    const category = (await list.json()).find(({ slug }: Item) => slug === product.category);
    const brand = await send("POST", "brands", { data: { name: product.brand, active: true } });
    const form = {
      categoryId: category.id,
      brandId: brand.id,
      name: product.name,
      description: product.description ?? "",
      warrantyMonths: 24,
      warrantyPolicy: "",
      active: false,
    };
    const { id } = await send("POST", "products", { data: form });
    const variant = await send("POST", `products/${id}/variants`, {
      data: {
        sku: product.sku,
        name: "",
        specs: product.specs ?? {},
        listPrice: product.listPrice ?? 1_000_000,
        ...(product.salePrice && {
          salePrice: product.salePrice,
          saleFrom: new Date(Date.now() - 3_600_000).toISOString(),
          saleUntil: new Date(Date.now() + 86_400_000).toISOString(),
        }),
        position: 1,
        active: true,
      },
    });
    if (product.picture) {
      const file = { name: "anh.png", mimeType: "image/png", buffer: product.picture };
      await send("POST", `products/${id}/images`, { multipart: { file } });
    }
    if (product.stock) {
      const supplier = await send("POST", "suppliers", {
        data: { name: product.brand, phone: "", email: "", address: "", note: "", active: true },
      });
      const line = { variantId: variant.id, quantity: product.stock, unitCost: 1000, serials: [] };
      const receipt = await send("POST", "stock-documents", {
        data: { type: "RECEIPT", supplierId: supplier.id, reason: "", lines: [line] },
      });
      const { version } = receipt;
      await send("POST", `stock-documents/${receipt.id}/approve`, { data: { version } });
    }
    async function change(values: object): Promise<Item> {
      const { version } = await send("GET", `products/${id}`);
      return send("PUT", `products/${id}`, { data: { ...form, ...values, version } });
    }
    return {
      change,
      variantId: variant.id,
      saved: product.active ? await change({ active: true }) : undefined,
    };
  }

  async function deliverEverywhereButCaoBang(provinces: string[]) {
    const served = provinces.filter((province) => province !== "CAO_BANG");
    const rates = served.map((province) => ({ province, fee: 30_000 }));
    const saved = await request.put("/api/v1/admin/shipping-rates", { headers, data: { rates } });
    expect(saved.ok()).toBe(true);
  }

  async function openShop() {
    const { version } = await send("GET", "settings");
    const bank = { bankName: "E2E-Bank", bankAccount: "0123456789", bankOwner: "CUA HANG E2E" };
    const contact = { name: "Buildcomputer", hotline: "", email: "", address: "" };
    await send("PUT", "settings", {
      data: { ...contact, ...bank, transferHours: 24, assemblyFee: 500_000, version },
    });
  }

  async function revenueToday(): Promise<number> {
    return (await (await request.get("/api/v1/admin/dashboard", { headers })).json()).revenueToday;
  }

  async function completeOrder(code: string, serials: Record<number, string[]>) {
    const step = (name: string, data?: object) =>
      send("POST", `orders/${code}/${name}`, data && { data });
    await step("confirm");
    await step("ship", { tracking: { carrier: "GHN", trackingCode: "E2E-1" }, serials });
    await step("payment", { note: "" });
    await step("complete");
  }

  const createTemplate = (name: string, purpose: string, items: object[]) =>
    send("POST", "build-templates", { data: { name, purpose, items } });

  return {
    completeOrder,
    createTemplate,
    revenueToday,
    openShop,
    createProduct,
    deliverEverywhereButCaoBang,
  };
}
