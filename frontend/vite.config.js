import { defineConfig } from 'vite';
import vue from '@vitejs/plugin-vue';
export default defineConfig({ plugins: [vue()], server: { proxy: { '/api': process.env.VITE_BACKEND_TARGET || 'http://localhost:8081' } } });
