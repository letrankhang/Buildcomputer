"use client";

import { LayoutDashboard, LogOut, UserRound } from "lucide-react";
import Link from "next/link";
import { useState } from "react";
import { Button } from "@/components/ui/button";
import { toast } from "@/components/ui/toaster";
import { ApiError } from "@/lib/api-error";
import { logout, usePermissions, useSession } from "@/lib/session";

const ITEM = "px-2";
const NAME = "sr-only";

export function AccountMenu({ inAdmin = false }: { inAdmin?: boolean }) {
  const status = useSession((session) => session.status);
  const isStaff = usePermissions().length > 0;
  const [leaving, setLeaving] = useState(false);

  if (status === "loading") {
    return null;
  }
  if (status === "anonymous") {
    return (
      <Button asChild variant="ghost" size="sm">
        <Link href="/dang-nhap">Đăng nhập</Link>
      </Button>
    );
  }

  async function leave() {
    setLeaving(true);
    try {
      await logout();
    } catch (error) {
      toast.error(
        error instanceof ApiError ? error.message : "Không đăng xuất được, vui lòng thử lại",
      );
    } finally {
      setLeaving(false);
    }
  }

  return (
    <div className="flex items-center">
      {isStaff && !inAdmin && (
        <Button asChild variant="ghost" size="sm">
          <Link href="/admin" title="Quản trị" className={ITEM}>
            <LayoutDashboard aria-hidden className="size-5" />
            <span className={NAME}>Quản trị</span>
          </Link>
        </Button>
      )}
      <Button asChild variant="ghost" size="sm">
        <Link href="/tai-khoan" title="Tài khoản" className={ITEM}>
          <UserRound aria-hidden className="size-5" />
          <span className={NAME}>Tài khoản</span>
        </Link>
      </Button>
      <Button
        variant="ghost"
        size="sm"
        title="Đăng xuất"
        className={ITEM}
        loading={leaving}
        onClick={leave}
      >
        <LogOut aria-hidden className="size-5" />
        <span className={NAME}>Đăng xuất</span>
      </Button>
    </div>
  );
}
