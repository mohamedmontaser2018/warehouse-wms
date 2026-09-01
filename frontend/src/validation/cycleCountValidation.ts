import { CreateCycleCountRequest } from "@/types/api";

export interface ValidationResult {
  valid: boolean;
  errors: string[];
}

/**
 * Client-side pre-check mirroring CreateCycleCountRequest's @NotBlank/
 * @NotNull rules - advisory only, the backend is the source of truth.
 */
export function validateCreateCycleCount(input: CreateCycleCountRequest): ValidationResult {
  const errors: string[] = [];

  if (!input.warehouseId) errors.push("Select a warehouse.");
  if (!input.lines || input.lines.length === 0) {
    errors.push("At least one line is required.");
  }

  input.lines?.forEach((line, idx) => {
    if (!line.itemBarcode.trim()) errors.push(`Line ${idx + 1}: item barcode is required.`);
    if (!line.locatorId) errors.push(`Line ${idx + 1}: select a locator.`);
  });

  return { valid: errors.length === 0, errors };
}
