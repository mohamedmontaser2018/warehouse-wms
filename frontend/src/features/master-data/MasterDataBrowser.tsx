"use client";

import { useEffect, useState } from "react";
import { masterDataService } from "@/services/masterDataService";
import { WarehouseDto, ZoneDto, SubinventoryDto, LocatorDto } from "@/types/api";
import { ErrorBanner } from "@/components/ErrorBanner";
import { ApiError } from "@/utils/apiError";

export function MasterDataBrowser() {
  const [warehouses, setWarehouses] = useState<WarehouseDto[]>([]);
  const [warehouseId, setWarehouseId] = useState(0);
  const [zones, setZones] = useState<ZoneDto[]>([]);
  const [subinventories, setSubinventories] = useState<SubinventoryDto[]>([]);
  const [subinventoryId, setSubinventoryId] = useState(0);
  const [locators, setLocators] = useState<LocatorDto[]>([]);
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
    // Resetting the drill-down selection when the warehouse changes - not a
    // render-time computation, so the direct setState calls here are
    // intentional (same pattern as AuthContext's client-only-source sync).
    /* eslint-disable react-hooks/set-state-in-effect */
    setSubinventoryId(0);
    setLocators([]);
    /* eslint-enable react-hooks/set-state-in-effect */
    masterDataService.zones(warehouseId).then(setZones).catch(() => setZones([]));
    masterDataService.subinventories(warehouseId).then(setSubinventories).catch(() => setSubinventories([]));
  }, [warehouseId]);

  useEffect(() => {
    if (!subinventoryId) {
      // eslint-disable-next-line react-hooks/set-state-in-effect
      setLocators([]);
      return;
    }
    masterDataService.locators(subinventoryId).then(setLocators).catch(() => setLocators([]));
  }, [subinventoryId]);

  return (
    <div>
      <ErrorBanner message={error} />

      <div className="mb-6 flex items-center gap-2">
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

      <div className="grid grid-cols-2 gap-8">
        <div>
          <h2 className="mb-2 text-sm font-semibold text-slate-800">Zones</h2>
          <table className="mb-8 w-full border-collapse text-sm">
            <thead>
              <tr className="border-b border-slate-200 text-left text-slate-500">
                <th className="py-2 pr-4">Code</th>
                <th className="py-2 pr-4">Name</th>
                <th className="py-2 pr-4">Type</th>
              </tr>
            </thead>
            <tbody>
              {zones.map((z) => (
                <tr key={z.id} className="border-b border-slate-100">
                  <td className="py-2 pr-4">{z.code}</td>
                  <td className="py-2 pr-4">{z.name}</td>
                  <td className="py-2 pr-4">{z.zoneType}</td>
                </tr>
              ))}
              {zones.length === 0 && (
                <tr>
                  <td colSpan={3} className="py-4 text-center text-slate-400">
                    No zones.
                  </td>
                </tr>
              )}
            </tbody>
          </table>

          <h2 className="mb-2 text-sm font-semibold text-slate-800">Subinventories</h2>
          <table className="w-full border-collapse text-sm">
            <thead>
              <tr className="border-b border-slate-200 text-left text-slate-500">
                <th className="py-2 pr-4">Code</th>
                <th className="py-2 pr-4">Name</th>
                <th className="py-2 pr-4">Type</th>
              </tr>
            </thead>
            <tbody>
              {subinventories.map((s) => (
                <tr
                  key={s.id}
                  onClick={() => setSubinventoryId(s.id)}
                  className={`cursor-pointer border-b border-slate-100 hover:bg-slate-50 ${
                    subinventoryId === s.id ? "bg-slate-100" : ""
                  }`}
                >
                  <td className="py-2 pr-4">{s.code}</td>
                  <td className="py-2 pr-4">{s.name}</td>
                  <td className="py-2 pr-4">{s.subinventoryType}</td>
                </tr>
              ))}
              {subinventories.length === 0 && (
                <tr>
                  <td colSpan={3} className="py-4 text-center text-slate-400">
                    No subinventories.
                  </td>
                </tr>
              )}
            </tbody>
          </table>
        </div>

        <div>
          <h2 className="mb-2 text-sm font-semibold text-slate-800">
            Locators {subinventoryId ? `(${subinventories.find((s) => s.id === subinventoryId)?.code})` : ""}
          </h2>
          <table className="w-full border-collapse text-sm">
            <thead>
              <tr className="border-b border-slate-200 text-left text-slate-500">
                <th className="py-2 pr-4">Code</th>
                <th className="py-2 pr-4">Current qty</th>
                <th className="py-2 pr-4">Max capacity</th>
              </tr>
            </thead>
            <tbody>
              {locators.map((l) => (
                <tr key={l.id} className="border-b border-slate-100">
                  <td className="py-2 pr-4">{l.code}</td>
                  <td className="py-2 pr-4">{l.currentQuantity}</td>
                  <td className="py-2 pr-4">{l.maxCapacity ?? "-"}</td>
                </tr>
              ))}
              {locators.length === 0 && (
                <tr>
                  <td colSpan={3} className="py-4 text-center text-slate-400">
                    {subinventoryId ? "No locators." : "Select a subinventory to see its locators."}
                  </td>
                </tr>
              )}
            </tbody>
          </table>
        </div>
      </div>
    </div>
  );
}
