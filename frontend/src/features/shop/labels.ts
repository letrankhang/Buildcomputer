import type { components } from "@/lib/api-types";

type Availability = components["schemas"]["ProductCard"]["availability"];

export const AVAILABILITY: Record<Availability, string> = {
  IN_STOCK: "Còn hàng",
  OUT_OF_STOCK: "Hết hàng",
  COMING_SOON: "Sắp về",
};
