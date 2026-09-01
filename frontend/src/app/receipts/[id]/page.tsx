"use client";

import { use } from "react";
import { RequireAuth } from "@/components/RequireAuth";
import { ReceiptDetail } from "@/features/receipts/ReceiptDetail";

export default function ReceiptDetailPage({ params }: { params: Promise<{ id: string }> }) {
  const { id } = use(params);
  return (
    <RequireAuth>
      <ReceiptDetail receiptId={Number(id)} />
    </RequireAuth>
  );
}
