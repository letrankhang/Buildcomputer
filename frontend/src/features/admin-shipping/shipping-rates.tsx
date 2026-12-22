"use client";

import { zodResolver } from "@hookform/resolvers/zod";
import { useQuery, useQueryClient } from "@tanstack/react-query";
import { useState } from "react";
import { useForm } from "react-hook-form";
import { Button } from "@/components/ui/button";
import { FormAlert } from "@/components/ui/form-alert";
import { Input } from "@/components/ui/input";
import { LoadError } from "@/components/ui/load-error";
import { toast } from "@/components/ui/toaster";
import type { components } from "@/lib/api-types";
import { showApiError } from "@/lib/form-error";
import { formatNumber } from "@/lib/format";
import { http } from "@/lib/http";
import { type Province, PROVINCES } from "@/lib/provinces";
import { ALL_PROVINCES, ratesSchema } from "./schema";

type Rates = components["schemas"]["ShippingRates"];

const PATH = "/admin/shipping-rates";
const ratesKey = ["admin", "shipping-rates"];

export function ShippingRates() {
  const rates = useQuery({
    queryKey: ratesKey,
    queryFn: async () => (await http.get<Rates>(PATH)).data,
  });
  if (rates.error) {
    return <LoadError error={rates.error} retry={() => void rates.refetch()} />;
  }
  if (!rates.data) {
    return <p className="text-ink-muted">Đang tải…</p>;
  }
  return (
    <>
      <h1 className="text-2xl font-semibold">Phí giao hàng</h1>
      <p className="mt-2 max-w-2xl text-ink-muted">
        Để trống nếu cửa hàng chưa giao tới tỉnh đó: khách sẽ không đặt được hàng. Nhập 0 nếu miễn
        phí.
      </p>
      <RatesForm rates={rates.data} />
    </>
  );
}

function RatesForm({ rates }: { rates: Rates }) {
  const queryClient = useQueryClient();
  const [common, setCommon] = useState("");
  const {
    register,
    handleSubmit,
    getValues,
    setValue,
    setError,
    formState: { errors, isSubmitting },
  } = useForm({
    resolver: zodResolver(ratesSchema),
    defaultValues: {
      fees: Object.fromEntries(
        ALL_PROVINCES.map((province) => {
          const rate = rates.rates.find((each) => each.province === province);
          return [province, rate ? formatNumber(rate.fee) : ""];
        }),
      ) as Record<Province, string>,
    },
  });

  function fillEmpty() {
    for (const province of ALL_PROVINCES) {
      if (getValues(`fees.${province}`).trim() === "") {
        setValue(`fees.${province}`, common);
      }
    }
  }

  const submit = handleSubmit(async (values) => {
    try {
      const saved = await http.put<Rates>(PATH, { rates: values });
      queryClient.setQueryData(ratesKey, saved.data);
      toast.success("Đã lưu phí giao hàng");
    } catch (error) {
      showApiError(error, setError, []);
    }
  });

  return (
    <form method="post" onSubmit={submit} noValidate className="mt-6 flex flex-col gap-6">
      <div className="flex flex-wrap items-end gap-3">
        <div className="w-48">
          <Input
            label="Mức phí chung (đồng)"
            inputMode="numeric"
            value={common}
            onChange={(event) => setCommon(event.target.value)}
          />
        </div>
        <Button variant="secondary" onClick={fillEmpty}>
          Điền vào các ô trống
        </Button>
      </div>
      <div className="grid gap-4 sm:grid-cols-2 xl:grid-cols-4">
        {ALL_PROVINCES.map((province) => (
          <Input
            key={province}
            label={PROVINCES[province]}
            inputMode="numeric"
            error={errors.fees?.[province]?.message}
            {...register(`fees.${province}`)}
          />
        ))}
      </div>
      <FormAlert message={errors.root?.message} />
      <Button type="submit" loading={isSubmitting} className="self-start">
        Lưu bảng phí
      </Button>
    </form>
  );
}
