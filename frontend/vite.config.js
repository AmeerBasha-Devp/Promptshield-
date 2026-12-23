import { fileURLToPath } from 'node:url';
import { defineConfig, loadEnv } from 'vite';
import react from '@vitejs/plugin-react';

// Keep this older npm entrypoint pointed at the single integrated chat app.
const integratedAppRoot = fileURLToPath(new URL('../promptshield-chat/', import.meta.url));

export default defineConfig(({ mode }) => {
  const env = loadEnv(mode, integratedAppRoot, '');
  return {
    root: integratedAppRoot,
    plugins: [react()],
    server: {
      port: 5173,
      strictPort: false,
      proxy: {
        '/api': { target: env.VITE_PROXY_TARGET || 'http://localhost:8080', changeOrigin: true },
      },
    },
  };
});
