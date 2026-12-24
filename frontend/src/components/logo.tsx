import { cn } from "@/lib/utils";

type LogoProps = { name: string; className?: string };

export function Logo({ name, className }: LogoProps) {
  return (
    <span className={cn("inline-flex items-center gap-2 text-lg font-semibold", className)}>
      <svg viewBox="0 0 32 32" aria-hidden className="size-7 shrink-0">
        <path d="M0 8h7v3H0zM0 14.5h7v3H0zM0 21h7v3H0z" fill="var(--color-line-strong)" />
        <path d="M9 2h18l4 4v20l-4 4H9l-4-4V6z" fill="var(--color-ink)" />
        <path
          d="M11 7h11l3.5 3.5v3.25L23.25 16l2.25 2.25v3.25L22 25H11zM15 10.75v3.5h5.5l1-1v-1.5l-1-1zM15 17.75v3.5h5.5l1-1v-1.5l-1-1z"
          fill="var(--color-surface)"
          fillRule="evenodd"
        />
      </svg>
      {name}
    </span>
  );
}
