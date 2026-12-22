import type { Metadata } from "next";
import { Dashboard } from "@/features/admin-report/dashboard";

export const metadata: Metadata = { title: "Tổng quan" };

export default function AdminHomePage() {
  return <Dashboard />;
}
