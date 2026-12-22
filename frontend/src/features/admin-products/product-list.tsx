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
import { formatMoney } from "@/lib/format";
import { categoriesKey, getCategories, getProducts, type ProductFilter, productsKey } from "./api";

export function ProductList() {
  const router = useRouter();
  const search = useSearchParams();
  const filter: ProductFilter = {
    q: search.get("q") ?? "",
    categoryId: search.get("categoryId") ?? "",
    active: search.get("active") ?? "",
    page: Math.max(0, Number.parseInt(search.get("page") ?? "0", 10) || 0),
  };
  const categories = useQuery({ queryKey: categoriesKey, queryFn: getCategories });
  const products = useQuery({
    queryKey: [...productsKey, filter],
    queryFn: () => getProducts(filter),
    placeholderData: keepPreviousData,
  });

  function show(next: Record<string, string>) {
    const filled = Object.entries(next).filter(([, value]) => value !== "");
    router.push(`/admin/san-pham?${new URLSearchParams(filled)}`);
  }

  function submit(event: FormEvent<HTMLFormElement>) {
    event.preventDefault();
    const form = new FormData(event.currentTarget);
    show({
      q: String(form.get("q")).trim(),
      categoryId: String(form.get("categoryId")),
      active: String(form.get("active")),
    });
  }

  return (
    <>
      <div className="flex flex-wrap items-center justify-between gap-3">
        <h1 className="text-2xl font-semibold">Sản phẩm</h1>
        <Button asChild>
          <Link href="/admin/san-pham/moi">Thêm sản phẩm</Link>
        </Button>
      </div>
      <form
        key={`${search}${categories.isSuccess}`}
        method="get"
        role="search"
        onSubmit={submit}
        className="mt-6 grid items-end gap-3 sm:grid-cols-2 lg:grid-cols-[2fr_1fr_1fr_auto]"
      >
        <Input label="Tên hoặc mã SKU" name="q" maxLength={100} defaultValue={filter.q} />
        <Select label="Danh mục" name="categoryId" defaultValue={filter.categoryId}>
          <option value="">Tất cả</option>
          {categories.data?.map(({ id, name, parentId }) => (
            <option key={id} value={id}>
              {parentId ? `\u00a0\u00a0${name}` : name}
            </option>
          ))}
        </Select>
        <Select label="Trạng thái" name="active" defaultValue={filter.active}>
          <option value="">Tất cả</option>
          <option value="true">Đang hiện</option>
          <option value="false">Đang ẩn</option>
        </Select>
        <Button type="submit">Tìm</Button>
      </form>

      {products.error ? (
        <LoadError error={products.error} retry={() => void products.refetch()} />
      ) : !products.data ? (
        <p className="mt-6 text-ink-muted">Đang tải…</p>
      ) : products.data.items.length === 0 ? (
        <p className="mt-6 text-ink-muted">Không có sản phẩm nào phù hợp.</p>
      ) : (
        <div className="mt-6 overflow-x-auto" tabIndex={0} role="group" aria-label="Danh sách">
          <table className="w-full text-left">
            <thead className="border-b border-line-strong text-sm">
              <tr>
                {["Tên", "Danh mục", "Thương hiệu", "Biến thể", "Giá từ", "Trạng thái"].map(
                  (title) => (
                    <th key={title} scope="col" className="py-2 pr-4 whitespace-nowrap">
                      {title}
                    </th>
                  ),
                )}
              </tr>
            </thead>
            <tbody>
              {products.data.items.map((product) => (
                <tr key={product.id} className="border-b border-line">
                  <td className="min-w-48 py-3 pr-4">
                    <Link href={`/admin/san-pham/${product.id}`} className="underline">
                      {product.name}
                    </Link>
                  </td>
                  <td className="py-3 pr-4">{product.categoryName}</td>
                  <td className="py-3 pr-4">{product.brandName}</td>
                  <td className="py-3 pr-4">{product.variantCount}</td>
                  <td className="py-3 pr-4 whitespace-nowrap">
                    {product.lowestPrice ? formatMoney(product.lowestPrice) : "Chưa có"}
                  </td>
                  <td className="py-3 pr-4 whitespace-nowrap">
                    {product.active ? "Đang hiện" : <span className="text-ink-muted">Đang ẩn</span>}
                  </td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      )}
      {products.data && (
        <Pagination
          page={filter.page}
          size={products.data.size}
          total={products.data.total}
          onChange={(page) => show({ ...filter, page: String(page) })}
        />
      )}
    </>
  );
}
