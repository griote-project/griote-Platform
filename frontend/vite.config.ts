import { defineConfig, loadEnv } from 'vite'
import react from '@vitejs/plugin-react-swc'
import path from "path"
import tailwindcss from "@tailwindcss/vite"

import { mockApi } from "./dev/mockApi"
import { pdfAssets } from "./dev/pdfAssets"

// https://vite.dev/config/
export default defineConfig(({ mode }) => {
  const env = loadEnv(mode, process.cwd(), "")
  return {
    // VITE_MOCK_API=1 answers /api from memory so the interface can be reviewed without the backend.
    plugins: [react(), tailwindcss(), pdfAssets(), ...(env.VITE_MOCK_API === "1" ? [mockApi()] : [])],
    // The worker of the PDF reader is a module.
    worker: { format: "es" },
    resolve: {
      alias: {
        "@": path.resolve(__dirname, "./src"),
      },
    },
  }
})
