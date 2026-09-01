"use client";

import { useEffect, useState } from "react";
import { shipmentService } from "@/services/shipmentService";
import { ShipmentResponse } from "@/types/api";
import { StatusBadge } from "@/components/StatusBadge";
import { ErrorBanner } from "@/components/ErrorBanner";
import { ApiError } from "@/utils/apiError";

export function ShipmentDetail({ shipmentId }: { shipmentId: number }) {
  const [shipment, setShipment] = useState<ShipmentResponse | null>(null);
  const [error, setError] = useState<string | null>(null);

  useEffect(() => {
    shipmentService
      .get(shipmentId)
      .then(setShipment)
      .catch((e) => setError(e instanceof ApiError ? e.message : "Failed to load shipment."));
  }, [shipmentId]);

  if (!shipment) return <ErrorBanner message={error} />;

  return (
    <div className="max-w-3xl">
      <ErrorBanner message={error} />

      <div className="mb-4 flex items-center justify-between">
        <h2 className="text-xl font-semibold">{shipment.shipmentNumber}</h2>
        <StatusBadge status={shipment.shipmentStatus} />
      </div>

      <dl className="mb-6 grid grid-cols-2 gap-2 text-sm">
        <dt className="text-slate-500">Pick order</dt>
        <dd>#{shipment.pickOrderId}</dd>
        <dt className="text-slate-500">Shipped at</dt>
        <dd>{shipment.shippedAt ?? "-"}</dd>
      </dl>

      <table className="w-full border-collapse text-sm">
        <thead>
          <tr className="border-b border-slate-200 text-left text-slate-500">
            <th className="py-2 pr-4">Item</th>
            <th className="py-2 pr-4">Locator</th>
            <th className="py-2 pr-4">Quantity shipped</th>
          </tr>
        </thead>
        <tbody>
          {shipment.lines.map((l) => (
            <tr key={l.id} className="border-b border-slate-100">
              <td className="py-2 pr-4">{l.itemSku}</td>
              <td className="py-2 pr-4">{l.locatorCode}</td>
              <td className="py-2 pr-4">{l.quantityShipped}</td>
            </tr>
          ))}
        </tbody>
      </table>
    </div>
  );
}
