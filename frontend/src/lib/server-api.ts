import "server-only";
import { unstable_rethrow } from "next/navigation";
import { ApiError } from "./api-error";

type ServerFetchOptions = {
  /** Seconds Next.js may reuse the response. */
  revalidate?: number;
  /** Tags used to refresh the cached response on demand. */
  tags?: string[];
};

/** Calls the API over the internal network from Server Components. */
export async function serverFetch<T>(path: string, options: ServerFetchOptions = {}): Promise<T> {
  const baseUrl = process.env.API_INTERNAL_URL ?? "http://localhost:8080";
  let response: Response;
  try {
    response = await fetch(`${baseUrl}/api/v1${path}`, {
      headers: { Accept: "application/json" },
      signal: AbortSignal.timeout(10_000),
      next: options,
    });
  } catch (error) {
    // Next.js throws its own signals through fetch, such as "render this page dynamically".
    unstable_rethrow(error);
    throw ApiError.network();
  }
  if (!response.ok) {
    throw ApiError.fromResponse(response.status, await response.json().catch(() => undefined));
  }
  return (await response.json()) as T;
}
