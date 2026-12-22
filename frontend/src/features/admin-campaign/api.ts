import type { components } from "@/lib/api-types";
import { http } from "@/lib/http";

type Schemas = components["schemas"];
export type Campaign = Schemas["EmailCampaign"];
type CampaignList = Schemas["CampaignList"];

export const campaignsKey = ["admin", "campaigns"];

export async function getCampaigns(page: number): Promise<CampaignList> {
  return (await http.get<CampaignList>("/admin/campaigns", { params: { page } })).data;
}

export async function saveCampaign(
  id: number | undefined,
  body: Schemas["CampaignRequest"],
): Promise<void> {
  await (id === undefined
    ? http.post("/admin/campaigns", body)
    : http.put(`/admin/campaigns/${id}`, body));
}

export async function changeCampaign(id: number, step: "test" | "send" | "stop"): Promise<void> {
  await http.post(`/admin/campaigns/${id}/${step}`, undefined, { timeout: 60_000 });
}
