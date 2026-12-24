"use client";

import { keepPreviousData, useQuery, useQueryClient } from "@tanstack/react-query";
import { useState } from "react";
import { Button } from "@/components/ui/button";
import { ConfirmAction } from "@/components/ui/confirm-action";
import { Dialog, DialogContent, DialogTrigger } from "@/components/ui/dialog";
import { LoadError } from "@/components/ui/load-error";
import { Pagination } from "@/components/ui/pagination";
import { toast } from "@/components/ui/toaster";
import { formatDateTime, formatNumber } from "@/lib/format";
import { type Campaign, campaignsKey, changeCampaign, getCampaigns } from "./api";
import { CampaignForm } from "./campaign-form";

const STATUSES: Record<Campaign["status"], string> = {
  DRAFT: "Bản nháp",
  SENDING: "Đang gửi",
  STOPPED: "Đã dừng",
  DONE: "Đã gửi xong",
};

export function Campaigns() {
  const [page, setPage] = useState(0);
  const campaigns = useQuery({
    queryKey: [...campaignsKey, page],
    queryFn: () => getCampaigns(page),
    placeholderData: keepPreviousData,
    refetchInterval: ({ state }) =>
      state.data?.page.items.some(({ status }) => status === "SENDING") ? 5_000 : false,
  });
  return (
    <div className="max-w-3xl">
      <div className="flex flex-wrap items-center justify-between gap-3">
        <h1 className="text-2xl font-semibold">Email khuyến mãi</h1>
        <CampaignDialog title="Soạn email" />
      </div>
      {campaigns.data && (
        <p className="mt-2 text-ink-muted">
          {formatNumber(campaigns.data.subscribers)} khách đang đồng ý nhận tin.
        </p>
      )}
      {campaigns.error && (
        <LoadError error={campaigns.error} retry={() => void campaigns.refetch()} />
      )}
      {campaigns.data?.page.total === 0 && <p className="mt-6">Chưa có email nào.</p>}
      <ul className="mt-6 flex flex-col gap-4">
        {campaigns.data?.page.items.map((campaign) => (
          <li key={campaign.id} className="rounded-panel bg-surface-muted p-5 sm:p-7">
            <h2 className="font-semibold wrap-anywhere">{campaign.subject}</h2>
            <p className="text-sm text-ink-muted">{describe(campaign)}</p>
            <p className="mt-2 line-clamp-4 whitespace-pre-line wrap-anywhere">
              {campaign.content}
            </p>
            <Steps campaign={campaign} subscribers={campaigns.data.subscribers} />
          </li>
        ))}
      </ul>
      {campaigns.data && campaigns.data.page.total > 0 && (
        <Pagination
          page={page}
          size={campaigns.data.page.size}
          total={campaigns.data.page.total}
          onChange={setPage}
        />
      )}
    </div>
  );
}

function describe({ status, sent, failed, createdAt, startedAt }: Campaign) {
  return [
    STATUSES[status],
    startedAt ? `gửi từ ${formatDateTime(startedAt)}` : `soạn lúc ${formatDateTime(createdAt)}`,
    startedAt && `đã gửi ${formatNumber(sent)}`,
    failed > 0 && `lỗi ${formatNumber(failed)}`,
  ]
    .filter(Boolean)
    .join(", ");
}

function Steps({ campaign, subscribers }: { campaign: Campaign; subscribers: number }) {
  const queryClient = useQueryClient();
  const { id, subject, status } = campaign;

  async function change(step: "test" | "send" | "stop") {
    try {
      await changeCampaign(id, step);
    } finally {
      await queryClient.invalidateQueries({ queryKey: campaignsKey });
    }
  }

  return (
    <div className="mt-3 flex flex-wrap gap-2 empty:hidden">
      {status === "DRAFT" && <CampaignDialog title="Sửa" campaign={campaign} />}
      {status === "DRAFT" && (
        <ConfirmAction
          trigger={{ size: "sm", variant: "secondary", children: "Gửi thử cho tôi" }}
          title="Gửi thử một email?"
          description="Email chỉ gửi tới địa chỉ của tài khoản bạn đang dùng."
          confirm="Gửi thử"
          onConfirm={async () => {
            await change("test");
            toast.success("Đã gửi thử, hãy kiểm tra hộp thư");
          }}
        />
      )}
      {(status === "DRAFT" || status === "STOPPED") && (
        <ConfirmAction
          trigger={{ size: "sm", children: status === "DRAFT" ? "Gửi cho khách" : "Gửi tiếp" }}
          title={`Gửi "${subject}"?`}
          description={`Gửi tới ${formatNumber(subscribers)} khách đã đồng ý nhận tin, mỗi khách một email.`}
          confirm="Đồng ý gửi"
          onConfirm={() => change("send")}
        />
      )}
      {status === "SENDING" && (
        <ConfirmAction
          trigger={{ size: "sm", variant: "secondary", children: "Dừng gửi" }}
          title="Dừng gửi email này?"
          description="Khách đã nhận thì không thu lại được. Có thể gửi tiếp sau."
          confirm="Đồng ý dừng"
          onConfirm={() => change("stop")}
        />
      )}
    </div>
  );
}

function CampaignDialog({ title, campaign }: { title: string; campaign?: Campaign }) {
  const [open, setOpen] = useState(false);
  return (
    <Dialog open={open} onOpenChange={setOpen}>
      <DialogTrigger asChild>
        <Button size="sm" variant={campaign ? "secondary" : "primary"}>
          {title}
        </Button>
      </DialogTrigger>
      <DialogContent
        title={title}
        description="Hệ thống tự thêm [QC] vào tiêu đề và đường dẫn hủy nhận tin ở cuối."
      >
        <CampaignForm campaign={campaign} onSaved={() => setOpen(false)} />
      </DialogContent>
    </Dialog>
  );
}
