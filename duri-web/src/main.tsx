import { StrictMode } from 'react';
import { createRoot } from 'react-dom/client';
import '@/app/config/env';
import QueryProvider from '@/app/providers/QueryProvider';
import App from './App';
import './index.css';

createRoot(document.getElementById('root')!).render(
  <StrictMode>
    <QueryProvider>
      <App />
    </QueryProvider>
  </StrictMode>,
);
