const COLORS: Record<string, string> = {
  // receipts
  OPEN: "bg-blue-100 text-blue-800",
  RECEIVED: "bg-amber-100 text-amber-800",
  PENDING: "bg-slate-100 text-slate-700",
  PENDING_PUTAWAY: "bg-amber-100 text-amber-800",
  PARTIALLY_PUT_AWAY: "bg-amber-100 text-amber-800",
  PUT_AWAY: "bg-emerald-100 text-emerald-800",
  // pick orders
  CREATED: "bg-slate-100 text-slate-700",
  PARTIALLY_ALLOCATED: "bg-amber-100 text-amber-800",
  ALLOCATED: "bg-blue-100 text-blue-800",
  PICKING: "bg-amber-100 text-amber-800",
  PICKED: "bg-emerald-100 text-emerald-800",
  SHIPPED: "bg-emerald-100 text-emerald-800",
  CANCELLED: "bg-red-100 text-red-800",
  // cycle counts
  COUNTED: "bg-blue-100 text-blue-800",
  POSTED: "bg-emerald-100 text-emerald-800",
  // transfer orders
  DRAFT: "bg-slate-100 text-slate-700",
  COMPLETED: "bg-emerald-100 text-emerald-800",
};

export function StatusBadge({ status }: { status: string }) {
  const cls = COLORS[status] ?? "bg-slate-100 text-slate-700";
  return (
    <span className={`inline-block rounded-full px-2.5 py-0.5 text-xs font-medium ${cls}`}>
      {status.replaceAll("_", " ")}
    </span>
  );
}
