import type { ReactNode } from "react";
import { Button } from "@/components/ui/button";
import { formatMoney } from "@/lib/format";
import { type Slot, SLOTS } from "./build-url";
import type { BuildCheck, Finding } from "./use-build";

const LEVELS: Partial<Record<Finding["level"], string>> = {
  ERROR: "Không tương thích",
  UNKNOWN: "Chưa kiểm tra được",
  WARNING: "Lưu ý",
};

type SummaryProps = { check: BuildCheck; onChange: (slot: Slot) => void; children: ReactNode };

export function Summary({ check, onChange, children }: SummaryProps) {
  const chosen = new Set(check.items.map((item) => item.slot));
  const replaceable = ({ level, slots }: Finding) =>
    level !== "ERROR" || slots.length > 3
      ? []
      : slots.filter((slot) => chosen.has(slot) && !SLOTS[slot].repeatable);
  return (
    <section
      aria-label="Tổng kết cấu hình"
      className="h-fit rounded-panel bg-surface-muted p-5 sm:p-7 lg:sticky lg:top-18"
    >
      <p className="flex justify-between gap-4 text-lg font-semibold">
        <span>Tổng tiền</span>
        <span>{formatMoney(check.total)}</span>
      </p>
      {check.estimatedWatt > 0 && (
        <p className="mt-2 text-sm text-ink-muted">
          Tiêu thụ khoảng {check.estimatedWatt}W, nên chọn nguồn từ {check.recommendedPsuWatt}W.
        </p>
      )}
      <div role="status">
        {check.purchasable && <p className="mt-3 font-medium">Cấu hình đủ phần và tương thích.</p>}
        {check.missingSlots.length > 0 && (
          <p className="mt-3">
            Còn thiếu: {check.missingSlots.map((slot) => SLOTS[slot].label).join(", ")}.
          </p>
        )}
        <ul className="mt-3 flex flex-col gap-3">
          {check.results.map((finding) => (
            <li key={finding.rule} className="border-t border-line pt-3">
              <p className={finding.level === "ERROR" ? "font-medium text-danger" : "font-medium"}>
                {LEVELS[finding.level]}
              </p>
              <p className="text-sm wrap-anywhere">{finding.message}</p>
              <div className="flex flex-wrap gap-2">
                {replaceable(finding).map((slot) => (
                  <Button
                    key={slot}
                    size="sm"
                    variant="secondary"
                    className="mt-2"
                    onClick={() => onChange(slot)}
                  >
                    Xem {SLOTS[slot].label} thay thế
                  </Button>
                ))}
              </div>
            </li>
          ))}
        </ul>
      </div>
      {children}
    </section>
  );
}
