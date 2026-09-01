import { apiFetch } from "./apiClient";
import { ItemDto, ItemScanResponse } from "@/types/api";

export const itemService = {
  list: () => apiFetch<ItemDto[]>("/api/items"),
  search: (keyword?: string, category?: string) => {
    const params = new URLSearchParams();
    if (keyword) params.set("keyword", keyword);
    if (category) params.set("category", category);
    const qs = params.toString();
    return apiFetch<ItemDto[]>(`/api/items/search${qs ? `?${qs}` : ""}`);
  },
  byBarcode: (barcode: string) => apiFetch<ItemDto>(`/api/items/by-barcode/${encodeURIComponent(barcode)}`),
  scan: (barcode: string) => apiFetch<ItemScanResponse>(`/api/items/scan/${encodeURIComponent(barcode)}`),
};
