"use client";

import { useState } from "react";
import { RequireAuth } from "@/components/RequireAuth";
import { PickOrderList } from "@/features/pick-orders/PickOrderList";
import { PickOrderCreateForm } from "@/features/pick-orders/PickOrderCreateForm";
import { useAuth } from "@/hooks/useAuth";

function PickOrdersContent() {
  const [showCreate, setShowCreate] = useState(false);
  const { hasPermission } = useAuth();

  return (
    <>
      <div className="mb-4 flex items-center justify-between">
        <h1 className="text-xl font-semibold">Pick Orders</h1>
        {hasPermission("PICK_CREATE") && (
          <button
            onClick={() => setShowCreate((v) => !v)}
            className="rounded-md bg-slate-900 px-3 py-1.5 text-sm text-white"
          >
            {showCreate ? "Close" : "New pick order"}
          </button>
        )}
      </div>
      {showCreate && (
        <div className="mb-8">
          <PickOrderCreateForm />
        </div>
      )}
      <PickOrderList />
    </>
  );
}

export default function PickOrdersPage() {
  return (
    <RequireAuth>
      <PickOrdersContent />
    </RequireAuth>
  );
}
