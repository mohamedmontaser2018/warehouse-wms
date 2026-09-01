import { apiFetch } from "./apiClient";
import { CreateReceiptRequest, ReceiptResponse } from "@/types/api";

export const receiptService = {
  list: (warehouseId: number) => apiFetch<ReceiptResponse[]>(`/api/receipts?warehouseId=${warehouseId}`),
  get: (id: number) => apiFetch<ReceiptResponse>(`/api/receipts/${id}`),
  create: (input: CreateReceiptRequest) =>
    apiFetch<ReceiptResponse>("/api/receipts", { method: "POST", body: input }),
};
