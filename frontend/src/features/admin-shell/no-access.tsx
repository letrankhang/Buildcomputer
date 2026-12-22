import Link from "next/link";

export function NoAccess() {
  return (
    <>
      <h1 className="text-2xl font-semibold">Không có quyền</h1>
      <p className="mt-2 text-ink-muted">Tài khoản của bạn không có quyền xem trang này.</p>
      <Link href="/" className="mt-4 inline-block underline">
        Về trang chủ
      </Link>
    </>
  );
}
