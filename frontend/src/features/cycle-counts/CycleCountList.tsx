"use client";

import { useEffect, useState } from "react";
import Link from "next/link";
import { cycleCountService } from "@/services/cycleCountService";
import { CycleCountResponse } from "@/types/api";
import { StatusBadge } from "@/components/StatusBadge";
import { ErrorBanner } from "@/components/ErrorBanner";
import { ApiError } from "@/utils/apiError";

export function CycleCountList() {
  const [counts, setCounts] = useState<CycleCountResponse[]>([]);
  const [error, setError] = useState<string | null>(null);

  useEffect(() => {
    cycleCountService
      .list()
      .then(setCounts)
      .catch((e) => setError(e instanceof ApiError ? e.message : "Failed to load cycle counts."));
  }, []);

  return (
    <div>
      <ErrorBanner message={error} />
      <table className="w-full border-collapse text-sm">
        <thead>
          <tr className="border-b border-slate-200 text-left text-slate-500">
            <th className="py-2 pr-4">Cycle count #</th>
            <th className="py-2 pr-4">Lines</th>
            <th className="py-2 pr-4">Status</th>
          </tr>
        </thead>
        <tbody>
          {counts.map((c) => (
            <tr key={c.id} className="border-b border-slate-100 hover:bg-slate-50">
              <td className="py-2 pr-4">
                <Link href={`/cycle-counts/${c.id}`} className="text-blue-700 hover:underline">
                  {c.cycleCountNumber}
                </Link>
              </td>
              <td className="py-2 pr-4">{c.lines.length}</td>
              <td className="py-2 pr-4">
                <StatusBadge status={c.countStatus} />
              </td>
            </tr>
          ))}
          {counts.length === 0 && (
            <tr>
              <td colSpan={3} className="py-6 text-center text-slate-400">
                No cycle counts yet.
              </td>
            </tr>
          )}
        </tbody>
      </table>
    </div>
  );
}
