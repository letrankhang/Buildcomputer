"use client";

import { zodResolver } from "@hookform/resolvers/zod";
import { keepPreviousData, useQuery, useQueryClient } from "@tanstack/react-query";
import Link from "next/link";
import { useRouter } from "next/navigation";
import { type ReactNode, useState } from "react";
import { useForm } from "react-hook-form";
import { Button } from "@/components/ui/button";
import { Checkbox } from "@/components/ui/checkbox";
import { FormAlert } from "@/components/ui/form-alert";
import { Input } from "@/components/ui/input";
import { LoadError } from "@/components/ui/load-error";
import { Textarea } from "@/components/ui/textarea";
import { type Address, addressesKey, getAddresses } from "@/lib/addresses";
import { ApiError } from "@/lib/api-error";
import { errorMessage, showApiError } from "@/lib/form-error";
import { formatMoney } from "@/lib/format";
import { orderKey, PAYMENT_METHODS } from "@/lib/orders";
import { PROVINCES } from "@/lib/provinces";
import { type Cart, placeOrder, previewOrder } from "./api";
import { type CheckoutInput, checkoutSchema, type CheckoutValues } from "./checkout-schema";
import { useCart } from "./use-cart";

export function Checkout({ addAddress }: { addAddress: ReactNode }) {
  const cart = useCart();
  const addresses = useQuery({ queryKey: addressesKey, queryFn: getAddresses });
  const [placed, setPlaced] = useState(false);
  const failed = [cart, addresses].find(({ error }) => error);
  if (placed) {
    return <p role="status">Đang mở đơn hàng…</p>;
  }
  if (failed?.error) {
    return <LoadError error={failed.error} retry={() => void failed.refetch()} />;
  }
  if (!cart.data || !addresses.data) {
    return <p className="text-ink-muted">Đang tải…</p>;
  }
  if (!cart.data.ready) {
    return (
      <>
        <p>
          {cart.data.lines.length === 0
            ? "Giỏ hàng đang trống."
            : "Có sản phẩm trong giỏ cần sửa trước khi đặt hàng."}
        </p>
        <Button asChild className="mt-4">
          <Link href="/gio-hang">Xem giỏ hàng</Link>
        </Button>
      </>
    );
  }
  return (
    <CheckoutForm
      cart={cart.data}
      addresses={addresses.data}
      addAddress={addAddress}
      onPlaced={() => setPlaced(true)}
    />
  );
}

type CheckoutFormProps = {
  cart: Cart;
  addresses: Address[];
  addAddress: ReactNode;
  onPlaced: () => void;
};

