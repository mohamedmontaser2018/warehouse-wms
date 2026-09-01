"use client";

import { useEffect, useState } from "react";
import { useRouter } from "next/navigation";
import { masterDataService } from "@/services/masterDataService";
import { pickOrderService } from "@/services/pickOrderService";
import { WarehouseDto, PickOrderLineRequest } from "@/types/api";
import { validateCreatePickOrder } from "@/validation/pickOrderValidation";
import { ErrorBanner } from "@/components/ErrorBanner";
import { ApiError } from "@/utils/apiError";

const emptyLine = (): PickOrderLineRequest => ({ itemBarcode: "", quantityRequested: "" });

export function PickOrderCreateForm() {
  const [warehouses, setWarehouses] = useState<WarehouseDto[]>([]);
  const [warehouseId, setWarehouseId] = useState(0);
  const [orderType, setOrderType] = useState("SALES");
  const [lines, setLines] = useState<PickOrderLineRequest[]>([emptyLine()]);
  const [errors, setErrors] = useState<string[]>([]);
  const [submitting, setSubmitting] = useState(false);
  const router = useRouter();

  useEffect(() => {
    masterDataService
      .warehouses()
      .then((list) => {
        setWarehouses(list);
        if (list.length > 0) setWarehouseId(list[0].id);
      })
      .catch(() => setWarehouses([]));
  }, []);

  function updateLine(idx: number, patch: Partial<PickOrderLineRequest>) {
    setLines((prev) => prev.map((l, i) => (i === idx ? { ...l, ...patch } : l)));
  }

  async function onSubmit(e: React.FormEvent) {
    e.preventDefault();
    const input = { warehouseId, orderType, lines };
    const result = validateCreatePickOrder(input);
    if (!result.valid) {
      setErrors(result.errors);
      return;
    }
    setErrors([]);
    setSubmitting(true);
    try {
      const created = await pickOrderService.create(input);
      router.push(`/pick-orders/${created.id}`);
    } catch (e) {
      setErrors([e instanceof ApiError ? e.message : "Failed to create pick order."]);
    } finally {
      setSubmitting(false);
    }
  }

  return (
    <form onSubmit={onSubmit} className="max-w-2xl rounded-lg border border-slate-200 bg-white p-4">
      <ErrorBanner message={errors.length ? errors.join(" ") : null} />

      <label className="mb-1 block text-sm font-medium text-slate-700">Warehouse</label>
      <select
        className="mb-3 w-full rounded-md border border-slate-300 px-2 py-1.5 text-sm"
        value={warehouseId}
        onChange={(e) => setWarehouseId(Number(e.target.value))}
      >
        <option value={0}>Select warehouse...</option>
        {warehouses.map((w) => (
          <option key={w.id} value={w.id}>
            {w.code} - {w.name}
          </option>
        ))}
      </select>

      <label className="mb-1 block text-sm font-medium text-slate-700">Order type</label>
      <input
        className="mb-4 w-full rounded-md border border-slate-300 px-3 py-2 text-sm"
        value={orderType}
        onChange={(e) => setOrderType(e.target.value)}
      />

      <h3 className="mb-2 text-sm font-medium text-slate-700">Lines</h3>
      {lines.map((line, idx) => (
        <div key={idx} className="mb-3 grid grid-cols-3 gap-2">
          <input
            className="rounded-md border border-slate-300 px-2 py-1.5 text-sm"
            placeholder="Item barcode"
            value={line.itemBarcode}
            onChange={(e) => updateLine(idx, { itemBarcode: e.target.value })}
          />
          <input
            className="rounded-md border border-slate-300 px-2 py-1.5 text-sm"
            placeholder="Qty requested"
            value={line.quantityRequested}
            onChange={(e) => updateLine(idx, { quantityRequested: e.target.value })}
          />
          <button
            type="button"
            className="text-sm text-red-600 hover:underline"
            onClick={() => setLines((prev) => prev.filter((_, i) => i !== idx))}
          >
            Remove
          </button>
        </div>
      ))}
      <button
        type="button"
        className="mb-4 text-sm text-blue-700 hover:underline"
        onClick={() => setLines((prev) => [...prev, emptyLine()])}
      >
        + Add line
      </button>

      <div>
        <button
          type="submit"
          disabled={submitting}
          className="rounded-md bg-slate-900 px-4 py-2 text-sm font-medium text-white hover:bg-slate-800 disabled:opacity-50"
        >
          {submitting ? "Creating..." : "Create pick order"}
        </button>
      </div>
    </form>
  );
}
