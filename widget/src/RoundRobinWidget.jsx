import React, { useEffect, useState } from 'react';

export function RoundRobinWidget({
  boardSlug = 'demo-app',
  apiBaseUrl = 'http://localhost:8080/api/v1',
  embedBaseUrl = 'http://localhost:5173',
  brandColor = '#00BFA6',
  buttonLabel = 'Feedback',
}) {
  const [open, setOpen] = useState(false);

  useEffect(() => {
    const onKeyDown = (e) => {
      if (e.key === 'Escape') setOpen(false);
    };
    window.addEventListener('keydown', onKeyDown);
    return () => window.removeEventListener('keydown', onKeyDown);
  }, []);

  const embedUrl = `${embedBaseUrl.replace(/\/+$/, '')}/embed/${encodeURIComponent(
    boardSlug
  )}?apiBase=${encodeURIComponent(apiBaseUrl)}`;

  return (
    <>
      <button
        type="button"
        onClick={() => setOpen((v) => !v)}
        aria-label={buttonLabel}
        style={{
          position: 'fixed',
          bottom: 24,
          right: 24,
          zIndex: 2147483000,
          display: 'inline-flex',
          alignItems: 'center',
          gap: 8,
          padding: '12px 18px',
          border: 'none',
          borderRadius: 999,
          background: brandColor,
          color: '#ffffff',
          fontWeight: 600,
          fontSize: 14,
          boxShadow: '0 10px 25px rgba(15, 23, 42, 0.22)',
          cursor: 'pointer',
        }}
      >
        <span>{buttonLabel}</span>
      </button>

      {open && (
        <div
          role="dialog"
          aria-modal="true"
          onClick={() => setOpen(false)}
          style={{
            position: 'fixed',
            inset: 0,
            zIndex: 2147483001,
            background: 'rgba(15, 23, 42, 0.45)',
            display: 'flex',
            alignItems: 'flex-end',
            justifyContent: 'flex-end',
            padding: 20,
          }}
        >
          <div
            onClick={(e) => e.stopPropagation()}
            style={{
              position: 'relative',
              width: 420,
              maxWidth: 'calc(100vw - 24px)',
              height: 600,
              maxHeight: 'calc(100vh - 40px)',
              background: '#ffffff',
              borderRadius: 16,
              overflow: 'hidden',
              boxShadow: '0 24px 60px rgba(15, 23, 42, 0.3)',
            }}
          >
            <button
              type="button"
              onClick={() => setOpen(false)}
              aria-label="Close feedback widget"
              style={{
                position: 'absolute',
                top: 6,
                right: 34,
                zIndex: 2,
                width: 28,
                height: 28,
                border: 'none',
                borderRadius: '50%',
                background: 'rgba(15, 23, 42, 0.2)',
                color: '#ffffff',
                fontSize: 18,
                lineHeight: '28px',
                cursor: 'pointer',
              }}
            >
              &times;
            </button>
            <iframe
              src={embedUrl}
              title="RoundRobin Feedback Widget"
              style={{ width: '100%', height: '100%', border: 0, display: 'block' }}
            />
          </div>
        </div>
      )}
    </>
  );
}

export default RoundRobinWidget;
