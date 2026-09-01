"use client";

import { use } from "react";
import { RequireAuth } from "@/components/RequireAuth";
import { CycleCountDetail } from "@/features/cycle-counts/CycleCountDetail";

export default function CycleCountDetailPage({ params }: { params: Promise<{ id: string }> }) {
  const { id } = use(params);
  return (
    <RequireAuth>
      <CycleCountDetail cycleCountId={Number(id)} />
    </RequireAuth>
  );
}
