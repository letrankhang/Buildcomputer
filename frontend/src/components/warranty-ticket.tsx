import Image from "next/image";
import { formatDateTime } from "@/lib/format";
import { CAUSES, describeItem, TICKET_KINDS, TICKET_STATUSES, type Ticket } from "@/lib/warranty";

export function WarrantyTicketFacts({ ticket }: { ticket: Ticket }) {
  const { summary, item, cause, quantity, description, result, photos } = ticket;
  const facts = [
    ["Trạng thái", TICKET_STATUSES[summary.status]],
    [summary.status === "REJECTED" ? "Lý do từ chối" : "Kết quả", result],
    ["Yêu cầu", [TICKET_KINDS[summary.kind], cause && CAUSES[cause]].filter(Boolean).join(", ")],
    ["Sản phẩm", summary.name],
    ["Thông tin", describeItem(item)],
    ["Số lượng", item.serial ? "" : String(quantity)],
    ["Mô tả lỗi", description],
    ["Gửi lúc", formatDateTime(summary.createdAt)],
  ].filter(([, value]) => value);
  return (
    <>
      <dl className="mt-4 grid gap-x-6 gap-y-2 sm:grid-cols-[auto_1fr]">
        {facts.map(([name, value]) => (
          <div key={name} className="contents">
            <dt className="text-ink-muted">{name}</dt>
            <dd className="min-w-0 whitespace-pre-line wrap-anywhere">{value}</dd>
          </div>
        ))}
      </dl>
      {photos.length > 0 && (
        <ul className="mt-4 flex flex-wrap gap-3">
          {photos.map(({ url, thumbnailUrl }, index) => (
            <li key={url}>
              <a href={url} target="_blank" rel="noreferrer">
                <Image
                  src={thumbnailUrl}
                  alt={`Ảnh lỗi ${index + 1}`}
                  width={96}
                  height={96}
                  className="size-24 rounded-control border border-line object-cover"
                />
              </a>
            </li>
          ))}
        </ul>
      )}
    </>
  );
}
