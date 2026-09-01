import { apiFetch } from "./apiClient";
import { OnhandDto, OnhandSummaryDto, InventoryTransactionDto } from "@/types/api";

export const reportingService = {
  onhand: () => apiFetch<OnhandDto[]>("/api/reports/onhand"),
  onhandSummary: () => apiFetch<OnhandSummaryDto[]>("/api/reports/onhand/summary"),
  itemTransactions: (itemId: number) =>
    apiFetch<InventoryTransactionDto[]>(`/api/reports/items/${itemId}/transactions`),
};
