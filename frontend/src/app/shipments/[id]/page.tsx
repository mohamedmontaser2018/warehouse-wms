"use client";

import { use } from "react";
import { RequireAuth } from "@/components/RequireAuth";
import { ShipmentDetail } from "@/features/shipments/ShipmentDetail";

export default function ShipmentDetailPage({ params }: { params: Promise<{ id: string }> }) {
  const { id } = use(params);
  return (
    <RequireAuth>
      <ShipmentDetail shipmentId={Number(id)} />
    </RequireAuth>
  );
}
