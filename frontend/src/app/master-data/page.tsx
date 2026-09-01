"use client";

import { RequireAuth } from "@/components/RequireAuth";
import { MasterDataBrowser } from "@/features/master-data/MasterDataBrowser";

export default function MasterDataPage() {
  return (
    <RequireAuth>
      <h1 className="mb-4 text-xl font-semibold">Master Data</h1>
      <MasterDataBrowser />
    </RequireAuth>
  );
}
