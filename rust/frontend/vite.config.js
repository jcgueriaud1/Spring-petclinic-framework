import { defineConfig } from 'vite';

// One bundle, dist/app.js and dist/app.css, which the server serves at /assets: the web components, the Lumo theme
// and the views' scripts. Fixed names, so the server's templates link them without a manifest.
export default defineConfig({
  build: {
    outDir: 'dist',
    emptyOutDir: true,
    cssCodeSplit: false,
    rollupOptions: {
      input: 'src/app.ts',
      output: {
        entryFileNames: 'app.js',
        chunkFileNames: '[name].js',
        assetFileNames: 'app[extname]',
      },
    },
  },
});
