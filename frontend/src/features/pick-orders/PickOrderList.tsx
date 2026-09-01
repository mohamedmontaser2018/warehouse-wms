"use client";

import { useEffect, useState } from "react";
import Link from "next/link";
import { pickOrderService } from "@/services/pickOrderService";
import { PickOrderResponse } from "@/types/api";
import { StatusBadge } from "@/components/StatusBadge";
import { ErrorBanner } from "@/components/ErrorBanner";
import { ApiError } from "@/utils/apiError";

export function PickOrderList() {
  const [orders, setOrders] = useState<PickOrderResponse[]>([]);
  const [error, setError] = useState<string | null>(null);

  useEffect(() => {
    pickOrderService
      .list()
      .then(setOrders)
      .catch((e) => setError(e instanceof ApiError ? e.message : "Failed to load pick orders."));
  }, []);

  return (
    <div>
      <ErrorBanner message={error} />
      <table className="w-full border-collapse text-sm">
        <thead>
          <tr className="border-b border-slate-200 text-left text-slate-500">
            <th className="py-2 pr-4">Pick order #</th>
            <th className="py-2 pr-4">Type</th>
            <th className="py-2 pr-4">Lines</th>
            <th className="py-2 pr-4">Status</th>
          </tr>
        </thead>
        <tbody>
          {orders.map((o) => (
            <tr key={o.id} className="border-b border-slate-100 hover:bg-slate-50">
              <td className="py-2 pr-4">
                <Link href={`/pick-orders/${o.id}`} className="text-blue-700 hover:underline">
                  {o.pickOrderNumber}
                </Link>
              </td>
              <td className="py-2 pr-4">{o.orderType}</td>
              <td className="py-2 pr-4">{o.lines.length}</td>
              <td className="py-2 pr-4">
                <StatusBadge status={o.pickStatus} />
              </td>
            </tr>
          ))}
          {orders.length === 0 && (
            <tr>
              <td colSpan={4} className="py-6 text-center text-slate-400">
                No pick orders yet.
              </td>
            </tr>
          )}
        </tbody>
      </table>
    </div>
  );
}
