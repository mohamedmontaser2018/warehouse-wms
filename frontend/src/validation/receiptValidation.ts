import { CreateReceiptRequest } from "@/types/api";

export interface ValidationResult {
  valid: boolean;
  errors: string[];
}

/**
 * Client-side pre-check mirroring the backend's @NotBlank/@Positive rules on
 * CreateReceiptRequest - purely a fast-feedback UX layer. The backend still
 * re-validates and is the actual source of truth (never trust the client).
 */
export function validateCreateReceipt(input: CreateReceiptRequest): ValidationResult {
  const errors: string[] = [];

  if (!input.warehouseId) errors.push("Select a warehouse.");
  if (!input.lines || input.lines.length === 0) {
    errors.push("At least one line is required.");
  }

  input.lines?.forEach((line, idx) => {
    if (!line.itemBarcode.trim()) errors.push(`Line ${idx + 1}: item barcode is required.`);
    const qty = Number(line.quantityReceived);
    if (!line.quantityReceived || Number.isNaN(qty) || qty <= 0) {
      errors.push(`Line ${idx + 1}: quantity received must be greater than zero.`);
    }
  });

  return { valid: errors.length === 0, errors };
}