function CheckoutForm({ cart, addresses, addAddress, onPlaced }: CheckoutFormProps) {
  const router = useRouter();
  const queryClient = useQueryClient();
  const [key] = useState(() => crypto.randomUUID());
  const [chosen, setChosen] = useState<number>();
  const [couponCode, setCouponCode] = useState<string>();
  const [withInvoice, setWithInvoice] = useState(false);
  const address =
    addresses.find(({ id }) => id === chosen) ??
    addresses.find(({ isDefault }) => isDefault) ??
    addresses[0];
  const lines = cart.lines.map(({ variantId, quantity }) => ({ variantId, quantity }));
  const assemblyIds = cart.assemblies.map(({ id }) => id);
  const preview = useQuery({
    queryKey: ["order-preview", address?.province, lines, assemblyIds, couponCode],
    queryFn: () =>
      previewOrder({ province: address?.province ?? "HA_NOI", lines, assemblyIds, couponCode }),
    enabled: address !== undefined,
    placeholderData: keepPreviousData,
  });
  const {
    register,
    handleSubmit,
    setError,
    formState: { errors, isSubmitting },
  } = useForm<CheckoutInput, unknown, CheckoutValues>({
    resolver: zodResolver(checkoutSchema(withInvoice)),
    defaultValues: {
      paymentMethod: "COD",
      note: "",
      invoice: { name: "", taxCode: "", address: "", email: "" },
    },
  });
  const price = preview.error || preview.isPlaceholderData ? undefined : preview.data;

  const submit = handleSubmit(async (values) => {
    if (!address || !price) {
      return;
    }
    try {
      const order = await placeOrder(key, {
        ...values,
        addressId: address.id,
        lines,
        assemblyIds,
        couponCode: price.couponProblem ? undefined : couponCode,
        expectedTotal: price.total,
      });
      onPlaced();
      queryClient.setQueryData(orderKey(order.code), order);
      void queryClient.invalidateQueries({ queryKey: ["cart"] });
      router.replace(`/don-hang/${order.code}`);
    } catch (error) {
      showApiError(error, setError, [
        "note",
        "invoice.name",
        "invoice.taxCode",
        "invoice.address",
        "invoice.email",
      ]);
      void preview.refetch();
      // Why: with no clear answer the order may exist, so the form stays to be sent again with its key.
      if (error instanceof ApiError && error.status === 409) {
        void queryClient.invalidateQueries({ queryKey: ["cart"] });
      }
    }
  });

  return (
    <div className="grid gap-8 lg:grid-cols-[1fr_22rem]">
      <div className="flex min-w-0 flex-col gap-8">
        <fieldset>
          <legend className="mb-3 text-xl font-semibold">Địa chỉ nhận hàng</legend>
          <div className="flex flex-col gap-3">
            {addresses.map(({ id, recipient, phone, street, ward, province }) => (
              <label
                key={id}
                className="flex cursor-pointer gap-3 rounded-float border border-line px-5 py-4 has-checked:border-primary has-checked:outline has-checked:outline-primary"
              >
                <input
                  type="radio"
                  name="address"
                  className="size-6 shrink-0"
                  checked={id === address?.id}
                  onChange={() => setChosen(id)}
                />
                <span className="min-w-0 wrap-anywhere">
                  <span className="font-medium">{recipient}</span>, {phone}
                  <br />
                  {street}, {ward}, {PROVINCES[province]}
                </span>
              </label>
            ))}
            {addresses.length === 0 && <p>Hãy thêm địa chỉ nhận hàng để xem phí giao.</p>}
            <div>{addAddress}</div>
          </div>
        </fieldset>

        <form
          id="dat-hang"
          method="post"
          onSubmit={submit}
          noValidate
          className="flex flex-col gap-8"
        >
          <fieldset>
            <legend className="mb-3 text-xl font-semibold">Thanh toán</legend>
            <div className="flex flex-col gap-3">
              {(preview.data?.paymentMethods ?? ["COD" as const]).map((method) => (
                <label key={method} className="flex cursor-pointer items-center gap-3">
                  <input
                    type="radio"
                    value={method}
                    className="size-6"
                    {...register("paymentMethod")}
                  />
                  {PAYMENT_METHODS[method]}
                </label>
              ))}
            </div>
          </fieldset>
          <div className="flex flex-col gap-4">
            <Checkbox
              label="Xuất hóa đơn"
              checked={withInvoice}
              onChange={(event) => setWithInvoice(event.target.checked)}
            />
            {withInvoice && (
              <div className="grid gap-4 sm:grid-cols-2">
                <Input
                  label="Tên công ty hoặc cá nhân"
                  error={errors.invoice?.name?.message}
                  {...register("invoice.name")}
                />
                <Input
                  label="Mã số thuế"
                  error={errors.invoice?.taxCode?.message}
                  {...register("invoice.taxCode")}
                />
                <Input
                  label="Địa chỉ trên hóa đơn"
                  error={errors.invoice?.address?.message}
                  {...register("invoice.address")}
                />
                <Input
                  label="Email nhận hóa đơn"
                  type="email"
                  error={errors.invoice?.email?.message}
                  {...register("invoice.email")}
                />
              </div>
            )}
            <Textarea
              label="Ghi chú cho cửa hàng (không bắt buộc)"
              rows={2}
              error={errors.note?.message}
              {...register("note")}
            />
          </div>
        </form>
      </div>

      <section aria-label="Đơn hàng" className="h-fit rounded-panel bg-surface-muted p-5 sm:p-7">
        <h2 className="text-xl font-semibold">Đơn hàng</h2>
        <ul className="mt-3 flex flex-col gap-3">
          {(price?.lines ?? []).map(({ variantId, name, quantity, unitPrice }) => (
            <li key={variantId} className="flex justify-between gap-4">
              <span className="min-w-0 wrap-anywhere">
                {name} x {quantity}
              </span>
              <span>{formatMoney(unitPrice * quantity)}</span>
            </li>
          ))}
        </ul>
        {price && (
          <dl aria-live="polite" className="mt-4 border-t border-line pt-3">
            <Amount label="Tiền hàng" value={price.subtotal} />
            {price.discounts.map(({ name, amount }) => (
              <Amount key={name} label={name} value={-amount} />
            ))}
            <Amount label="Phí giao hàng" value={price.shippingFee} />
            {price.assemblyFee > 0 && <Amount label="Phí lắp ráp" value={price.assemblyFee} />}
            <Amount label="Tổng cộng" value={price.total} strong />
          </dl>
        )}
        {price && price.assemblyFee > 0 && (
          <p className="mt-2 text-sm text-ink-muted">
            Phí lắp ráp không được hoàn khi máy đã bắt đầu lắp.
          </p>
        )}
        <CouponForm problem={price?.couponProblem} onApply={setCouponCode} />
        <div className="mt-3">
          <FormAlert
            message={
              preview.error && !preview.isFetching
                ? errorMessage(preview.error)
                : errors.root?.message
            }
          />
        </div>
        <Button
          type="submit"
          form="dat-hang"
          className="mt-4 w-full"
          loading={isSubmitting}
          disabled={!price}
        >
          Đặt hàng
        </Button>
      </section>
    </div>
  );
}

type CouponFormProps = { problem?: string; onApply: (code?: string) => void };

function CouponForm({ problem, onApply }: CouponFormProps) {
  return (
    <form
      method="post"
      noValidate
      className="mt-4 flex items-start gap-2"
      onSubmit={(event) => {
        event.preventDefault();
        onApply(String(new FormData(event.currentTarget).get("coupon")).trim() || undefined);
      }}
    >
      <div className="min-w-0 flex-1">
        <Input
          label="Mã giảm giá"
          name="coupon"
          maxLength={32}
          autoCapitalize="characters"
          autoComplete="off"
          error={problem}
        />
      </div>
      <Button type="submit" variant="secondary" className="mt-6.5">
        Áp dụng
      </Button>
    </form>
  );
}

function Amount({ label, value, strong }: { label: string; value: number; strong?: boolean }) {
  return (
    <div className={`flex justify-between gap-4 ${strong ? "mt-2 text-lg font-semibold" : ""}`}>
      <dt>{label}</dt>
      <dd>{formatMoney(value)}</dd>
    </div>
  );
}
