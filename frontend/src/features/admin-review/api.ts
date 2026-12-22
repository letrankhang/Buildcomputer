import type { components } from "@/lib/api-types";
import { http } from "@/lib/http";

type Schemas = components["schemas"];
export type AdminReview = Schemas["AdminReview"];
export type ReviewStatus = AdminReview["status"];
type ReviewPage = Schemas["PageResponseAdminReview"];

export const reviewsKey = ["admin", "reviews"];

export async function getReviews(status: ReviewStatus, page: number): Promise<ReviewPage> {
  return (await http.get<ReviewPage>("/admin/reviews", { params: { status, page } })).data;
}

export async function moderate(id: number, status: ReviewStatus): Promise<void> {
  await http.put(`/admin/reviews/${id}/status`, { status });
}

export async function reply(id: number, text: string): Promise<void> {
  await http.post(`/admin/reviews/${id}/reply`, { reply: text });
}
