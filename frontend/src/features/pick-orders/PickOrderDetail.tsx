"use client";

import { useEffect, useState } from "react";
import { useRouter } from "next/navigation";
import { pickOrderService } from "@/services/pickOrderService";
import { shipmentService } from "@/services/shipmentService";
import { PickOrderResponse } from "@/types/api";
import { StatusBadge } from "@/components/StatusBadge";
import { ErrorBanner } from "@/components/ErrorBanner";
import { NoticeBanner } from "@/components/NoticeBanner";
import { ApiError } from "@/utils/apiError";
import { useAuth } from "@/hooks/useAuth";

export function PickOrderDetail({ pickOrderId }: { pickOrderId: number }) {
  const [order, setOrder] = useState<PickOrderResponse | null>(null);
  const [error, setError] = useState<string | null>(null);
  const [notice, setNotice] = useState<string | null>(null);
  const [busyLineId, setBusyLineId] = useState<number | null>(null);
  const [busyAction, setBusyAction] = useState(false);
  const { hasPermission } = useAuth();
  const router = useRouter();

  function reload() {
    pickOrderService
      .get(pickOrderId)
      .then(setOrder)
      .catch((e) => setError(e instanceof ApiError ? e.message : "Failed to load pick order."));
  }

  useEffect(reload, [pickOrderId]);

  async function allocate(lineId: number) {
    setBusyLineId(lineId);
    setError(null);
    setNotice(null);
    try {
      await pickOrderService.allocateLine(lineId);
      setNotice(`Allocation attempted for line ${lineId}.`);
      reload();
    } catch (e) {
      setError(e instanceof ApiError ? e.message : "Failed to allocate line.");
    } finally {
      setBusyLineId(null);
    }
  }

  async function confirmPick() {
    setBusyAction(true);
    setError(null);
    setNotice(null);
    try {
      const updated = await pickOrderService.confirmPick(pickOrderId);
      setOrder(updated);
      setNotice("Pick confirmed.");
    } catch (e) {
      setError(e instanceof ApiError ? e.message : "Failed to confirm pick.");
    } finally {
      setBusyAction(false);
    }
  }

  async function ship() {
    setBusyAction(true);
    setError(null);
    setNotice(null);
    try {
      const shipment = await shipmentService.shipPickOrder(pickOrderId);
      router.push(`/shipments/${shipment.id}`);
    } catch (e) {
      setError(e instanceof ApiError ? e.message : "Failed to ship pick order.");
    } finally {
      setBusyAction(false);
    }
  }

  if (!order) return <ErrorBanner message={error} />;

  const canAllocate = hasPermission("PICK_ALLOCATE");
  const canConfirmPick = hasPermission("PICK_EXECUTE") && order.pickStatus !== "PICKED" && order.pickStatus !== "SHIPPED";
  const canShip = hasPermission("SHIPMENT_CREATE") && order.pickStatus === "PICKED";

  return (
    <div className="max-w-3xl">
      <ErrorBanner message={error} />
      <NoticeBanner message={notice} />

      <div className="mb-4 flex items-center justify-between">
        <h2 className="text-xl font-semibold">{order.pickOrderNumber}</h2>
        <StatusBadge status={order.pickStatus} />
      </div>

      <dl className="mb-6 grid grid-cols-2 gap-2 text-sm">
        <dt className="text-slate-500">Order type</dt>
        <dd>{order.orderType}</dd>
      </dl>

      <table className="mb-6 w-full border-collapse text-sm">
        <thead>
          <tr className="border-b border-slate-200 text-left text-slate-500">
            <th className="py-2 pr-4">Item</th>
            <th className="py-2 pr-4">Requested</th>
            <th className="py-2 pr-4">Allocated</th>
            <th className="py-2 pr-4">Picked</th>
            <th className="py-2 pr-4">Status</th>
            <th className="py-2 pr-4">Allocations</th>
            {canAllocate && <th className="py-2 pr-4"></th>}
          </tr>
        </thead>
        <tbody>
          {order.lines.map((l) => (
            <tr key={l.id} className="border-b border-slate-100 align-top">
              <td className="py-2 pr-4">
                {l.itemSku} <span className="text-slate-400">({l.itemBarcode})</span>
              </td>
              <td className="py-2 pr-4">{l.quantityRequested}</td>
              <td className="py-2 pr-4">{l.quantityAllocated}</td>
              <td className="py-2 pr-4">{l.quantityPicked}</td>
              <td className="py-2 pr-4">
                <StatusBadge status={l.lineStatus} />
              </td>
              <td className="py-2 pr-4">
                {l.allocations.length === 0 && <span className="text-slate-400">-</span>}
                {l.allocations.map((a, idx) => (
                  <div key={idx} className="text-xs text-slate-600">
                    {a.locatorCode}: {a.quantity}
                  </div>
                ))}
              </td>
              {canAllocate && (
                <td className="py-2 pr-4">
                  {l.lineStatus !== "ALLOCATED" && l.lineStatus !== "PICKED" && (
                    <button
                      onClick={() => allocate(l.id)}
                      disabled={busyLineId === l.id}
                      className="rounded-md border border-slate-300 px-2 py-1 text-xs hover:bg-slate-50 disabled:opacity-50"
                    >
                      {busyLineId === l.id ? "Allocating..." : "Allocate"}
                    </button>
                  )}
                </td>
              )}
            </tr>
          ))}
        </tbody>
      </table>

      <div className="flex gap-3">
        {canConfirmPick && (
          <button
            onClick={confirmPick}
            disabled={busyAction}
            className="rounded-md bg-slate-900 px-4 py-2 text-sm font-medium text-white hover:bg-slate-800 disabled:opacity-50"
          >
            {busyAction ? "Confirming..." : "Confirm pick"}
          </button>
        )}
        {canShip && (
          <button
            onClick={ship}
            disabled={busyAction}
            className="rounded-md bg-emerald-700 px-4 py-2 text-sm font-medium text-white hover:bg-emerald-800 disabled:opacity-50"
          >
            {busyAction ? "Shipping..." : "Ship"}
          </button>
        )}
      </div>
    </div>
  );
}
