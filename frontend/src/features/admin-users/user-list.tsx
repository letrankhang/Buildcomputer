"use client";

import { keepPreviousData, useQuery } from "@tanstack/react-query";
import Link from "next/link";
import { useRouter, useSearchParams } from "next/navigation";
import type { FormEvent } from "react";
import { Button } from "@/components/ui/button";
import { Input } from "@/components/ui/input";
import { LoadError } from "@/components/ui/load-error";
import { Pagination } from "@/components/ui/pagination";
import { Select } from "@/components/ui/select";
import { formatDateTime } from "@/lib/format";
import { getOptions, getUsers, optionsKey, type UserFilter, usersKey } from "./api";
import { CreateStaff } from "./create-staff";

export function UserList() {
  const router = useRouter();
  const search = useSearchParams();
  const filter: UserFilter = {
    q: search.get("q") ?? "",
    role: search.get("role") ?? "",
    locked: search.get("locked") ?? "",
    page: Math.max(0, Number.parseInt(search.get("page") ?? "0", 10) || 0),
  };
  const options = useQuery({ queryKey: optionsKey, queryFn: getOptions });
  const users = useQuery({
    queryKey: [...usersKey, filter],
    queryFn: () => getUsers(filter),
    placeholderData: keepPreviousData,
  });

  function show(next: Record<string, string>) {
    const filled = Object.entries(next).filter(([, value]) => value !== "");
    router.push(`/admin/tai-khoan?${new URLSearchParams(filled)}`);
  }

  function submit(event: FormEvent<HTMLFormElement>) {
    event.preventDefault();
    const form = new FormData(event.currentTarget);
    show({
      q: String(form.get("q")).trim(),
      role: String(form.get("role")),
      locked: String(form.get("locked")),
    });
  }

  return (
    <>
      <div className="flex flex-wrap items-center justify-between gap-3">
        <h1 className="text-2xl font-semibold">Tài khoản</h1>
        {options.data && <CreateStaff options={options.data} />}
      </div>
      <form
        key={`${search}${options.isSuccess}`}
        method="get"
        role="search"
        onSubmit={submit}
        className="mt-6 grid items-end gap-3 sm:grid-cols-2 lg:grid-cols-[2fr_1fr_1fr_auto]"
      >
        <Input label="Email hoặc họ tên" name="q" maxLength={100} defaultValue={filter.q} />
        <Select label="Vai trò" name="role" defaultValue={filter.role}>
          <option value="">Tất cả</option>
          {options.data?.roles.map(({ code, name }) => (
            <option key={code} value={code}>
              {name}
            </option>
          ))}
        </Select>
        <Select label="Trạng thái" name="locked" defaultValue={filter.locked}>
          <option value="">Tất cả</option>
          <option value="false">Đang hoạt động</option>
          <option value="true">Đã khóa</option>
        </Select>
        <Button type="submit">Tìm</Button>
      </form>

      {users.error ? (
        <LoadError error={users.error} retry={() => void users.refetch()} />
      ) : !users.data ? (
        <p className="mt-6 text-ink-muted">Đang tải…</p>
      ) : users.data.items.length === 0 ? (
        <p className="mt-6 text-ink-muted">Không có tài khoản nào phù hợp.</p>
      ) : (
        <div className="mt-6 overflow-x-auto" tabIndex={0} role="group" aria-label="Danh sách">
          <table className="w-full text-left">
            <thead className="border-b border-line-strong text-sm">
              <tr>
                {["Email", "Họ tên", "Vai trò", "Trạng thái", "Ngày tạo"].map((title) => (
                  <th key={title} scope="col" className="py-2 pr-4 whitespace-nowrap">
                    {title}
                  </th>
                ))}
              </tr>
            </thead>
            <tbody>
              {users.data.items.map((user) => (
                <tr key={user.id} className="border-b border-line">
                  <td className="py-3 pr-4">
                    <Link href={`/admin/tai-khoan/${user.id}`} className="underline">
                      {user.email}
                    </Link>
                  </td>
                  <td className="py-3 pr-4">{user.fullName}</td>
                  <td className="py-3 pr-4">{user.roleName}</td>
                  <td className="py-3 pr-4 whitespace-nowrap">
                    {user.locked ? <span className="text-danger">Đã khóa</span> : "Đang hoạt động"}
                  </td>
                  <td className="py-3 pr-4 whitespace-nowrap">{formatDateTime(user.createdAt)}</td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      )}
      {users.data && (
        <Pagination
          page={filter.page}
          size={users.data.size}
          total={users.data.total}
          onChange={(page) => show({ ...filter, page: String(page) })}
        />
      )}
    </>
  );
}
