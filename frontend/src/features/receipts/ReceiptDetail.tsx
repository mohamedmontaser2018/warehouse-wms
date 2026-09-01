"use client";

import { useEffect, useState } from "react";
import { receiptService } from "@/services/receiptService";
import { masterDataService } from "@/services/masterDataService";
import { putAwayService } from "@/services/putAwayService";
import { ReceiptResponse, SubinventoryDto } from "@/types/api";
import { StatusBadge } from "@/components/StatusBadge";
import { ErrorBanner } from "@/components/ErrorBanner";
import { NoticeBanner } from "@/components/NoticeBanner";
import { ApiError } from "@/utils/apiError";
import { validatePutAway } from "@/validation/putAwayValidation";
import { useAuth } from "@/hooks/useAuth";

export function ReceiptDetail({ receiptId }: { receiptId: number }) {
  const [receipt, setReceipt] = useState<ReceiptResponse | null>(null);
  const [subinventories, setSubinventories] = useState<SubinventoryDto[]>([]);
  const [error, setError] = useState<string | null>(null);
  const [notice, setNotice] = useState<string | null>(null);
  const [busy, setBusy] = useState(false);

  const [lineId, setLineId] = useState(0);
  const [locatorCode, setLocatorCode] = useState("");
  const [subinventoryId, setSubinventoryId] = useState(0);
  const [quantity, setQuantity] = useState("");

  const { hasPermission } = useAuth();

  function reload() {
    receiptService
      .get(receiptId)
      .then(setReceipt)
      .catch((e) => setError(e instanceof ApiError ? e.message : "Failed to load receipt."));
  }

  useEffect(reload, [receiptId]);

  useEffect(() => {
    if (!receipt) return;
    masterDataService.subinventories(receipt.warehouseId).then(setSubinventories).catch(() => setSubinventories([]));
  }, [receipt]);

  async function submitPutAway(e: React.FormEvent) {
    e.preventDefault();
    const selectedLine = receipt?.lines.find((l) => l.id === lineId);
    const input = {
      itemBarcode: selectedLine?.itemBarcode ?? "",
      receiptLineId: lineId,
      locatorCode,
      subinventoryId,
      quantity,
    };
    const result = validatePutAway(input);
    if (!result.valid) {
      setError(result.errors.join(" "));
      return;
    }
    setBusy(true);
    setError(null);
    setNotice(null);
    try {
      const response = await putAwayService.putAway(input);
      setNotice(
        `Put away ${response.quantityPutAway} of ${response.itemSku} into ${response.locatorCode}. On-hand now ${response.onhandQuantity}.`
      );
      setQuantity("");
      setLocatorCode("");
      reload();
    } catch (e) {
      // A rejected over-putaway or over-capacity lands here as a 409 from
      // the backend's atomic guarded UPDATE, not a stale client estimate.
      setError(e instanceof ApiError ? e.message : "Failed to put away.");
    } finally {
      setBusy(false);
    }
  }

  if (!receipt) return <ErrorBanner message={error} />;

  return (
    <div className="max-w-3xl">
      <ErrorBanner message={error} />
      <NoticeBanner message={notice} />

      <div className="mb-4 flex items-center justify-between">
        <h2 className="text-xl font-semibold">{receipt.receiptNumber}</h2>
        <StatusBadge status={receipt.receiptStatus} />
      </div>

      <dl className="mb-6 grid grid-cols-2 gap-2 text-sm">
        <dt className="text-slate-500">Reference</dt>
        <dd>{receipt.referenceNumber ?? "-"}</dd>
        <dt className="text-slate-500">Supplier</dt>
        <dd>{receipt.supplierName ?? "-"}</dd>
      </dl>

      <table className="mb-6 w-full border-collapse text-sm">
        <thead>
          <tr className="border-b border-slate-200 text-left text-slate-500">
            <th className="py-2 pr-4">Item</th>
            <th className="py-2 pr-4">Expected</th>
            <th className="py-2 pr-4">Received</th>
            <th className="py-2 pr-4">Put away</th>
            <th className="py-2 pr-4">Status</th>
          </tr>
        </thead>
        <tbody>
          {receipt.lines.map((l) => (
            <tr key={l.id} className="border-b border-slate-100">
              <td className="py-2 pr-4">
                {l.itemSku} <span className="text-slate-400">({l.itemBarcode})</span>
              </td>
              <td className="py-2 pr-4">{l.quantityExpected ?? "-"}</td>
              <td className="py-2 pr-4">{l.quantityReceived}</td>
              <td className="py-2 pr-4">{l.quantityPutAway}</td>
              <td className="py-2 pr-4">
                <StatusBadge status={l.lineStatus} />
              </td>
            </tr>
          ))}
        </tbody>
      </table>

      {hasPermission("PUTAWAY_EXECUTE") && (
        <form onSubmit={submitPutAway} className="max-w-md rounded-md border border-slate-200 p-4">
          <h3 className="mb-3 text-sm font-semibold text-slate-800">Put away a line</h3>

          <label className="mb-1 block text-sm text-slate-700">Receipt line</label>
          <select
            className="mb-3 w-full rounded-md border border-slate-300 px-2 py-1.5 text-sm"
            value={lineId}
            onChange={(e) => setLineId(Number(e.target.value))}
          >
            <option value={0}>Select line...</option>
            {receipt.lines.map((l) => (
              <option key={l.id} value={l.id}>
                {l.itemSku} - received {l.quantityReceived}, put away {l.quantityPutAway}
              </option>
            ))}
          </select>

          <label className="mb-1 block text-sm text-slate-700">Subinventory</label>
          <select
            className="mb-3 w-full rounded-md border border-slate-300 px-2 py-1.5 text-sm"
            value={subinventoryId}
            onChange={(e) => setSubinventoryId(Number(e.target.value))}
          >
            <option value={0}>Select subinventory...</option>
            {subinventories.map((s) => (
              <option key={s.id} value={s.id}>
                {s.code} - {s.name}
              </option>
            ))}
          </select>

          <label className="mb-1 block text-sm text-slate-700">Locator code (scanned)</label>
          <input
            className="mb-3 w-full rounded-md border border-slate-300 px-2 py-1.5 text-sm"
            value={locatorCode}
            onChange={(e) => setLocatorCode(e.target.value)}
            placeholder="e.g. WH-MAIN-A-01-01"
          />

          <label className="mb-1 block text-sm text-slate-700">Quantity</label>
          <input
            className="mb-4 w-full rounded-md border border-slate-300 px-2 py-1.5 text-sm"
            value={quantity}
            onChange={(e) => setQuantity(e.target.value)}
          />

          <button
            type="submit"
            disabled={busy}
            className="rounded-md bg-slate-900 px-4 py-2 text-sm font-medium text-white hover:bg-slate-800 disabled:opacity-50"
          >
            {busy ? "Putting away..." : "Put away"}
          </button>
        </form>
      )}
    </div>
  );
}
