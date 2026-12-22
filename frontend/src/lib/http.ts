import axios from "axios";
import { throwApiError } from "./axios-error";
import { refreshSession, useSession } from "./session";

declare module "axios" {
  interface InternalAxiosRequestConfig {
    retried?: boolean;
    userId?: string | null;
  }
}

export const http = axios.create({ baseURL: "/api/v1", timeout: 15_000 });

const bearer = (token: string) => `Bearer ${token}`;

http.interceptors.request.use((config) => {
  const { accessToken, userId } = useSession.getState();
  config.userId = userId;
  if (accessToken) {
    config.headers.Authorization = bearer(accessToken);
  }
  return config;
});

http.interceptors.response.use(undefined, async (error: unknown) => {
  if (axios.isAxiosError(error) && error.response?.status === 401 && error.config) {
    const request = error.config;
    if (!request.retried) {
      request.retried = true;
      const { accessToken } = useSession.getState();
      const alreadyRenewed =
        accessToken !== null && request.headers.Authorization !== bearer(accessToken);
      const renewed = alreadyRenewed || (await refreshSession()) !== null;
      // Why: another tab may have switched accounts, and one user's request must not run as another.
      const sameUser = !request.userId || request.userId === useSession.getState().userId;
      if (renewed && sameUser) {
        return http(request);
      }
    }
  }
  throwApiError(error);
});
