"use client";

import { zodResolver } from "@hookform/resolvers/zod";
import { useForm } from "react-hook-form";
import type { z } from "zod";
import { Button } from "@/components/ui/button";
import { Input } from "@/components/ui/input";
import { Select } from "@/components/ui/select";
import { FormAlert } from "@/components/ui/form-alert";
import { showApiError } from "@/lib/form-error";
import type { Address } from "@/lib/addresses";
import { saveAddress } from "./api";
import { PROVINCES } from "@/lib/provinces";
import { addressSchema } from "./schema";

type AddressFormProps = {
  address?: Address;
  onSaved: () => void;
};

export function AddressForm({ address, onSaved }: AddressFormProps) {
  const {
    register,
    handleSubmit,
    setError,
    formState: { errors, isSubmitting },
  } = useForm<z.infer<typeof addressSchema>>({
    resolver: zodResolver(addressSchema),
    defaultValues: {
      recipient: address?.recipient ?? "",
      phone: address?.phone ?? "",
      province: address?.province,
      ward: address?.ward ?? "",
      street: address?.street ?? "",
      makeDefault: address?.isDefault ?? false,
    },
  });

  const submit = handleSubmit(async (values) => {
    try {
      await saveAddress(address?.id, values);
      onSaved();
    } catch (error) {
      showApiError(error, setError, ["recipient", "phone", "province", "ward", "street"]);
    }
  });

  return (
    <form method="post" onSubmit={submit} noValidate className="flex flex-col gap-4">
      <Input
        label="Người nhận"
        autoComplete="name"
        error={errors.recipient?.message}
        {...register("recipient")}
      />
      <Input
        label="Số điện thoại"
        type="tel"
        autoComplete="tel"
        error={errors.phone?.message}
        {...register("phone")}
      />
      <Select label="Tỉnh, thành phố" error={errors.province?.message} {...register("province")}>
        <option value="">Chọn tỉnh, thành phố</option>
        {Object.entries(PROVINCES).map(([code, name]) => (
          <option key={code} value={code}>
            {name}
          </option>
        ))}
      </Select>
      <Input label="Phường, xã" error={errors.ward?.message} {...register("ward")} />
      <Input
        label="Số nhà, tên đường"
        autoComplete="street-address"
        error={errors.street?.message}
        {...register("street")}
      />
      {!address?.isDefault && (
        <label className="flex items-center gap-2">
          <input type="checkbox" className="size-5" {...register("makeDefault")} />
          Đặt làm địa chỉ mặc định
        </label>
      )}
      <FormAlert message={errors.root?.message} />
      <Button type="submit" loading={isSubmitting}>
        Lưu địa chỉ
      </Button>
    </form>
  );
}
