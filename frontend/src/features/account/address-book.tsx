"use client";

import { useMutation, useQuery, useQueryClient } from "@tanstack/react-query";
import { useState } from "react";
import { Button } from "@/components/ui/button";
import { Dialog, DialogContent, DialogTrigger } from "@/components/ui/dialog";
import { toast } from "@/components/ui/toaster";
import { FormAlert } from "@/components/ui/form-alert";
import { errorMessage } from "@/lib/form-error";
import { AddressForm } from "./address-form";
import { type Address, addressesKey, getAddresses } from "@/lib/addresses";
import { deleteAddress } from "./api";
import { LoadError } from "@/components/ui/load-error";
import { PROVINCES } from "@/lib/provinces";

export function AddressBook() {
  const addresses = useQuery({ queryKey: addressesKey, queryFn: getAddresses });
  return (
    <section aria-labelledby="so-dia-chi">
      <div className="flex flex-wrap items-center justify-between gap-3">
        <h2 id="so-dia-chi" className="text-lg font-semibold">
          Sổ địa chỉ
        </h2>
        <EditAddress />
      </div>
      {addresses.data ? (
        <AddressList addresses={addresses.data} />
      ) : addresses.error ? (
        <LoadError error={addresses.error} retry={() => void addresses.refetch()} />
      ) : (
        <p className="mt-4 text-ink-muted">Đang tải…</p>
      )}
    </section>
  );
}

function AddressList({ addresses }: { addresses: Address[] }) {
  if (addresses.length === 0) {
    return <p className="mt-4 text-ink-muted">Bạn chưa lưu địa chỉ nào.</p>;
  }
  return (
    <ul className="mt-4 flex flex-col gap-3">
      {addresses.map((address) => (
        <li key={address.id} className="rounded-panel border border-line p-4">
          <p className="font-medium wrap-anywhere">
            {address.recipient}
            {address.isDefault && (
              <span className="ml-2 rounded-control bg-surface-muted px-2 py-0.5 text-sm font-normal">
                Mặc định
              </span>
            )}
          </p>
          <p className="mt-1 text-ink-muted">{address.phone}</p>
          <p className="mt-1 wrap-anywhere">
            {address.street}, {address.ward}, {PROVINCES[address.province]}
          </p>
          <div className="mt-3 flex gap-2">
            <EditAddress address={address} />
            <DeleteAddress address={address} />
          </div>
        </li>
      ))}
    </ul>
  );
}

export function EditAddress({ address }: { address?: Address }) {
  const queryClient = useQueryClient();
  const [open, setOpen] = useState(false);

  function saved() {
    setOpen(false);
    toast.success("Đã lưu địa chỉ");
    void queryClient.invalidateQueries({ queryKey: addressesKey });
  }

  return (
    <Dialog open={open} onOpenChange={setOpen}>
      <DialogTrigger asChild>
        <Button
          variant="secondary"
          size="sm"
          aria-label={address && `Sửa địa chỉ của ${address.recipient}`}
        >
          {address ? "Sửa" : "Thêm địa chỉ"}
        </Button>
      </DialogTrigger>
      <DialogContent
        title={address ? "Sửa địa chỉ" : "Thêm địa chỉ"}
        description="Cửa hàng giao đơn tới địa chỉ này."
      >
        <AddressForm address={address} onSaved={saved} />
      </DialogContent>
    </Dialog>
  );
}

function DeleteAddress({ address }: { address: Address }) {
  const queryClient = useQueryClient();
  const [open, setOpen] = useState(false);
  const remove = useMutation({
    mutationFn: () => deleteAddress(address.id),
    onSuccess: () => {
      setOpen(false);
      toast.success("Đã xóa địa chỉ");
    },
    onSettled: () => queryClient.invalidateQueries({ queryKey: addressesKey }),
  });

  return (
    <Dialog open={open} onOpenChange={setOpen}>
      <DialogTrigger asChild>
        <Button variant="ghost" size="sm" aria-label={`Xóa địa chỉ của ${address.recipient}`}>
          Xóa
        </Button>
      </DialogTrigger>
      <DialogContent
        title="Xóa địa chỉ này?"
        description={`${address.recipient}, ${address.street}, ${address.ward}`}
      >
        <FormAlert message={remove.error ? errorMessage(remove.error) : undefined} />
        <Button
          variant="danger"
          className="mt-3"
          loading={remove.isPending}
          onClick={() => remove.mutate()}
        >
          Xóa địa chỉ
        </Button>
      </DialogContent>
    </Dialog>
  );
}
