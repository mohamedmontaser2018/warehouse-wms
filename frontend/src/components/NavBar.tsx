"use client";

import Link from "next/link";
import { useAuth } from "@/hooks/useAuth";

export function NavBar() {
  const { isAuthenticated, username, logout, hasPermission } = useAuth();

  if (!isAuthenticated) return null;

  return (
    <nav className="border-b border-slate-200 bg-white px-6 py-3 flex items-center justify-between">
      <div className="flex items-center gap-6">
        <span className="font-semibold text-slate-900">WMS</span>
        {hasPermission("INVENTORY_VIEW") && (
          <Link href="/dashboard" className="text-sm text-slate-600 hover:text-slate-900">
            Dashboard
          </Link>
        )}
        {hasPermission("RECEIPT_VIEW") && (
          <Link href="/receipts" className="text-sm text-slate-600 hover:text-slate-900">
            Receipts
          </Link>
        )}
        {hasPermission("PICK_VIEW") && (
          <Link href="/pick-orders" className="text-sm text-slate-600 hover:text-slate-900">
            Pick Orders
          </Link>
        )}
        {hasPermission("CYCLECOUNT_VIEW") && (
          <Link href="/cycle-counts" className="text-sm text-slate-600 hover:text-slate-900">
            Cycle Counts
          </Link>
        )}
        {hasPermission("MASTERDATA_VIEW") && (
          <Link href="/master-data" className="text-sm text-slate-600 hover:text-slate-900">
            Master Data
          </Link>
        )}
      </div>
      <div className="flex items-center gap-4 text-sm text-slate-600">
        <span>{username}</span>
        <button onClick={logout} className="text-slate-500 hover:text-slate-900 underline">
          Log out
        </button>
      </div>
    </nav>
  );
}
