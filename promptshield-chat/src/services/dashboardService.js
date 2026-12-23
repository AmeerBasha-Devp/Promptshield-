import { api } from "./apiClient";
import { USE_MOCK } from "../config";
import * as mock from "../mocks/mockBackend";

export const dashboardService = {
  get: () => (USE_MOCK ? mock.getDashboard() : api.get("/dashboard")),
};
