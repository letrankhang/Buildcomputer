"use client";

import { useQuery } from "@tanstack/react-query";
import { useState } from "react";
import { Select } from "@/components/ui/select";
import { errorMessage } from "@/lib/form-error";
import { formatMoney } from "@/lib/format";
import { PROVINCES } from "@/lib/provinces";
import { getQuote } from "./api";

export function ShippingEstimate({ subtotal }: { subtotal: number }) {
  const [province, setProvince] = useState("");
  const quote = useQuery({
    queryKey: ["shipping-quote", province],
    queryFn: () => getQuote(province),
    enabled: province !== "",
  });
  return (
    <div className="mt-4 border-t border-line pt-4">
      <Select
        label="Xem phí giao tới"
        value={province}
        onChange={(event) => setProvince(event.target.value)}
      >
        <option value="">Chọn tỉnh, thành phố</option>
        {Object.entries(PROVINCES).map(([code, name]) => (
          <option key={code} value={code}>
            {name}
          </option>
        ))}
      </Select>
      <div aria-live="polite" className="mt-3">
        {quote.error && <p className="text-sm text-danger">{errorMessage(quote.error)}</p>}
        {quote.data && (
          <>
            <p className="flex justify-between gap-4">
              <span>Phí giao hàng</span>
              <span>{quote.data.fee === 0 ? "Miễn phí" : formatMoney(quote.data.fee)}</span>
            </p>
            <p className="mt-2 flex justify-between gap-4 text-lg font-semibold">
              <span>Tổng cộng</span>
              <span>{formatMoney(subtotal + quote.data.fee)}</span>
            </p>
          </>
        )}
      </div>
    </div>
  );
}
