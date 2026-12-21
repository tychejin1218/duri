import { defineConfig, loadEnv } from 'vite';
import react from '@vitejs/plugin-react';
import tailwindcss from '@tailwindcss/vite';
import { VitePWA } from 'vite-plugin-pwa';
import path from 'path';

// https://vite.dev/config/
export default defineConfig(({ mode }) => {
  const envDir = path.resolve(__dirname, 'env');
  // VITE_ 접두가 없는 값(API_PROXY_TARGET)도 읽기 위해 접두사를 비운다
  const env = loadEnv(mode, envDir, '');
  const apiTarget = env.API_PROXY_TARGET || 'http://localhost:9091';

  return {
    envDir,
    plugins: [
      react(),
      tailwindcss(),
      VitePWA({
        registerType: 'autoUpdate',
        includeAssets: ['favicon.svg', 'apple-touch-icon.png'],
        manifest: {
          name: 'Duri 두리',
          short_name: 'Duri',
          description: '둘이 함께 쓰는 커플 캘린더',
          lang: 'ko',
          start_url: '/',
          display: 'standalone',
          background_color: '#FFFFFF',
          theme_color: '#FFFFFF',
          icons: [
            { src: 'pwa-192.png', sizes: '192x192', type: 'image/png' },
            { src: 'pwa-512.png', sizes: '512x512', type: 'image/png' },
            { src: 'pwa-512.png', sizes: '512x512', type: 'image/png', purpose: 'maskable' },
          ],
        },
        workbox: {
          // API 응답은 캐시하지 않는다 (서버 데이터는 TanStack Query 가 관리)
          navigateFallbackDenylist: [/^\/api\//],
        },
      }),
    ],
    resolve: {
      alias: {
        '@': path.resolve(__dirname, 'src'),
      },
    },
    server: {
      // 같은 Wi-Fi 의 휴대폰에서 http://<맥 IP>:5173 으로 접속할 수 있게 모든 인터페이스에 연다
      host: true,
      port: 5173,
      strictPort: true,
      // 백엔드 context-path 가 /api 라서 REST(/api/...)와 WebSocket(/api/ws)을 한 규칙으로 넘긴다
      proxy: {
        '/api': { target: apiTarget, changeOrigin: true, ws: true },
      },
    },
    preview: {
      host: true,
      port: 4173,
      proxy: {
        '/api': { target: apiTarget, changeOrigin: true, ws: true },
      },
    },
    test: {
      globals: true,
      environment: 'jsdom',
      setupFiles: './src/test/setup.ts',
      css: true,
      // 컴퓨터가 바쁠 때도 시간 초과로 실패하지 않게 넉넉히 둔다 (기본 5초). 화면을 기다리는 시간은 src/test/setup.ts
      testTimeout: 30_000,
    },
  };
});
