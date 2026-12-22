"use client";

import { zodResolver } from "@hookform/resolvers/zod";
import { useMutation, useQuery, useQueryClient } from "@tanstack/react-query";
import Link from "next/link";
import { type FormEvent, useState } from "react";
import { useForm } from "react-hook-form";
import { Button } from "@/components/ui/button";
import { Dialog, DialogContent, DialogTrigger } from "@/components/ui/dialog";
import { FormAlert } from "@/components/ui/form-alert";
import { Input } from "@/components/ui/input";
import { LoadError } from "@/components/ui/load-error";
import { Select } from "@/components/ui/select";
import { toast } from "@/components/ui/toaster";
import { errorMessage, showApiError } from "@/lib/form-error";
import { formatDateTime } from "@/lib/format";
import { useSession } from "@/lib/session";
import {
  type AccessOptions,
  type Account,
  getOptions,
  getUser,
  optionsKey,
  setLocked,
  setPermissions,
  updateUser,
  userKey,
  usersKey,
} from "./api";
import { accountSchema } from "./schema";

export function UserDetail({ id }: { id: number }) {
  const user = useQuery({ queryKey: userKey(id), queryFn: () => getUser(id) });
  const options = useQuery({ queryKey: optionsKey, queryFn: getOptions });
  const failed = user.error ? user : options.error ? options : null;

  return (
    <>
      <Link href="/admin/tai-khoan" className="text-sm underline">
        Tất cả tài khoản
      </Link>
      {failed?.error ? (
        <LoadError error={failed.error} retry={() => void failed.refetch()} />
      ) : user.data && options.data ? (
        <Detail account={user.data} options={options.data} />
      ) : (
        <p className="mt-4 text-ink-muted">Đang tải…</p>
      )}
    </>
  );
}

type SectionProps = { account: Account; options: AccessOptions };

function Detail({ account, options }: SectionProps) {
  const own = useSession((session) => session.userId === String(account.id));
  const role = options.roles.find(({ code }) => code === account.role);
  return (
    <>
      <h1 className="mt-2 text-2xl font-semibold wrap-anywhere">{account.email}</h1>
      <p className="mt-1 text-ink-muted">
        {account.locked ? "Đã khóa" : "Đang hoạt động"}, tạo lúc {formatDateTime(account.createdAt)}
      </p>
      <div className="mt-8 flex max-w-md flex-col gap-10">
        <InfoForm account={account} options={options} own={own} />
        {own ? (
          <p className="text-ink-muted">
            Đây là tài khoản của bạn. Một người quản lý khác mới đổi được vai trò, quyền và khóa tài
            khoản này.
          </p>
        ) : (
          <>
            {role?.staff && (
              <PermissionForm
                key={`${account.role}:${account.extraPermissions}`}
                account={account}
                options={options}
              />
            )}
            <LockSection account={account} />
          </>
        )}
      </div>
    </>
  );
}

function useSaved() {
  const queryClient = useQueryClient();
  return (account: Account, message: string) => {
    queryClient.setQueryData(userKey(account.id), account);
    void queryClient.invalidateQueries({ queryKey: usersKey });
    toast.success(message);
  };
}

function InfoForm({ account, options, own }: SectionProps & { own: boolean }) {
  const saved = useSaved();
  const {
    register,
    handleSubmit,
    setError,
    formState: { errors, isSubmitting },
  } = useForm({
    resolver: zodResolver(accountSchema),
    defaultValues: { fullName: account.fullName, phone: account.phone ?? "", role: account.role },
  });

  const submit = handleSubmit(async ({ phone, ...values }) => {
    try {
      saved(
        await updateUser(account.id, { ...values, phone: phone || undefined }),
        "Đã lưu thông tin",
      );
    } catch (error) {
      showApiError(error, setError, ["fullName", "phone", "role"]);
    }
  });

  return (
    <form method="post" onSubmit={submit} noValidate className="flex flex-col gap-4">
      <h2 className="text-lg font-semibold">Thông tin</h2>
      <Input label="Họ tên" error={errors.fullName?.message} {...register("fullName")} />
      <Input
        label="Số điện thoại (không bắt buộc)"
        type="tel"
        error={errors.phone?.message}
        {...register("phone")}
      />
      <Select label="Vai trò" error={errors.role?.message} {...register("role")}>
        {options.roles
          .filter(({ code }) => !own || code === account.role)
          .map(({ code, name }) => (
            <option key={code} value={code}>
              {name}
            </option>
          ))}
      </Select>
      <FormAlert message={errors.root?.message} />
      <Button type="submit" loading={isSubmitting} className="self-start">
        Lưu thông tin
      </Button>
    </form>
  );
}

function PermissionForm({ account, options }: SectionProps) {
  const saved = useSaved();
  const fromRole = options.roles.find(({ code }) => code === account.role)?.permissions ?? [];
  const save = useMutation({
    mutationFn: (permissions: string[]) => setPermissions(account.id, permissions),
    onSuccess: (updated) => saved(updated, "Đã lưu quyền"),
  });

  function submit(event: FormEvent<HTMLFormElement>) {
    event.preventDefault();
    save.mutate(new FormData(event.currentTarget).getAll("permission").map(String));
  }

  return (
    <form method="post" onSubmit={submit}>
      <fieldset className="flex flex-col gap-3">
        <legend className="text-lg font-semibold">Quyền cấp thêm</legend>
        {options.permissions.map(({ code, name }) => (
          <label key={code} className="flex items-center gap-2">
            <input
              type="checkbox"
              name="permission"
              value={code}
              className="size-5"
              disabled={fromRole.includes(code)}
              defaultChecked={fromRole.includes(code) || account.extraPermissions.includes(code)}
            />
            {name}
            {fromRole.includes(code) && <span className="text-ink-muted">(theo vai trò)</span>}
          </label>
        ))}
      </fieldset>
      <FormAlert message={save.error ? errorMessage(save.error) : undefined} />
      <Button type="submit" className="mt-4" loading={save.isPending}>
        Lưu quyền
      </Button>
    </form>
  );
}

function LockSection({ account }: { account: Account }) {
  const saved = useSaved();
  const [open, setOpen] = useState(false);
  const { locked } = account;
  const action = locked ? "Mở khóa tài khoản" : "Khóa tài khoản";
  const change = useMutation({
    mutationFn: () => setLocked(account.id, !locked),
    onSuccess: (updated) => {
      setOpen(false);
      saved(updated, updated.locked ? "Đã khóa tài khoản" : "Đã mở khóa tài khoản");
    },
  });

  return (
    <section>
      <h2 className="text-lg font-semibold">Truy cập</h2>
      <Dialog open={open} onOpenChange={setOpen}>
        <DialogTrigger asChild>
          <Button variant={locked ? "secondary" : "danger"} className="mt-4">
            {action}
          </Button>
        </DialogTrigger>
        <DialogContent
          title={`${action}?`}
          description={
            locked
              ? "Người dùng sẽ đăng nhập lại được."
              : "Người dùng bị đăng xuất ngay trên mọi thiết bị và không đăng nhập lại được."
          }
        >
          <FormAlert message={change.error ? errorMessage(change.error) : undefined} />
          <Button
            variant={locked ? "primary" : "danger"}
            className="mt-3"
            loading={change.isPending}
            onClick={() => change.mutate()}
          >
            {locked ? "Mở khóa" : "Khóa"}
          </Button>
        </DialogContent>
      </Dialog>
    </section>
  );
}
