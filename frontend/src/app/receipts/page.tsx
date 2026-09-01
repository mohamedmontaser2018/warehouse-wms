"use client";

import { useState } from "react";
import { RequireAuth } from "@/components/RequireAuth";
import { ReceiptList } from "@/features/receipts/ReceiptList";
import { ReceiptCreateForm } from "@/features/receipts/ReceiptCreateForm";
import { useAuth } from "@/hooks/useAuth";

function ReceiptsContent() {
  const [showCreate, setShowCreate] = useState(false);
  const { hasPermission } = useAuth();

  return (
    <>
      <div className="mb-4 flex items-center justify-between">
        <h1 className="text-xl font-semibold">Receipts</h1>
        {hasPermission("RECEIPT_CREATE") && (
          <button
            onClick={() => setShowCreate((v) => !v)}
            className="rounded-md bg-slate-900 px-3 py-1.5 text-sm text-white"
          >
            {showCreate ? "Close" : "New receipt"}
          </button>
        )}
      </div>
      {showCreate && (
        <div className="mb-8">
          <ReceiptCreateForm />
        </div>
      )}
      <ReceiptList />
    </>
  );
}

export default function ReceiptsPage() {
  return (
    <RequireAuth>
      <ReceiptsContent />
    </RequireAuth>
  );
}
