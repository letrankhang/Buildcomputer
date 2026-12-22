import type { Metadata } from "next";
import { RequireLogin } from "@/features/auth/require-login";
import { SavedList } from "@/features/builder/saved-list";

export const metadata: Metadata = { title: "Cấu hình của bạn", robots: { index: false } };

export default function SavedBuildsPage() {
  return (
    <>
      <h1 className="mb-6 text-3xl font-semibold">Cấu hình của bạn</h1>
      <RequireLogin>
        <SavedList />
      </RequireLogin>
    </>
  );
}
