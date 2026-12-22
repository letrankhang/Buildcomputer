import { z } from "zod";
import { priceField } from "@/lib/fields";
import { type Province, PROVINCES } from "@/lib/provinces";

export const ALL_PROVINCES = Object.keys(PROVINCES) as Province[];

const fee = z
  .literal("")
  .transform(() => undefined)
  .or(priceField(0).pipe(z.number().max(100_000_000, "Tối đa 100 triệu đồng")));

export const ratesSchema = z
  .object({ fees: z.record(z.enum(ALL_PROVINCES), fee) })
  .transform(({ fees }) =>
    ALL_PROVINCES.flatMap((province) => {
      const value = fees[province];
      return value === undefined ? [] : [{ province, fee: value }];
    }),
  );
