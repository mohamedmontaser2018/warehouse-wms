"use client";

import { useEffect, useState } from "react";
import { useRouter } from "next/navigation";
import { masterDataService } from "@/services/masterDataService";
import { cycleCountService } from "@/services/cycleCountService";
import { WarehouseDto, SubinventoryDto, LocatorDto } from "@/types/api";
import { validateCreateCycleCount } from "@/validation/cycleCountValidation";
import { ErrorBanner } from "@/components/ErrorBanner";
import { ApiError } from "@/utils/apiError";

interface LineDraft {
  itemBarcode: string;
  subinventoryId: number;
  locatorId: number;
}

const emptyLine = (): LineDraft => ({ itemBarcode: "", subinventoryId: 0, locatorId: 0 });

function LineRow({
  line,
  subinventories,
  onChange,
  onRemove,
}: {
  line: LineDraft;
  subinventories: SubinventoryDto[];
  onChange: (patch: Partial<LineDraft>) => void;
  onRemove: () => void;
}) {
  const [locators, setLocators] = useState<LocatorDto[]>([]);

  useEffect(() => {
    if (!line.subinventoryId) {
      // Clearing derived state when the selected subinventory is unset -
      // not a computation that belongs during render, so a direct setState
      // here (rather than deriving it) is intentional.
      // eslint-disable-next-line react-hooks/set-state-in-effect
      setLocators([]);
      return;
    }
    masterDataService.locators(line.subinventoryId).then(setLocators).catch(() => setLocators([]));
  }, [line.subinventoryId]);

  return (
    <div className="mb-3 grid grid-cols-4 gap-2">
      <input
        className="rounded-md border border-slate-300 px-2 py-1.5 text-sm"
        placeholder="Item barcode"
        value={line.itemBarcode}
        onChange={(e) => onChange({ itemBarcode: e.target.value })}
      />
      <select
        className="rounded-md border border-slate-300 px-2 py-1.5 text-sm"
        value={line.subinventoryId}
        onChange={(e) => onChange({ subinventoryId: Number(e.target.value), locatorId: 0 })}
      >
        <option value={0}>Subinventory...</option>
        {subinventories.map((s) => (
          <option key={s.id} value={s.id}>
            {s.code}
          </option>
        ))}
      </select>
      <select
        className="rounded-md border border-slate-300 px-2 py-1.5 text-sm"
        value={line.locatorId}
        onChange={(e) => onChange({ locatorId: Number(e.target.value) })}
      >
        <option value={0}>Locator...</option>
        {locators.map((l) => (
          <option key={l.id} value={l.id}>
            {l.code}
          </option>
        ))}
      </select>
      <button type="button" className="text-sm text-red-600 hover:underline" onClick={onRemove}>
        Remove
      </button>
    </div>
  );
}

export function CycleCountCreateForm() {
  const [warehouses, setWarehouses] = useState<WarehouseDto[]>([]);
  const [warehouseId, setWarehouseId] = useState(0);
  const [subinventories, setSubinventories] = useState<SubinventoryDto[]>([]);
  const [lines, setLines] = useState<LineDraft[]>([emptyLine()]);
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

  useEffect(() => {
    if (!warehouseId) return;
    masterDataService.subinventories(warehouseId).then(setSubinventories).catch(() => setSubinventories([]));
  }, [warehouseId]);

  function updateLine(idx: number, patch: Partial<LineDraft>) {
    setLines((prev) => prev.map((l, i) => (i === idx ? { ...l, ...patch } : l)));
  }

  async function onSubmit(e: React.FormEvent) {
    e.preventDefault();
    const input = {
      warehouseId,
      lines: lines.map((l) => ({ itemBarcode: l.itemBarcode, locatorId: l.locatorId })),
    };
    const result = validateCreateCycleCount(input);
    if (!result.valid) {
      setErrors(result.errors);
      return;
    }
    setErrors([]);
    setSubmitting(true);
    try {
      const created = await cycleCountService.create(input);
      router.push(`/cycle-counts/${created.id}`);
    } catch (e) {
      setErrors([e instanceof ApiError ? e.message : "Failed to create cycle count."]);
    } finally {
      setSubmitting(false);
    }
  }

  return (
    <form onSubmit={onSubmit} className="max-w-2xl rounded-lg border border-slate-200 bg-white p-4">
      <ErrorBanner message={errors.length ? errors.join(" ") : null} />

      <label className="mb-1 block text-sm font-medium text-slate-700">Warehouse</label>
      <select
        className="mb-4 w-full rounded-md border border-slate-300 px-2 py-1.5 text-sm"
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

      <h3 className="mb-2 text-sm font-medium text-slate-700">Lines to count</h3>
      {lines.map((line, idx) => (
        <LineRow
          key={idx}
          line={line}
          subinventories={subinventories}
          onChange={(patch) => updateLine(idx, patch)}
          onRemove={() => setLines((prev) => prev.filter((_, i) => i !== idx))}
        />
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
          {submitting ? "Creating..." : "Create cycle count"}
        </button>
      </div>
    </form>
  );
}
