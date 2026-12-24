"use client";

import { zodResolver } from "@hookform/resolvers/zod";
import { useQuery, useQueryClient } from "@tanstack/react-query";
import { useState } from "react";
import { useForm } from "react-hook-form";
import { Button } from "@/components/ui/button";
import { ConfirmAction } from "@/components/ui/confirm-action";
import { Dialog, DialogContent, DialogTrigger } from "@/components/ui/dialog";
import { FormAlert } from "@/components/ui/form-alert";
import { LoadError } from "@/components/ui/load-error";
import { ReasonAction } from "@/components/ui/reason-action";
import { showApiError } from "@/lib/form-error";
import { ASSEMBLY_STATUSES } from "@/lib/orders";
import { usePermissions } from "@/lib/session";
import {
  adminOrderKey,
  changeTicket,
  getTicket,
  ordersKey,
  type Ticket,
  ticketKey,
  ticketsKey,
} from "./api";
import { ReplacePart } from "./replace-part";
import { SerialFields } from "./serial-fields";
import { serialsSchema, toLines, toSerials } from "./ship-schema";

export type ChangeTicket = (step: string, body?: unknown) => Promise<void>;

export function AssemblyTicket({ code }: { code: string }) {
  const queryClient = useQueryClient();
  const ticket = useQuery({ queryKey: ticketKey(code), queryFn: () => getTicket(code) });
  if (ticket.error) {
    return <LoadError error={ticket.error} retry={() => void ticket.refetch()} />;
  }
  if (!ticket.data) {
    return <p className="mt-6 text-ink-muted">Đang tải phiếu lắp ráp…</p>;
  }
  const change: ChangeTicket = async (step, body) => {
    try {
      queryClient.setQueryData(ticketKey(code), await changeTicket(code, step, body));
      await queryClient.invalidateQueries({ queryKey: adminOrderKey(code) });
    } finally {
      void queryClient.invalidateQueries({ queryKey: [...ticketsKey, "list"] });
      void queryClient.invalidateQueries({ queryKey: [...ordersKey, "list"] });
    }
  };
  const { summary, machines, result } = ticket.data;
  return (
    <section
      aria-label="Phiếu lắp ráp"
      className="mt-6 max-w-3xl rounded-panel bg-surface-muted p-5 sm:p-7"
    >
      <h2 className="text-xl font-semibold">Phiếu lắp ráp</h2>
      <p className="mt-1 wrap-anywhere">
        {ASSEMBLY_STATUSES[summary.status]}
        {summary.technician ? `, ${summary.technician} phụ trách` : ", chưa có người nhận"}
      </p>
      {summary.onHold && <p className="mt-1 text-danger">Tạm dừng vì khách đang xin hủy đơn.</p>}
      {result && <p className="mt-1 wrap-anywhere whitespace-pre-line">Kết quả: {result}</p>}
      <ul className="mt-3 flex flex-col gap-2">
        {machines.map((machine, index) => (
          <li key={index} className="wrap-anywhere">
            <span className="font-medium">
              {machine.name} x {machine.quantity}
            </span>
            <span className="block text-sm text-ink-muted">
              {machine.parts.map((part) => `${part.name} x ${part.quantity}`).join(", ")}
            </span>
          </li>
        ))}
      </ul>
      {!summary.onHold && <Steps ticket={ticket.data} change={change} />}
    </section>
  );
}

function Steps({ ticket, change }: { ticket: Ticket; change: ChangeTicket }) {
  const permissions = usePermissions();
  const { status, technician } = ticket.summary;
  const mayMoveGoods = permissions.includes("stock:write");
  const mayWork = permissions.includes("assembly:process");
  const open = status !== "PASSED" && status !== "CANCELLED";
  return (
    <div className="mt-4 flex flex-wrap gap-2">
      {mayMoveGoods && status === "WAITING" && <IssueParts goods={ticket.goods} change={change} />}
      {mayWork && open && (
        <ConfirmAction
          trigger={{
            variant: technician ? "ghost" : "primary",
            children: technician ? "Nhận thay" : "Nhận phiếu",
          }}
          title="Nhận phiếu lắp ráp?"
          description="Bạn sẽ là người lắp và ghi kết quả kiểm tra."
          confirm="Đồng ý nhận"
          onConfirm={() => change("accept")}
        />
      )}
      {mayWork && technician && status === "ASSEMBLING" && (
        <ConfirmAction
          trigger={{ children: "Lắp xong" }}
          title="Chuyển sang kiểm tra?"
          description="Máy đã lắp đủ linh kiện và bắt đầu chạy thử."
          confirm="Bắt đầu kiểm tra"
          onConfirm={() => change("test")}
        />
      )}
      {mayMoveGoods && status === "ASSEMBLING" && (
        <ReplacePart goods={ticket.goods} onReplace={(body) => change("replace", body)} />
      )}
      {mayWork && technician && status === "TESTING" && (
        <>
          <ReasonAction
            trigger={{ children: "Kiểm tra đạt" }}
            title="Máy kiểm tra đạt?"
            description="Sau bước này kho giao được máy cho khách."
            label="Kết quả kiểm tra"
            confirm="Xác nhận đạt"
            onConfirm={(result) => change("pass", { result })}
          />
          <ReasonAction
            trigger={{ variant: "secondary", children: "Chưa đạt" }}
            title="Máy chưa đạt?"
            description="Phiếu quay lại bước lắp để thay linh kiện hoặc sửa."
            label="Lỗi phát hiện"
            confirm="Quay lại bước lắp"
            onConfirm={(result) => change("fail", { result })}
          />
        </>
      )}
    </div>
  );
}

function IssueParts({ goods, change }: { goods: Ticket["goods"]; change: ChangeTicket }) {
  const [open, setOpen] = useState(false);
  const {
    register,
    handleSubmit,
    setError,
    formState: { errors, isSubmitting },
  } = useForm({
    resolver: zodResolver(serialsSchema),
    defaultValues: { lines: toLines(goods) },
  });
  const submit = handleSubmit(async ({ lines }) => {
    try {
      await change("issue", { serials: toSerials(lines) });
      setOpen(false);
    } catch (error) {
      showApiError(error, setError, []);
    }
  });
  return (
    <Dialog open={open} onOpenChange={setOpen}>
      <DialogTrigger asChild>
        <Button>Giao linh kiện</Button>
      </DialogTrigger>
      <DialogContent
        title="Giao linh kiện cho kỹ thuật viên"
        description="Hệ thống lập phiếu xuất và trừ tồn kho ngay."
      >
        <form method="post" onSubmit={submit} noValidate className="flex flex-col gap-4">
          <SerialFields
            goods={goods}
            field={(index) => ({
              error: errors.lines?.[index]?.serials?.message,
              ...register(`lines.${index}.serials`),
            })}
          />
          <FormAlert message={errors.root?.message} />
          <Button type="submit" loading={isSubmitting} className="self-start">
            Xuất linh kiện
          </Button>
        </form>
      </DialogContent>
    </Dialog>
  );
}
