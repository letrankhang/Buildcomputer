import type { components } from "./api-types";

export type FieldError = components["schemas"]["FieldErrorItem"];
type Problem = components["schemas"]["ProblemResponse"];

type ApiErrorInit = {
  /** HTTP status, or 0 when no response arrived. */
  status: number;
  code: string;
  message: string;
  errors?: FieldError[];
  requestId?: string;
};

/** The only error type API calls throw. Branch on `code`; `message` is ready to show to users. */
export class ApiError extends Error {
  readonly status: number;
  readonly code: string;
  readonly errors: FieldError[];
  readonly requestId?: string;

  constructor({ status, code, message, errors = [], requestId }: ApiErrorInit) {
    super(message);
    this.name = "ApiError";
    this.status = status;
    this.code = code;
    this.errors = errors;
    this.requestId = requestId;
  }

  static network(): ApiError {
    return new ApiError({
      status: 0,
      code: "NETWORK_ERROR",
      message: "Không kết nối được, vui lòng kiểm tra mạng",
    });
  }

  /** `body` may be anything: a proxy in front of the API can answer with HTML. */
  static fromResponse(status: number, body: unknown): ApiError {
    if (isProblem(body)) {
      return new ApiError({
        status,
        code: body.code,
        message: body.detail,
        errors: body.errors,
        requestId: body.requestId,
      });
    }
    return status >= 500
      ? new ApiError({
          status,
          code: "UNAVAILABLE",
          message: "Hệ thống đang bận, vui lòng thử lại sau",
        })
      : new ApiError({
          status,
          code: "UNKNOWN_ERROR",
          message: "Không thực hiện được yêu cầu, vui lòng thử lại",
        });
  }
}

function isProblem(body: unknown): body is Problem {
  return (
    typeof body === "object" &&
    body !== null &&
    "code" in body &&
    typeof body.code === "string" &&
    "detail" in body &&
    typeof body.detail === "string"
  );
}
