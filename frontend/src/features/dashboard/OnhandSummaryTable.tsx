"use client";

import { useEffect, useState } from "react";
import { reportingService } from "@/services/reportingService";
import { OnhandSummaryDto } from "@/types/api";
import { ErrorBanner } from "@/components/ErrorBanner";
import { ApiError } from "@/utils/apiError";

export function OnhandSummaryTable() {
  const [rows, setRows] = useState<OnhandSummaryDto[] | null>(null);
  const [error, setError] = useState<string | null>(null);

  useEffect(() => {
    reportingService
      .onhandSummary()
      .then(setRows)
      .catch((e) => setError(e instanceof ApiError ? e.message : "Failed to load on-hand inventory."));
  }, []);

  const totalOnHand = (rows ?? []).reduce((sum, r) => sum + Number(r.totalQuantity), 0);
  const totalAllocated = (rows ?? []).reduce((sum, r) => sum + Number(r.totalAllocated), 0);
  const totalAvailable = (rows ?? []).reduce((sum, r) => sum + Number(r.totalAvailable), 0);

  return (
    <div>
      <ErrorBanner message={error} />

      <div className="mb-6 grid grid-cols-3 gap-4">
        <div className="rounded-lg border border-slate-200 bg-white p-4">
          <div className="text-xs uppercase text-slate-500">Total on hand</div>
          <div className="text-2xl font-semibold text-slate-900">{totalOnHand}</div>
        </div>
        <div className="rounded-lg border border-slate-200 bg-white p-4">
          <div className="text-xs uppercase text-slate-500">Allocated</div>
          <div className="text-2xl font-semibold text-slate-900">{totalAllocated}</div>
        </div>
        <div className="rounded-lg border border-slate-200 bg-white p-4">
          <div className="text-xs uppercase text-slate-500">Available</div>
          <div className="text-2xl font-semibold text-slate-900">{totalAvailable}</div>
        </div>
      </div>

      <table className="w-full border-collapse text-sm">
        <thead>
          <tr className="border-b border-slate-200 text-left text-slate-500">
            <th className="py-2 pr-4">SKU</th>
            <th className="py-2 pr-4">Barcode</th>
            <th className="py-2 pr-4">On hand</th>
            <th className="py-2 pr-4">Allocated</th>
            <th className="py-2 pr-4">Available</th>
          </tr>
        </thead>
        <tbody>
          {(rows ?? []).map((r) => (
            <tr key={r.itemId} className="border-b border-slate-100">
              <td className="py-2 pr-4 font-medium">{r.itemSku}</td>
              <td className="py-2 pr-4 text-slate-500">{r.itemBarcode}</td>
              <td className="py-2 pr-4">{r.totalQuantity}</td>
              <td className="py-2 pr-4">{r.totalAllocated}</td>
              <td className="py-2 pr-4">{r.totalAvailable}</td>
            </tr>
          ))}
          {rows && rows.length === 0 && (
            <tr>
              <td colSpan={5} className="py-6 text-center text-slate-400">
                No on-hand inventory yet - post a receipt to see quantities here.
              </td>
            </tr>
          )}
        </tbody>
      </table>
    </div>
  );
}
