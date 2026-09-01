import { apiFetch } from "./apiClient";
import { WarehouseDto, ZoneDto, SubinventoryDto, LocatorDto } from "@/types/api";

export const masterDataService = {
  warehouses: () => apiFetch<WarehouseDto[]>("/api/master-data/warehouses"),
  zones: (warehouseId: number) =>
    apiFetch<ZoneDto[]>(`/api/master-data/warehouses/${warehouseId}/zones`),
  subinventories: (warehouseId: number) =>
    apiFetch<SubinventoryDto[]>(`/api/master-data/warehouses/${warehouseId}/subinventories`),
  locators: (subinventoryId: number) =>
    apiFetch<LocatorDto[]>(`/api/master-data/subinventories/${subinventoryId}/locators`),
};
