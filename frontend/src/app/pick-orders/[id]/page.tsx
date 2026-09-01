"use client";

import { use } from "react";
import { RequireAuth } from "@/components/RequireAuth";
import { PickOrderDetail } from "@/features/pick-orders/PickOrderDetail";

export default function PickOrderDetailPage({ params }: { params: Promise<{ id: string }> }) {
  const { id } = use(params);
  return (
    <RequireAuth>
      <PickOrderDetail pickOrderId={Number(id)} />
    </RequireAuth>
  );
}
