import { defineConfig } from "vite";
import react from "@vitejs/plugin-react";

export default defineConfig({
  plugins: [react()],
  server: {
    port: 5173,
    proxy: {
      "/repositories": "http://localhost:8080",
      "/search": "http://localhost:8080",
      "/qa": "http://localhost:8080"
    }
  }
});
