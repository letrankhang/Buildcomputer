"use client";

import { useMutation, useQueryClient } from "@tanstack/react-query";
import { Button } from "@/components/ui/button";
import { ConfirmAction } from "@/components/ui/confirm-action";
import { FormAlert } from "@/components/ui/form-alert";
import { ReasonAction } from "@/components/ui/reason-action";
import { errorMessage } from "@/lib/form-error";
import { formatMoney } from "@/lib/format";
import { usePermissions } from "@/lib/session";
import { type AdminOrder, adminOrderKey, changeOrder, getReceipt, ordersKey } from "./api";
import { ShipOrder } from "./ship-order";

export function OrderActions({ data }: { data: AdminOrder }) {
  const queryClient = useQueryClient();
  const permissions = usePermissions();
  const { order, cancelReason, goods, goodsReturned, refunds } = data;
  const { code, status, paymentStatus } = order;
  const cod = order.paymentMethod === "COD";
  const mayProcess = permissions.includes("order:process");
  const mayMoveGoods = permissions.includes("stock:write");
  const paymentDue =
    paymentStatus === "UNPAID" &&
    (cod
      ? status === "SHIPPING"
      : order.paymentMethod === "BANK_TRANSFER" &&
        (status === "PENDING" || status === "CANCELLED"));

  async function change(step: string, body?: unknown) {
    try {
      queryClient.setQueryData(adminOrderKey(code), await changeOrder(code, step, body));
    } finally {
      void queryClient.invalidateQueries({ queryKey: ordersKey });
    }
  }

  return (
    <>
      {cancelReason !== undefined && (
        <div className="mt-4 rounded-panel border border-danger p-4">
          <p className="wrap-anywhere">
            <span className="font-medium">Khách xin hủy đơn.</span> Lý do: {cancelReason}
          </p>
          {mayProcess && (
            <div className="mt-3">
              <ConfirmAction
                trigger={{ variant: "secondary", children: "Không đồng ý hủy" }}
                title="Tiếp tục xử lý đơn?"
                description="Yêu cầu hủy của khách sẽ được bỏ. Hãy gọi cho khách trước."
                confirm="Tiếp tục xử lý"
                onConfirm={() => change("decline-cancel")}
              />
            </div>
          )}
        </div>
      )}
      <div className="mt-4 flex flex-wrap gap-2">
        {paymentDue && permissions.includes("payment:confirm") && (
          <ReasonAction
            trigger={{ children: "Đã nhận tiền" }}
            title={`Đã nhận ${formatMoney(order.total)}?`}
            description={
              cod
                ? "Xác nhận khi đơn vị vận chuyển đã trả đủ tiền thu hộ."
                : `Đối chiếu sao kê với nội dung ${code} trước khi xác nhận.`
            }
            label="Ghi chú, ví dụ mã giao dịch"
            optional
            confirm="Xác nhận đã nhận"
            onConfirm={(note) => change("payment", { note })}
          />
        )}
        {status === "PENDING" && mayProcess && (cod || paymentStatus === "PAID") && (
          <ConfirmAction
            trigger={{ children: "Xác nhận đơn" }}
            title={`Xác nhận đơn ${code}?`}
            description="Đơn chuyển sang kho để chuẩn bị hàng."
            confirm="Đồng ý xác nhận"
            onConfirm={() => change("confirm")}
          />
        )}
        {mayMoveGoods &&
          cancelReason === undefined &&
          (order.assembly === undefined || order.assembly === "PASSED") &&
          (status === "PROCESSING" || (status === "DELIVERY_FAILED" && !goodsReturned)) && (
            <ShipOrder order={order} goods={goods} onShip={(request) => change("ship", request)} />
          )}
        {status === "SHIPPING" && mayProcess && (
          <>
            {paymentStatus === "PAID" && (
              <ConfirmAction
                trigger={{ children: "Hoàn thành" }}
                title={`Hoàn thành đơn ${code}?`}
                description="Khách đã nhận hàng. Đơn hoàn thành không đổi được nữa."
                confirm="Đồng ý hoàn thành"
                onConfirm={() => change("complete")}
              />
            )}
            <ReasonAction
              trigger={{ variant: "secondary", children: "Giao không thành công" }}
              title="Giao không thành công?"
              description="Khách sẽ thấy lý do này trong đơn hàng và email."
              confirm="Lưu"
              onConfirm={(reason) => change("delivery-failed", { reason })}
            />
          </>
        )}
        {status === "DELIVERY_FAILED" && !goodsReturned && mayMoveGoods && (
          <ConfirmAction
            trigger={{ variant: "secondary", children: "Nhận hàng về kho" }}
            title="Đã nhận lại hàng?"
            description="Kiểm tra hàng trước. Hệ thống lập phiếu và cộng lại tồn kho ngay."
            confirm="Đồng ý nhận"
            onConfirm={() => change("take-back")}
          />
        )}
        {mayProcess &&
          (status === "PENDING" ||
            status === "PROCESSING" ||
            (status === "DELIVERY_FAILED" && goodsReturned)) && (
            <ReasonAction
              trigger={{ variant: "ghost", children: "Hủy đơn" }}
              title={`Hủy đơn ${code}?`}
              description="Khách sẽ thấy lý do này. Đơn đã trả tiền sẽ chờ Admin duyệt hoàn tiền. Phí lắp ráp không hoàn khi máy đã bắt đầu lắp."
              confirm="Đồng ý hủy"
              danger
              onConfirm={(reason) => change("cancel", { reason })}
            />
          )}
        {permissions.includes("refund:approve") &&
          refunds
            .filter(({ approval }) => !approval)
            .map(({ id, amount }) => (
              <ConfirmAction
                key={id}
                trigger={{ children: `Duyệt hoàn tiền ${formatMoney(amount)}` }}
                title={`Đã hoàn ${formatMoney(amount)}?`}
                description="Chuyển tiền cho khách trước, rồi xác nhận ở đây."
                confirm="Đã hoàn tiền"
                onConfirm={() => change(`refunds/${id}/approve`)}
              />
            ))}
        <Receipt code={code} />
      </div>
    </>
  );
}

function Receipt({ code }: { code: string }) {
  const download = useMutation({
    mutationFn: () => getReceipt(code),
    onSuccess: (file) => {
      const link = document.createElement("a");
      link.href = URL.createObjectURL(file);
      link.download = `phieu-ban-hang-${code}.pdf`;
      link.click();
      URL.revokeObjectURL(link.href);
    },
  });
  return (
    <>
      <Button variant="secondary" loading={download.isPending} onClick={() => download.mutate()}>
        Tải phiếu bán hàng
      </Button>
      <FormAlert message={download.error ? errorMessage(download.error) : undefined} />
    </>
  );
}
