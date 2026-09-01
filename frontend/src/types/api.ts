// Mirrors the backend's DTOs (com.wms.dto.*) 1:1 so the web app never talks
// to Postgres directly - only ever to the Spring Boot REST API.

export interface ApiErrorBody {
  timestamp: string;
  status: number;
  error: string;
  message: string;
  details?: string[];
}

// ---- auth --------------------------------------------------------------

export interface LoginResponse {
  accessToken: string;
  refreshToken: string;
  username: string;
  permissions: string[];
}

// ---- common / master data -----------------------------------------------

export interface ItemDto {
  id: number;
  sku: string;
  barcode: string;
  name: string;
  description: string | null;
  uom: string;
  category: string | null;
  lotControlled: boolean;
  serialControlled: boolean;
}

export interface WarehouseDto {
  id: number;
  code: string;
  name: string;
}

export interface ZoneDto {
  id: number;
  warehouseId: number;
  code: string;
  name: string;
  zoneType: string;
}

export interface SubinventoryDto {
  id: number;
  warehouseId: number;
  code: string;
  name: string;
  subinventoryType: string;
}

export interface LocatorDto {
  id: number;
  subinventoryId: number;
  zoneId: number | null;
  code: string;
  maxCapacity: string | null;
  currentQuantity: string;
}

// ---- inventory / reporting -----------------------------------------------

export interface OnhandDto {
  id: number;
  itemId: number;
  itemSku: string;
  itemBarcode: string;
  locatorId: number;
  locatorCode: string;
  subinventoryCode: string;
  quantity: string;
  allocatedQuantity: string;
  availableQuantity: string;
}

export interface ItemScanResponse {
  item: ItemDto;
  totalOnHand: string;
  totalAvailable: string;
  onhandByLocator: OnhandDto[];
}

export interface InventoryTransactionDto {
  id: number;
  itemId: number;
  itemSku: string;
  transactionType: string;
  quantity: string;
  oldQuantity: string;
  newQuantity: string;
  sourceType: string | null;
  sourceId: number | null;
  notes: string | null;
  createdAt: string;
}

export interface OnhandSummaryDto {
  itemId: number;
  itemSku: string;
  itemBarcode: string;
  totalQuantity: string;
  totalAllocated: string;
  totalAvailable: string;
}

// ---- receiving ------------------------------------------------------------

export interface ReceiptLineRequest {
  itemBarcode: string;
  quantityExpected?: string | null;
  quantityReceived: string;
}

export interface CreateReceiptRequest {
  warehouseId: number;
  referenceNumber?: string | null;
  supplierName?: string | null;
  lines: ReceiptLineRequest[];
}

export interface ReceiptLineResponse {
  id: number;
  itemId: number;
  itemSku: string;
  itemBarcode: string;
  quantityExpected: string | null;
  quantityReceived: string;
  quantityPutAway: string;
  lineStatus: string;
}

export interface ReceiptResponse {
  id: number;
  receiptNumber: string;
  warehouseId: number;
  referenceNumber: string | null;
  supplierName: string | null;
  receiptStatus: string;
  lines: ReceiptLineResponse[];
}

// ---- putaway ----------------------------------------------------------

export interface PutAwayRequest {
  itemBarcode: string;
  receiptLineId: number;
  locatorCode: string;
  subinventoryId: number;
  quantity: string;
}

export interface PutAwayResponse {
  itemId: number;
  itemSku: string;
  locatorId: number;
  locatorCode: string;
  quantityPutAway: string;
  onhandQuantity: string;
  locatorCurrentQuantity: string;
  locatorMaxCapacity: string | null;
}

// ---- pick orders --------------------------------------------------------

export interface PickOrderLineRequest {
  itemBarcode: string;
  quantityRequested: string;
}

export interface CreatePickOrderRequest {
  warehouseId: number;
  orderType?: string | null;
  lines: PickOrderLineRequest[];
}

export interface AllocationDto {
  locatorId: number;
  locatorCode: string;
  quantity: string;
}

export interface PickOrderLineResponse {
  id: number;
  itemId: number;
  itemSku: string;
  itemBarcode: string;
  quantityRequested: string;
  quantityAllocated: string;
  quantityPicked: string;
  lineStatus: string;
  allocations: AllocationDto[];
}

export interface PickOrderResponse {
  id: number;
  pickOrderNumber: string;
  warehouseId: number;
  orderType: string;
  pickStatus: string;
  lines: PickOrderLineResponse[];
}

// ---- shipments ------------------------------------------------------------

export interface ShipmentLineResponse {
  id: number;
  itemId: number;
  itemSku: string;
  locatorId: number;
  locatorCode: string;
  quantityShipped: string;
}

export interface ShipmentResponse {
  id: number;
  shipmentNumber: string;
  pickOrderId: number;
  warehouseId: number;
  shipmentStatus: string;
  shippedAt: string | null;
  lines: ShipmentLineResponse[];
}

// ---- transfer orders -------------------------------------------------------

export interface TransferOrderLineRequest {
  itemBarcode: string;
  fromLocatorId: number;
  toLocatorId: number;
  quantity: string;
}

export interface CreateTransferOrderRequest {
  warehouseId: number;
  lines: TransferOrderLineRequest[];
}

export interface TransferOrderLineResponse {
  id: number;
  itemId: number;
  itemSku: string;
  fromLocatorId: number;
  fromLocatorCode: string;
  toLocatorId: number;
  toLocatorCode: string;
  quantity: string;
  lineStatus: string;
}

export interface TransferOrderResponse {
  id: number;
  transferNumber: string;
  warehouseId: number;
  transferStatus: string;
  lines: TransferOrderLineResponse[];
}

// ---- cycle counts -----------------------------------------------------

export interface CycleCountLineRequest {
  itemBarcode: string;
  locatorId: number;
}

export interface CreateCycleCountRequest {
  warehouseId: number;
  lines: CycleCountLineRequest[];
}

export interface CountEntryRequest {
  countedQuantity: string;
}

export interface CycleCountLineResponse {
  id: number;
  itemId: number;
  itemSku: string;
  locatorId: number;
  locatorCode: string;
  systemQuantity: string;
  countedQuantity: string | null;
  variance: string | null;
  lineStatus: string;
}

export interface CycleCountResponse {
  id: number;
  cycleCountNumber: string;
  warehouseId: number;
  countStatus: string;
  lines: CycleCountLineResponse[];
}
