"use client";

import { useState } from "react";
import { RequireAuth } from "@/components/RequireAuth";
import { CycleCountList } from "@/features/cycle-counts/CycleCountList";
import { CycleCountCreateForm } from "@/features/cycle-counts/CycleCountCreateForm";
import { useAuth } from "@/hooks/useAuth";

function CycleCountsContent() {
  const [showCreate, setShowCreate] = useState(false);
  const { hasPermission } = useAuth();

  return (
    <>
      <div className="mb-4 flex items-center justify-between">
        <h1 className="text-xl font-semibold">Cycle Counts</h1>
        {hasPermission("CYCLECOUNT_CREATE") && (
          <button
            onClick={() => setShowCreate((v) => !v)}
            className="rounded-md bg-slate-900 px-3 py-1.5 text-sm text-white"
          >
            {showCreate ? "Close" : "New cycle count"}
          </button>
        )}
      </div>
      {showCreate && (
        <div className="mb-8">
          <CycleCountCreateForm />
        </div>
      )}
      <CycleCountList />
    </>
  );
}

export default function CycleCountsPage() {
  return (
    <RequireAuth>
      <CycleCountsContent />
    </RequireAuth>
  );
}
