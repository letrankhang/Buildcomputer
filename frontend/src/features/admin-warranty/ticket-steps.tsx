"use client";

import { useQueryClient } from "@tanstack/react-query";
import { ConfirmAction } from "@/components/ui/confirm-action";
import { Input } from "@/components/ui/input";
import { ReasonAction } from "@/components/ui/reason-action";
import { Select } from "@/components/ui/select";
import { formatNumber } from "@/lib/format";
import { usePermissions } from "@/lib/session";
import { type AdminTicket, changeTicket, warrantyKey } from "./api";
import { StepDialog } from "./step-dialog";

export function TicketSteps({ data }: { data: AdminTicket }) {
  const queryClient = useQueryClient();
  const permissions = usePermissions();
  const { summary, item } = data.ticket;
  const mayProcess = permissions.includes("warranty:process");
  const mayMoveGoods = permissions.includes("stock:write");
  const working = summary.status === "PROCESSING";

  async function change(step: string, body?: unknown) {
    try {
      await changeTicket(summary.id, step, body);
    } finally {
      await queryClient.invalidateQueries({ queryKey: warrantyKey });
    }
  }

  return (
    <div className="mt-4 flex flex-wrap gap-2">
      {summary.status === "RECEIVED" && mayProcess && (
        <ConfirmAction
          trigger={{ children: "Nhận xử lý" }}
          title={`Nhận xử lý phiếu ${summary.code}?`}
          description="Khách nhận email báo phiếu đang được xử lý."
          confirm="Đồng ý nhận"
          onConfirm={() => change("accept")}
        />
      )}
      {working && mayProcess && (
        <ReasonAction
          trigger={{ variant: "secondary", children: "Ghi nhật ký sửa chữa" }}
          title="Ghi nhật ký sửa chữa"
          description="Chỉ nhân viên xem được ghi chú này."
          label="Nội dung"
          confirm="Lưu ghi chú"
          onConfirm={(note) => change("logs", { note })}
        />
      )}
      {working && mayProcess && summary.kind === "WARRANTY" && (
        <ReasonAction
          trigger={{ children: "Đã sửa xong" }}
          title="Hoàn tất phiếu bảo hành?"
          description="Khách nhận email có kết quả này."
          label="Kết quả sửa chữa"
          confirm="Hoàn tất"
          onConfirm={(note) => change("repaired", { note })}
        />
      )}
      {working && mayMoveGoods && !data.goodsBack && (
        <StepDialog
          label="Đổi sản phẩm mới"
          description="Hệ thống lập phiếu nhận hàng cũ và xuất hàng mới. Hạn bảo hành còn lại chuyển sang sản phẩm mới."
          confirm="Đổi và hoàn tất"
          onConfirm={(form) =>
            change("exchange", {
              resellable: form.get("resellable") === "true",
              newSerial: form.get("newSerial")?.toString().trim() || undefined,
            })
          }
        >
          {item.serial && (
            <Input label="Serial sản phẩm mới" name="newSerial" required maxLength={64} />
          )}
          <GoodsState />
        </StepDialog>
      )}
      {working && mayMoveGoods && summary.kind === "RETURN" && !data.goodsBack && (
        <StepDialog
          label="Nhận hàng để hoàn tiền"
          description="Kiểm tra hàng trước. Hệ thống lập phiếu nhận hàng về kho ngay."
          confirm="Đồng ý nhận hàng"
          onConfirm={(form) =>
            change("take-back", { resellable: form.get("resellable") === "true" })
          }
        >
          <GoodsState />
        </StepDialog>
      )}
      {working && mayProcess && data.goodsBack && (
        <StepDialog
          label="Hoàn tiền"
          description="Khoản hoàn tiền sẽ chờ Admin duyệt trong đơn hàng."
          confirm="Yêu cầu hoàn tiền"
          onConfirm={(form) =>
            change("refund", { amount: Number(String(form.get("amount")).replace(/\D/g, "")) })
          }
        >
          <Input
            label="Số tiền hoàn (đồng)"
            name="amount"
            inputMode="numeric"
            required
            defaultValue={data.paid === undefined ? "" : formatNumber(data.paid)}
          />
        </StepDialog>
      )}
      {(summary.status === "RECEIVED" || working) && mayProcess && !data.goodsBack && (
        <ReasonAction
          trigger={{ variant: "remove", children: "Từ chối" }}
          title={`Từ chối phiếu ${summary.code}?`}
          description="Khách nhận email có lý do này."
          confirm="Đồng ý từ chối"
          danger
          onConfirm={(note) => change("reject", { note })}
        />
      )}
    </div>
  );
}

function GoodsState() {
  return (
    <Select label="Tình trạng hàng nhận về" name="resellable">
      <option value="false">Lỗi, không bán lại</option>
      <option value="true">Còn tốt, đưa về tồn bán</option>
    </Select>
  );
}
