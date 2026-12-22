import type { components } from "@/lib/api-types";
import { http } from "@/lib/http";

type Schemas = components["schemas"];
export type Review = Schemas["ReviewResponse"];
export type ReviewableItem = Schemas["ReviewableItem"];
export type ReviewRequest = Schemas["ReviewRequest"];
type ReviewPage = Schemas["PageResponseReviewResponse"];

export const waitingKey = (code: string) => ["reviews", "waiting", code];

export async function getReviews(slug: string, page: number): Promise<ReviewPage> {
  return (await http.get<ReviewPage>(`/products/${slug}/reviews`, { params: { page } })).data;
}

export async function getWaiting(order: string): Promise<ReviewableItem[]> {
  return (await http.get<ReviewableItem[]>("/reviews/waiting", { params: { order } })).data;
}

export async function sendReview(review: ReviewRequest): Promise<void> {
  await http.post("/reviews", review);
}
