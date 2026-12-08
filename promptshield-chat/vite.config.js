import { defineConfig, loadEnv } from "vite";
import react from "@vitejs/plugin-react";

// In development, /api/* is proxied to the Spring Boot server so the browser
// sees a single origin (no CORS setup needed locally).
export default defineConfig(({ mode }) => {
  const env = loadEnv(mode, process.cwd(), "");
  const target = env.VITE_PROXY_TARGET || "http://localhost:8080";

  return {
    plugins: [react()],
    server: {
      port: 5173,
      proxy: {
        "/api": { target, changeOrigin: true },
      },
    },
  };
});
