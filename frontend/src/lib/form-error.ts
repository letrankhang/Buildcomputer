import type { FieldValues, Path, UseFormSetError } from "react-hook-form";
import { ApiError } from "./api-error";

export function errorMessage(error: unknown): string {
  return error instanceof ApiError ? error.message : "Có lỗi xảy ra, vui lòng thử lại";
}

export function showApiError<T extends FieldValues>(
  error: unknown,
  setError: UseFormSetError<T>,
  fields: Path<T>[],
) {
  let shown = false;
  if (error instanceof ApiError) {
    const byCode: Record<string, string> = {
      EMAIL_TAKEN: "email",
      SKU_TAKEN: "sku",
      SLUG_TAKEN: "slug",
      SLUG_REQUIRED: "slug",
      SPEC_CODE_TAKEN: "code",
      OTP_INVALID: "code",
    };
    const named = byCode[error.code];
    const items = named ? [{ field: named, message: error.message }] : error.errors;
    for (const item of items) {
      const field = fields.find((name) => name === item.field);
      if (field) {
        setError(field, { message: item.message }, { shouldFocus: !shown });
        shown = true;
      }
    }
  }
  if (!shown) {
    setError("root", { message: errorMessage(error) });
  }
}
