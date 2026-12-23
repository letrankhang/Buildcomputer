import type { Metadata } from "next";
import { SharedBuild } from "@/features/builder/shared-build";

export const metadata: Metadata = {
  title: "Cấu hình được chia sẻ",
  robots: { index: false },
};

type SharedPageProps = { params: Promise<{ code: string }> };

export default async function SharedBuildPage({ params }: SharedPageProps) {
  const { code } = await params;
  return (
    <>
      <h1 className="display text-[2rem] sm:text-5xl">Cấu hình được chia sẻ</h1>
      <SharedBuild code={decodeURIComponent(code)} />
    </>
  );
}
