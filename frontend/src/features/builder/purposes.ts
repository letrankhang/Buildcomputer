import type { components } from "@/lib/api-types";

export type BuildTemplate = components["schemas"]["BuildTemplate"];
export type Purpose = BuildTemplate["purpose"];

export const PURPOSES: Record<Purpose, string> = {
  GAMING: "Chơi game",
  OFFICE: "Văn phòng",
  GRAPHICS: "Đồ họa",
  STREAMING: "Streaming",
};
