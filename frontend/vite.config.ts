import { defineConfig } from "vite";
import react from '@vitejs/plugin-react';
import checker from 'vite-plugin-checker';
import viteTsconfigPaths from "vite-tsconfig-paths";
import { visualizer } from 'rollup-plugin-visualizer';

export default defineConfig({
  plugins: [react(), viteTsconfigPaths(), visualizer({ filename: "stats.html" }), checker({
    typescript: true,
    eslint: { lintCommand: "eslint './src/**/*.{ts,tsx}'" }
  })],
  css: {
    preprocessorOptions: {
      scss: {
        additionalData: `@import "src/styles/variables.scss";`
      }
    }
  }
})
