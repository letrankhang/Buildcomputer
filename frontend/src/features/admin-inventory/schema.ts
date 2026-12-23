import { z } from "zod";
import { optionalPhoneField, priceField, textField, wholeNumberField } from "@/lib/fields";
import type { DocumentType } from "./api";

export const thresholdSchema = z.object({ lowThreshold: wholeNumberField(0, 1_000_000) });

export const supplierSchema = z.object({
  name: textField("Nhập tên nhà cung cấp", 200),
  phone: optionalPhoneField,
  email: z.literal("").or(z.email("Email chưa đúng").max(254, "Email quá dài")),
  address: z.string().trim().max(300, "Tối đa 300 ký tự"),
  note: z.string().trim().max(500, "Tối đa 500 ký tự"),
  active: z.boolean(),
});

export const warehouseSchema = z.object({
  name: textField("Nhập tên kho", 100),
  address: z.string().trim().max(300, "Tối đa 300 ký tự"),
});

export const transferSchema = z
  .object({
    fromWarehouseId: z.string().transform(Number),
    toWarehouseId: z.string().transform(Number),
    reason: z.string().trim().max(500, "Tối đa 500 ký tự"),
    lines: z
      .array(
        z.object({
          variantId: z.number(),
          sku: z.string(),
          name: z.string(),
          quantity: wholeNumberField(1, 1_000_000),
        }),
      )
      .min(1, "Thêm ít nhất một sản phẩm")
      .max(200, "Tối đa 200 dòng"),
  })
  .refine(({ fromWarehouseId, toWarehouseId }) => fromWarehouseId !== toWarehouseId, {
    path: ["toWarehouseId"],
    message: "Kho nhận phải khác kho chuyển",
  });

const serials = z.string().transform((text) => text.split(/[\s,;]+/).filter(Boolean));
const SERIAL = /^[A-Za-z0-9][A-Za-z0-9._/-]{0,63}$/;

export function documentSchema(type: DocumentType) {
  const receipt = type === "RECEIPT";
  const line = z
    .object({
      variantId: z.number(),
      sku: z.string(),
      name: z.string(),
      warrantyMonths: z.number(),
      quantity: wholeNumberField(type === "STOCKTAKE" ? 0 : 1, 1_000_000),
      unitCost: receipt ? priceField(0) : z.string().transform(() => undefined),
      serials,
    })
    .superRefine(({ quantity, serials: list }, context) => {
      const wrong = list.find((serial) => !SERIAL.test(serial));
      const unique = new Set(list.map((serial) => serial.toUpperCase())).size;
      const message = wrong
        ? `Serial ${wrong} có ký tự không hợp lệ`
        : unique < list.length
          ? "Có serial bị nhập hai lần"
          : list.length > quantity
            ? "Số serial nhiều hơn số lượng"
            : undefined;
      if (message) {
        context.addIssue({ code: "custom", path: ["serials"], message });
      }
    });
  return z.object({
    warehouseId: z.string().transform(Number),
    supplierId: receipt
      ? z.string().min(1, "Chọn nhà cung cấp").transform(Number)
      : z.string().transform(() => undefined),
    reason:
      type === "ISSUE"
        ? textField("Nhập lý do xuất kho", 500)
        : z.string().trim().max(500, "Tối đa 500 ký tự"),
    lines: z.array(line).min(1, "Thêm ít nhất một sản phẩm").max(200, "Tối đa 200 dòng"),
  });
}
