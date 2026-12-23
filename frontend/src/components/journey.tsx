import { formatDateTime } from "@/lib/format";
import { PARCEL_STATUSES, type ParcelStep } from "@/lib/parcels";

export function Journey({ steps }: { steps: ParcelStep[] }) {
  if (steps.length === 0) {
    return null;
  }
  return (
    <section className="mt-8">
      <h2 className="text-xl font-semibold">Hành trình giao hàng</h2>
      <ol className="mt-3 border-l-2 border-line">
        {steps.map(({ status, place, happenedAt }, index) => (
          <li key={`${status}-${happenedAt}`} className="relative pb-4 pl-5 wrap-anywhere">
            <span
              aria-hidden
              className={`absolute top-1.5 -left-[7px] size-3 rounded-full ${index === 0 ? "bg-primary" : "bg-line-strong"}`}
            />
            <span className="font-medium">{PARCEL_STATUSES[status]}</span>
            {place && <span className="block">{place}</span>}
            <span className="block text-sm text-ink-muted">{formatDateTime(happenedAt)}</span>
          </li>
        ))}
      </ol>
    </section>
  );
}
