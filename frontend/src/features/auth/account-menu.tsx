"use client";

import Link from "next/link";
import { useState } from "react";
import { Button } from "@/components/ui/button";
import { toast } from "@/components/ui/toaster";
import { ApiError } from "@/lib/api-error";
import { logout, usePermissions, useSession } from "@/lib/session";

export function AccountMenu() {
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
    <div className="flex flex-wrap items-center justify-end">
      {isStaff && (
        <Button asChild variant="ghost" size="sm">
          <Link href="/admin">Quản trị</Link>
        </Button>
      )}
      <Button asChild variant="ghost" size="sm">
        <Link href="/tai-khoan">Tài khoản</Link>
      </Button>
      <Button variant="ghost" size="sm" loading={leaving} onClick={leave}>
        Đăng xuất
      </Button>
    </div>
  );
}
