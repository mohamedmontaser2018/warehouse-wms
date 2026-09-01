import { apiFetch } from "./apiClient";
import { CreatePickOrderRequest, PickOrderResponse } from "@/types/api";

export const pickOrderService = {
  list: () => apiFetch<PickOrderResponse[]>("/api/pick-orders"),
  get: (id: number) => apiFetch<PickOrderResponse>(`/api/pick-orders/${id}`),
  create: (input: CreatePickOrderRequest) =>
    apiFetch<PickOrderResponse>("/api/pick-orders", { method: "POST", body: input }),
  allocateLine: (lineId: number) =>
    apiFetch<void>(`/api/pick-orders/lines/${lineId}/allocate`, { method: "POST" }),
  confirmPick: (id: number) =>
    apiFetch<PickOrderResponse>(`/api/pick-orders/${id}/confirm-pick`, { method: "POST" }),
};
