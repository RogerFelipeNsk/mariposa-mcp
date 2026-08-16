import { defineConfig, loadEnv } from 'vite'
import react from '@vitejs/plugin-react'
import tailwindcss from '@tailwindcss/vite'

export default defineConfig(({ mode }) => {
  const env = loadEnv(mode, process.cwd(), '')
  const backend = env.VITE_API_URL ?? 'http://localhost:8080'

  return {
    plugins: [react(), tailwindcss()],
    resolve: {
      alias: { '@': new URL('./src', import.meta.url).pathname },
    },
    server: {
      port: 5173,
      // Proxy no dev: o navegador fala sempre com o Vite e o Vite repassa para o
      // backend. Assim nao precisamos lidar com CORS nem cravar URL no codigo.
      proxy: {
        '/api': { target: backend, changeOrigin: true },
        '/mcp': { target: backend, changeOrigin: true },
      },
    },
  }
})
