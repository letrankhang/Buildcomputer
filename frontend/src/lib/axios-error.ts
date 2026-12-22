import axios from "axios";
import { ApiError } from "./api-error";

/** Response interceptor: turns every failure except a cancelled request into an ApiError. */
export function throwApiError(error: unknown): never {
  if (axios.isCancel(error) || !axios.isAxiosError(error)) {
    throw error;
  }
  throw error.response
    ? ApiError.fromResponse(error.response.status, error.response.data)
    : ApiError.network();
}
