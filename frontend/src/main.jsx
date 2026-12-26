import React from 'react';
import ReactDOM from 'react-dom/client';
import { Toaster } from 'sonner';
import './i18n';
import './index.css';
import App from './App';
import { ThemeProvider } from './context/ThemeContext';

ReactDOM.createRoot(document.getElementById('root')).render(
  <React.StrictMode>
    <ThemeProvider>
      <App />
      <Toaster position="top-right" richColors closeButton />
    </ThemeProvider>
  </React.StrictMode>
);
