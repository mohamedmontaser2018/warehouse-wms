import { apiFetch } from "./apiClient";
import { CreateCycleCountRequest, CycleCountResponse } from "@/types/api";

export const cycleCountService = {
  list: () => apiFetch<CycleCountResponse[]>("/api/cycle-counts"),
  get: (id: number) => apiFetch<CycleCountResponse>(`/api/cycle-counts/${id}`),
  create: (input: CreateCycleCountRequest) =>
    apiFetch<CycleCountResponse>("/api/cycle-counts", { method: "POST", body: input }),
  enterCount: (id: number, lineId: number, countedQuantity: string) =>
    apiFetch<CycleCountResponse>(`/api/cycle-counts/${id}/lines/${lineId}/count`, {
      method: "POST",
      body: { countedQuantity },
    }),
  post: (id: number) => apiFetch<CycleCountResponse>(`/api/cycle-counts/${id}/post`, { method: "POST" }),
};
