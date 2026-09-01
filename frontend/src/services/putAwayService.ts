import { apiFetch } from "./apiClient";
import { PutAwayRequest, PutAwayResponse } from "@/types/api";

export const putAwayService = {
  putAway: (input: PutAwayRequest) =>
    apiFetch<PutAwayResponse>("/api/putaway", { method: "POST", body: input }),
};
