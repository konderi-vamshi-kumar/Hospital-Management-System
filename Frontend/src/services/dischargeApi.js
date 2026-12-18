import { apiRequest } from "./apiClient.js";

function sendJson(path, method, body) {
  return apiRequest(path, {
    method,
    headers: {
      "Content-Type": "application/json",
    },
    body: JSON.stringify(body),
  });
}

export function listManagedDischarges() {
  return apiRequest("/api/platform/discharges");
}

export function createDischarge(record) {
  return sendJson("/api/platform/discharges", "POST", record);
}

export function updateDischarge(ipid, record) {
  return sendJson(
    `/api/platform/discharges/${encodeURIComponent(ipid)}`,
    "PUT",
    record,
  );
}
