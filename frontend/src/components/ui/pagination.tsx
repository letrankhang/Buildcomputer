import { Button } from "./button";

type PaginationProps = {
  page: number;
  size: number;
  total: number;
  onChange: (page: number) => void;
};

export function Pagination({ page, size, total, onChange }: PaginationProps) {
  const pages = Math.max(1, Math.ceil(total / size));
  return (
    <nav aria-label="Phân trang" className="mt-4 flex flex-wrap items-center gap-3">
      <Button
        variant="secondary"
        size="sm"
        disabled={page === 0}
        onClick={() => onChange(page - 1)}
      >
        Trang trước
      </Button>
      <span className="text-sm">
        Trang {page + 1}/{pages}, {total} kết quả
      </span>
      <Button
        variant="secondary"
        size="sm"
        disabled={page + 1 >= pages}
        onClick={() => onChange(page + 1)}
      >
        Trang sau
      </Button>
    </nav>
  );
}
