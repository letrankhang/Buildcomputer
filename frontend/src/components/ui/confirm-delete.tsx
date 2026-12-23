import { ConfirmAction } from "./confirm-action";

type ConfirmDeleteProps = {
  name: string;
  onDelete: () => Promise<unknown>;
};

export function ConfirmDelete({ name, onDelete }: ConfirmDeleteProps) {
  return (
    <ConfirmAction
      trigger={{
        variant: "remove",
        size: "sm",
        "aria-label": `Xóa ${name}`,
        children: "Xóa",
      }}
      title={`Xóa ${name}?`}
      description="Không thể hoàn tác."
      confirm="Đồng ý xóa"
      danger
      onConfirm={onDelete}
    />
  );
}
