import { apiFetch } from "./apiClient";
import { ShipmentResponse } from "@/types/api";

export const shipmentService = {
  list: () => apiFetch<ShipmentResponse[]>("/api/shipments"),
  get: (id: number) => apiFetch<ShipmentResponse>(`/api/shipments/${id}`),
  shipPickOrder: (pickOrderId: number) =>
    apiFetch<ShipmentResponse>(`/api/pick-orders/${pickOrderId}/ship`, { method: "POST" }),
};
