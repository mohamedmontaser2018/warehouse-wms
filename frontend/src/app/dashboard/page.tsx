"use client";

import { RequireAuth } from "@/components/RequireAuth";
import { OnhandSummaryTable } from "@/features/dashboard/OnhandSummaryTable";

export default function DashboardPage() {
  return (
    <RequireAuth>
      <h1 className="mb-4 text-xl font-semibold">On-hand Inventory</h1>
      <OnhandSummaryTable />
    </RequireAuth>
  );
}
