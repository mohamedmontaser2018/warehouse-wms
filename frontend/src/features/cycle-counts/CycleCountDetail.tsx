"use client";

import { useEffect, useState } from "react";
import { cycleCountService } from "@/services/cycleCountService";
import { CycleCountResponse } from "@/types/api";
import { StatusBadge } from "@/components/StatusBadge";
import { ErrorBanner } from "@/components/ErrorBanner";
import { NoticeBanner } from "@/components/NoticeBanner";
import { ApiError } from "@/utils/apiError";
import { useAuth } from "@/hooks/useAuth";

export function CycleCountDetail({ cycleCountId }: { cycleCountId: number }) {
  const [count, setCount] = useState<CycleCountResponse | null>(null);
  const [error, setError] = useState<string | null>(null);
  const [notice, setNotice] = useState<string | null>(null);
  const [draftQty, setDraftQty] = useState<Record<number, string>>({});
  const [busyLineId, setBusyLineId] = useState<number | null>(null);
  const [posting, setPosting] = useState(false);
  const { hasPermission } = useAuth();

  function reload() {
    cycleCountService
      .get(cycleCountId)
      .then(setCount)
      .catch((e) => setError(e instanceof ApiError ? e.message : "Failed to load cycle count."));
  }

  useEffect(reload, [cycleCountId]);

  async function submitCount(lineId: number) {
    const value = draftQty[lineId];
    const qty = Number(value);
    if (!value || Number.isNaN(qty) || qty < 0) {
      setError("Counted quantity must be zero or greater.");
      return;
    }
    setBusyLineId(lineId);
    setError(null);
    setNotice(null);
    try {
      const updated = await cycleCountService.enterCount(cycleCountId, lineId, value);
      setCount(updated);
      setNotice(`Recorded count for line ${lineId}.`);
    } catch (e) {
      setError(e instanceof ApiError ? e.message : "Failed to record count.");
    } finally {
      setBusyLineId(null);
    }
  }

  async function post() {
    setPosting(true);
    setError(null);
    setNotice(null);
    try {
      const updated = await cycleCountService.post(cycleCountId);
      setCount(updated);
      setNotice("Cycle count posted - on-hand quantities adjusted to match the physical count.");
    } catch (e) {
      setError(e instanceof ApiError ? e.message : "Failed to post cycle count.");
    } finally {
      setPosting(false);
    }
  }

  if (!count) return <ErrorBanner message={error} />;

  const allCounted = count.lines.every((l) => l.lineStatus === "COUNTED" || l.lineStatus === "POSTED");
  const canPost = hasPermission("CYCLECOUNT_POST") && count.countStatus !== "POSTED" && allCounted && count.lines.length > 0;

  return (
    <div className="max-w-3xl">
      <ErrorBanner message={error} />
      <NoticeBanner message={notice} />

      <div className="mb-4 flex items-center justify-between">
        <h2 className="text-xl font-semibold">{count.cycleCountNumber}</h2>
        <StatusBadge status={count.countStatus} />
      </div>

      <table className="mb-6 w-full border-collapse text-sm">
        <thead>
          <tr className="border-b border-slate-200 text-left text-slate-500">
            <th className="py-2 pr-4">Item</th>
            <th className="py-2 pr-4">Locator</th>
            <th className="py-2 pr-4">System qty</th>
            <th className="py-2 pr-4">Counted qty</th>
            <th className="py-2 pr-4">Variance</th>
            <th className="py-2 pr-4">Status</th>
            {hasPermission("CYCLECOUNT_COUNT") && <th className="py-2 pr-4"></th>}
          </tr>
        </thead>
        <tbody>
          {count.lines.map((l) => (
            <tr key={l.id} className="border-b border-slate-100">
              <td className="py-2 pr-4">{l.itemSku}</td>
              <td className="py-2 pr-4">{l.locatorCode}</td>
              <td className="py-2 pr-4">{l.systemQuantity}</td>
              <td className="py-2 pr-4">{l.countedQuantity ?? "-"}</td>
              <td className="py-2 pr-4">{l.variance ?? "-"}</td>
              <td className="py-2 pr-4">
                <StatusBadge status={l.lineStatus} />
              </td>
              {hasPermission("CYCLECOUNT_COUNT") && (
                <td className="py-2 pr-4">
                  {l.lineStatus === "PENDING" && (
                    <div className="flex gap-1">
                      <input
                        className="w-20 rounded-md border border-slate-300 px-2 py-1 text-xs"
                        placeholder="qty"
                        value={draftQty[l.id] ?? ""}
                        onChange={(e) => setDraftQty((prev) => ({ ...prev, [l.id]: e.target.value }))}
                      />
                      <button
                        onClick={() => submitCount(l.id)}
                        disabled={busyLineId === l.id}
                        className="rounded-md border border-slate-300 px-2 py-1 text-xs hover:bg-slate-50 disabled:opacity-50"
                      >
                        {busyLineId === l.id ? "Saving..." : "Save"}
                      </button>
                    </div>
                  )}
                </td>
              )}
            </tr>
          ))}
        </tbody>
      </table>

      {canPost && (
        <button
          onClick={post}
          disabled={posting}
          className="rounded-md bg-emerald-700 px-4 py-2 text-sm font-medium text-white hover:bg-emerald-800 disabled:opacity-50"
        >
          {posting ? "Posting..." : "Post cycle count"}
        </button>
      )}
    </div>
  );
}
