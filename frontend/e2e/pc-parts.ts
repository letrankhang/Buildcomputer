import type { APIRequestContext } from "@playwright/test";
import { adminApi } from "./admin-api";

const PARTS = {
  CPU: [
    "cpu",
    { socket: "AM5", cpu_series: "Ryzen 7000", tdp_w: 125, has_igpu: true, includes_cooler: true },
  ],
  MAINBOARD: [
    "mainboard",
    {
      socket: "AM5",
      chipset: "B650",
      supported_cpu_series: ["Ryzen 7000"],
      ddr: "DDR5",
      ram_slots: 4,
      max_ram_gb: 192,
      board_size: "ATX",
      m2_nvme_slots: 2,
      m2_sata_slots: 0,
      sata_ports: 4,
      pcie_x16_slots: 1,
    },
  ],
  RAM: ["ram", { ddr: "DDR5", form: "PC", capacity_gb: 32, modules: 2, speed_mhz: 6000 }],
  STORAGE: ["o-cung", { interface: "M.2 NVMe", size: "2280", capacity_gb: 1000 }],
  PSU: [
    "nguon-may-tinh",
    {
      power_w: 550,
      psu_size: "ATX",
      power_6pin: 0,
      power_8pin: 2,
      power_16pin: 0,
      sata_power: 4,
    },
  ],
  CASE: [
    "vo-may-tinh",
    {
      supported_board_sizes: ["ATX"],
      max_gpu_length_mm: 330,
      max_gpu_slots: 3,
      max_cooler_height_mm: 165,
      has_radiator_mount: false,
      supported_psu_sizes: ["ATX"],
    },
  ],
} satisfies Record<string, [string, object]>;

export type PartSlot = keyof typeof PARTS;

export async function createPart(
  request: APIRequestContext,
  baseURL: string | undefined,
  slot: PartSlot,
  mark: string,
  specs: object = {},
) {
  const [category, usual] = PARTS[slot];
  const { variantId } = await (
    await adminApi(request, baseURL)
  ).createProduct({
    sku: `${slot}-${mark}`,
    name: `${slot} ${mark}`,
    brand: `Hãng ${slot} ${mark}`,
    category,
    specs: { ...usual, ...specs },
    active: true,
    stock: 5,
  });
  return { slot, variantId, quantity: 1 };
}

export async function createCompletePc(
  request: APIRequestContext,
  baseURL: string | undefined,
  mark: string,
) {
  const items = [];
  for (const slot of Object.keys(PARTS) as PartSlot[]) {
    items.push(await createPart(request, baseURL, slot, mark));
  }
  return items;
}
