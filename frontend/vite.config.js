import { defineConfig } from 'vite';
import react from '@vitejs/plugin-react';

function framingHeadersPlugin() {
  return {
    name: 'roundrobin-framing-headers',
    configureServer(server) {
      server.middlewares.use((req, res, next) => {
        const url = req.url || '/';
        if (url.startsWith('/admin')) {
          res.setHeader('Content-Security-Policy', "frame-ancestors 'none'");
          res.setHeader('X-Frame-Options', 'DENY');
        } else if (url.startsWith('/embed')) {
          res.setHeader('Content-Security-Policy', 'frame-ancestors *');
        }
        next();
      });
    },
  };
}

export default defineConfig({
  plugins: [react(), framingHeadersPlugin()],
  server: {
    port: 5173,
    strictPort: true,
  },
});
