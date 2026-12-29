import { defineConfig } from 'vite'
import react from '@vitejs/plugin-react'

const BACKEND_TARGET = process.env.BACKEND_URL || 'http://localhost:8080'

const proxy = {
  '/api': {
    target: BACKEND_TARGET,
    changeOrigin: true,
    secure: false,
    followRedirects: true,
  },
}

// Host delle API chiamati direttamente dal browser (vedi src/services/api.js)
const API_ORIGINS = ['https://api-gestionale.51.38.98.213.sslip.io', process.env.VITE_API_URL?.replace(/\/+$/, '')]
  .filter(Boolean)
  .join(' ')

// Header di sicurezza della versione pubblicata: script solo dal sito stesso, niente inclusione in altri siti
const securityHeaders = {
  'Content-Security-Policy': [
    "default-src 'self'",
    "script-src 'self'",
    "style-src 'self' 'unsafe-inline' https://fonts.googleapis.com",
    "font-src 'self' https://fonts.gstatic.com",
    "img-src 'self' data:",
    `connect-src 'self' ${API_ORIGINS}`,
    "object-src 'none'",
    "base-uri 'self'",
    "form-action 'self'",
    "frame-ancestors 'none'",
  ].join('; '),
  'X-Frame-Options': 'DENY',
  'X-Content-Type-Options': 'nosniff',
  'Referrer-Policy': 'strict-origin-when-cross-origin',
  'Permissions-Policy': 'camera=(), microphone=(), geolocation=()',
}

export default defineConfig({
  plugins: [react()],
  server: {
    host: '0.0.0.0',
    port: 3000,
    allowedHosts: true,
    watch: {
      usePolling: true,
      interval: 500,
    },
    proxy,
  },
  preview: {
    host: '0.0.0.0',
    port: 3000,
    allowedHosts: true,
    proxy,
    headers: securityHeaders,
  },
})
