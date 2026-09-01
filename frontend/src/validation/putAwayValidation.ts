import { PutAwayRequest } from "@/types/api";

export interface ValidationResult {
  valid: boolean;
  errors: string[];
}

/**
 * Fast client-side feedback mirroring PutAwayRequest's @NotBlank/@NotNull/
 * @Positive rules. Advisory only - the backend enforces the real guards
 * (e.g. not exceeding what was received, locator capacity) atomically.
 */
export function validatePutAway(input: PutAwayRequest): ValidationResult {
  const errors: string[] = [];

  if (!input.itemBarcode.trim()) errors.push("Item barcode is required.");
  if (!input.receiptLineId) errors.push("Select a receipt line.");
  if (!input.locatorCode.trim()) errors.push("Locator code is required.");
  if (!input.subinventoryId) errors.push("Select a subinventory.");
  const qty = Number(input.quantity);
  if (!input.quantity || Number.isNaN(qty) || qty <= 0) {
    errors.push("Quantity must be greater than zero.");
  }

  return { valid: errors.length === 0, errors };
}
