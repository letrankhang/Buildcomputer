import { cva, type VariantProps } from "class-variance-authority";
import { LoaderCircle } from "lucide-react";
import { Slot } from "radix-ui";
import type { ComponentProps } from "react";
import { cn } from "@/lib/utils";

const buttonVariants = cva(
  "inline-flex cursor-pointer items-center justify-center gap-2 rounded-full text-center transition-colors disabled:cursor-not-allowed",
  {
    variants: {
      variant: {
        primary:
          "bg-primary text-on-primary hover:bg-primary-strong disabled:bg-control disabled:text-ink-muted",
        secondary:
          "border border-line-strong text-ink hover:bg-ink/6 disabled:border-control disabled:bg-control disabled:text-ink-muted",
        ghost: "text-ink hover:bg-ink/6 disabled:text-ink-muted",
        remove:
          "text-danger underline-offset-4 hover:bg-danger/10 hover:underline disabled:text-ink-muted",
        danger:
          "bg-danger text-on-primary hover:bg-danger-strong disabled:bg-control disabled:text-ink-muted",
      },
      size: {
        sm: "min-h-8 px-4 py-1.5 text-xs",
        md: "min-h-11 px-6 py-2",
      },
    },
    defaultVariants: { variant: "primary", size: "md" },
  },
);

type ButtonProps = ComponentProps<"button"> &
  VariantProps<typeof buttonVariants> & {
    loading?: boolean;
    asChild?: boolean;
  };

export function Button({
  variant,
  size,
  loading = false,
  asChild = false,
  className,
  disabled,
  type = "button",
  children,
  ...props
}: ButtonProps) {
  const classes = cn(buttonVariants({ variant, size }), className);
  if (asChild) {
    return (
      <Slot.Root className={classes} {...props}>
        {children}
      </Slot.Root>
    );
  }
  return (
    <button
      type={type}
      className={classes}
      disabled={disabled || loading}
      aria-busy={loading || undefined}
      {...props}
    >
      {loading && <LoaderCircle aria-hidden className="size-4 motion-safe:animate-spin" />}
      {children}
    </button>
  );
}
