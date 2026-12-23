import type { ComponentProps } from "react";

type CheckboxProps = Omit<ComponentProps<"input">, "type"> & { label: string };

export function Checkbox({ label, ...props }: CheckboxProps) {
  return (
    <label className="flex items-center gap-2">
      <input {...props} type="checkbox" className="size-6 shrink-0" />
      {label}
    </label>
  );
}
