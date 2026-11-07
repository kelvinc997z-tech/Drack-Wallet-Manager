import { defineConfig } from 'vite'
import react from '@vitejs/plugin-react'
import headers from './security-headers.json'

// Header keamanan yang sama dengan Firebase Hosting (firebase.json) dipakai saat `vite preview`
// agar CSP bisa diuji secara lokal. (HSTS/upgrade-insecure-requests tidak berpengaruh di http://localhost.)
const previewHeaders = Object.fromEntries(
  Object.entries(headers as Record<string, string>).map(([k, v]) => [k, k === 'Content-Security-Policy' ? v.replace('; upgrade-insecure-requests', '') : v]),
)

export default defineConfig({
  plugins: [react()],
  preview: { headers: previewHeaders },
  build: {
    outDir: 'dist',
    chunkSizeWarningLimit: 1500,
  },
})
