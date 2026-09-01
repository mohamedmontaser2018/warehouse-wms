import { CreatePickOrderRequest } from "@/types/api";

export interface ValidationResult {
  valid: boolean;
  errors: string[];
}

/**
 * Client-side pre-check mirroring CreatePickOrderRequest's @NotBlank/
 * @Positive rules - advisory only, the backend re-validates and allocation
 * feasibility is enforced server-side.
 */
export function validateCreatePickOrder(input: CreatePickOrderRequest): ValidationResult {
  const errors: string[] = [];

  if (!input.warehouseId) errors.push("Select a warehouse.");
  if (!input.lines || input.lines.length === 0) {
    errors.push("At least one line is required.");
  }

  input.lines?.forEach((line, idx) => {
    if (!line.itemBarcode.trim()) errors.push(`Line ${idx + 1}: item barcode is required.`);
    const qty = Number(line.quantityRequested);
    if (!line.quantityRequested || Number.isNaN(qty) || qty <= 0) {
      errors.push(`Line ${idx + 1}: quantity requested must be greater than zero.`);
    }
  });

  return { valid: errors.length === 0, errors };
}
