import axios from "axios";
import { ApiError } from "./api-error";

/** API client for the browser. Server Components use `serverFetch` instead. */
export const http = axios.create({ baseURL: "/api/v1", timeout: 15_000 });

http.interceptors.response.use(undefined, (error: unknown) => {
  if (axios.isCancel(error) || !axios.isAxiosError(error)) {
    throw error;
  }
  throw error.response
    ? ApiError.fromResponse(error.response.status, error.response.data)
    : ApiError.network();
});
