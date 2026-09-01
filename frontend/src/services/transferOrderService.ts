import { apiFetch } from "./apiClient";
import { CreateTransferOrderRequest, TransferOrderResponse } from "@/types/api";

export const transferOrderService = {
  get: (id: number) => apiFetch<TransferOrderResponse>(`/api/transfer-orders/${id}`),
  create: (input: CreateTransferOrderRequest) =>
    apiFetch<TransferOrderResponse>("/api/transfer-orders", { method: "POST", body: input }),
};
