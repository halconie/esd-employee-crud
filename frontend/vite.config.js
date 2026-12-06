import { defineConfig } from 'vite'
import react from '@vitejs/plugin-react'

// changeOrigin must stay false: the shorthand form ('/api': url) sets it to true, which
// rewrites Host to localhost:8080 and makes Spring send the wrong redirect URI to Google.
const backend = { target: 'http://localhost:8080', changeOrigin: false }

// The dev server forwards API and OAuth traffic to Spring Boot, so the browser sees a
// single origin (localhost:5173). That keeps the session cookie same-site and removes
// the need for CORS. The Host header is preserved, so Spring builds the Google redirect
// URI as http://localhost:5173/login/oauth2/code/google.
export default defineConfig({
  plugins: [react()],
  server: {
    port: 5173,
    proxy: {
      '/api': backend,
      '/oauth2': backend,
      '/login/oauth2': backend,
    },
  },
})
