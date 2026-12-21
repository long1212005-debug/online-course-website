import process from "node:process"
import { defineConfig } from 'vite'
import react from '@vitejs/plugin-react'

const gateway = process.env.GATEWAY_URL || "http://localhost:8080";
export default defineConfig({
  plugins: [react()],
  test: {
    globals: true,
    environment: "jsdom",
    setupFiles: "./src/test/setup.js",
  },
  server: {
    host: "0.0.0.0",
    port: 5173,
    proxy: {
      "/api": gateway,
      "/images": gateway,
      "/hls": gateway,
      "/exercises": gateway,
      "/ws": { target: gateway, ws: true },
    },
  },
})
