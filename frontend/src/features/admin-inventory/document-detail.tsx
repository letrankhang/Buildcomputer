"use client";

import { useQuery, useQueryClient } from "@tanstack/react-query";
import Link from "next/link";
import { useState } from "react";
import { Button } from "@/components/ui/button";
import { ConfirmAction } from "@/components/ui/confirm-action";
import { LoadError } from "@/components/ui/load-error";
import { formatDateTime, formatMoney } from "@/lib/format";
import { usePermissions } from "@/lib/session";
import {
  closeDocument,
  documentKey,
  documentsKey,
  getDocument,
  type StockDocument,
  stockKey,
} from "./api";
import { DocumentForm } from "./document-form";
import { STATUSES, TYPES } from "./labels";
import { TransferForm } from "./transfer-form";

export function DocumentDetail({ id }: { id: number }) {
  const [editing, setEditing] = useState(false);
  const document = useQuery({ queryKey: documentKey(id), queryFn: () => getDocument(id) });
  if (document.error) {
    return <LoadError error={document.error} retry={() => void document.refetch()} />;
  }
  if (!document.data) {
    return <p className="text-ink-muted">Đang tải…</p>;
  }
  const { code, type, status } = document.data;
  return (
    <>
      <Link href="/admin/phieu-kho" className="text-sm underline">
        Tất cả phiếu kho
      </Link>
      <h1 className="mt-2 text-2xl font-semibold">
        {TYPES[type]} {code}
      </h1>
      <p className="mt-1">{STATUSES[status]}</p>
      {editing && status === "DRAFT" ? (
        type === "TRANSFER" ? (
          <TransferForm document={document.data} onSaved={() => setEditing(false)} />
        ) : (
          <DocumentForm type={type} document={document.data} onSaved={() => setEditing(false)} />
        )
      ) : (
        <>
          <Actions document={document.data} onEdit={() => setEditing(true)} />
          <Content document={document.data} />
        </>
      )}
    </>
  );
}

function Actions({ document, onEdit }: { document: StockDocument; onEdit: () => void }) {
  const queryClient = useQueryClient();
  const permissions = usePermissions();
  if (document.status !== "DRAFT") {
    return null;
  }

  async function close(action: "approve" | "cancel") {
    try {
      queryClient.setQueryData(documentKey(document.id), await closeDocument(document, action));
    } finally {
      void queryClient.invalidateQueries({ queryKey: documentsKey });
      void queryClient.invalidateQueries({ queryKey: stockKey });
    }
  }

  return (
    <div className="mt-4 flex flex-wrap gap-2">
      {permissions.includes("stock:approve") && (
        <ConfirmAction
          trigger={{ children: "Duyệt phiếu" }}
          title={`Duyệt ${document.code}?`}
          description="Tồn kho sẽ thay đổi ngay. Phiếu đã duyệt không sửa được nữa."
          confirm="Đồng ý duyệt"
          onConfirm={() => close("approve")}
        />
      )}
      {permissions.includes("stock:write") && (
        <>
          <Button variant="secondary" onClick={onEdit}>
            Sửa phiếu
          </Button>
          <ConfirmAction
            trigger={{ variant: "ghost", children: "Hủy phiếu" }}
            title={`Hủy ${document.code}?`}
            description="Phiếu đã hủy không dùng lại được."
            confirm="Đồng ý hủy"
            danger
            onConfirm={() => close("cancel")}
          />
        </>
      )}
    </div>
  );
}

function Content({ document }: { document: StockDocument }) {
  const {
    warehouse,
    toWarehouse,
    supplierName,
    reason,
    createdBy,
    createdAt,
    approvedBy,
    approvedAt,
  } = document;
  const facts = [
    [toWarehouse ? "Từ kho" : "Kho", warehouse],
    ["Đến kho", toWarehouse],
    ["Nhà cung cấp", supplierName],
    ["Lý do, ghi chú", reason],
    ["Người lập", `${createdBy}, ${formatDateTime(createdAt)}`],
    ["Người duyệt", approvedAt && `${approvedBy}, ${formatDateTime(approvedAt)}`],
  ].filter(([, value]) => value);
  return (
    <>
      <dl className="mt-6 grid gap-x-6 gap-y-2 sm:grid-cols-[auto_1fr]">
        {facts.map(([name, value]) => (
          <div key={name} className="contents">
            <dt className="text-sm text-ink-muted">{name}</dt>
            <dd className="wrap-anywhere">{value}</dd>
          </div>
        ))}
      </dl>
      <h2 className="mt-8 text-xl font-semibold">Sản phẩm</h2>
      <ul className="mt-2 flex flex-col">
        {document.lines.map((line) => (
          <li key={line.variantId} className="border-b border-line py-3">
            <p className="flex flex-wrap justify-between gap-2">
              <span className="wrap-anywhere">
                <span className="font-medium">{line.sku}</span> {line.name}
              </span>
              <span>
                {line.expected === undefined
                  ? `Số lượng ${line.quantity}`
                  : `Tồn ${line.expected}, đếm được ${line.quantity}`}
              </span>
            </p>
            {line.unitCost !== undefined && (
              <p className="text-sm text-ink-muted">Giá nhập {formatMoney(line.unitCost)}</p>
            )}
            {line.serials.length > 0 && (
              <p className="text-sm wrap-anywhere text-ink-muted">
                Serial: {line.serials.join(", ")}
              </p>
            )}
          </li>
        ))}
      </ul>
    </>
  );
}
