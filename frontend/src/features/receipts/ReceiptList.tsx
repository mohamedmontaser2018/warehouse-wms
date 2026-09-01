"use client";

import { useEffect, useState } from "react";
import Link from "next/link";
import { receiptService } from "@/services/receiptService";
import { masterDataService } from "@/services/masterDataService";
import { ReceiptResponse, WarehouseDto } from "@/types/api";
import { StatusBadge } from "@/components/StatusBadge";
import { ErrorBanner } from "@/components/ErrorBanner";
import { ApiError } from "@/utils/apiError";

export function ReceiptList() {
  const [warehouses, setWarehouses] = useState<WarehouseDto[]>([]);
  const [warehouseId, setWarehouseId] = useState<number>(0);
  const [receipts, setReceipts] = useState<ReceiptResponse[]>([]);
  const [error, setError] = useState<string | null>(null);

  useEffect(() => {
    masterDataService
      .warehouses()
      .then((list) => {
        setWarehouses(list);
        if (list.length > 0) setWarehouseId(list[0].id);
      })
      .catch((e) => setError(e instanceof ApiError ? e.message : "Failed to load warehouses."));
  }, []);

  useEffect(() => {
    if (!warehouseId) return;
    receiptService
      .list(warehouseId)
      .then(setReceipts)
      .catch((e) => setError(e instanceof ApiError ? e.message : "Failed to load receipts."));
  }, [warehouseId]);

  return (
    <div>
      <ErrorBanner message={error} />

      <div className="mb-4 flex items-center gap-2">
        <label className="text-sm text-slate-600">Warehouse</label>
        <select
          className="rounded-md border border-slate-300 px-2 py-1.5 text-sm"
          value={warehouseId}
          onChange={(e) => setWarehouseId(Number(e.target.value))}
        >
          {warehouses.map((w) => (
            <option key={w.id} value={w.id}>
              {w.code} - {w.name}
            </option>
          ))}
        </select>
      </div>

      <table className="w-full border-collapse text-sm">
        <thead>
          <tr className="border-b border-slate-200 text-left text-slate-500">
            <th className="py-2 pr-4">Receipt #</th>
            <th className="py-2 pr-4">Reference</th>
            <th className="py-2 pr-4">Supplier</th>
            <th className="py-2 pr-4">Status</th>
          </tr>
        </thead>
        <tbody>
          {receipts.map((r) => (
            <tr key={r.id} className="border-b border-slate-100 hover:bg-slate-50">
              <td className="py-2 pr-4">
                <Link href={`/receipts/${r.id}`} className="text-blue-700 hover:underline">
                  {r.receiptNumber}
                </Link>
              </td>
              <td className="py-2 pr-4">{r.referenceNumber ?? "-"}</td>
              <td className="py-2 pr-4">{r.supplierName ?? "-"}</td>
              <td className="py-2 pr-4">
                <StatusBadge status={r.receiptStatus} />
              </td>
            </tr>
          ))}
          {receipts.length === 0 && (
            <tr>
              <td colSpan={4} className="py-6 text-center text-slate-400">
                No receipts yet for this warehouse.
              </td>
            </tr>
          )}
        </tbody>
      </table>
    </div>
  );
}
