(function () {
  if (window.__ROUNDROBIN_WIDGET_LOADED__) return;
  window.__ROUNDROBIN_WIDGET_LOADED__ = true;

  var script =
    document.currentScript ||
    document.querySelector('script[src*="widget.js"][data-board]');
  if (!script) return;

  var board = script.getAttribute('data-board') || 'demo-app';
  var color = script.getAttribute('data-color') || '#00BFA6';
  var label = script.getAttribute('data-label') || 'Feedback';
  var embedBase = (
    script.getAttribute('data-embed-base') || 'http://localhost:5173'
  ).replace(/\/+$/, '');
  var position = script.getAttribute('data-position') === 'left' ? 'left' : 'right';

  var scriptOrigin = (function () {
    try { return new URL(script.src, window.location.href).origin; } catch (e) { return 'http://localhost:5174'; }
  })();
  var iconUrl = script.getAttribute('data-icon-url') || (scriptOrigin + '/assets/favicon.png');

  var style = document.createElement('style');
  style.textContent = [
    '.rr-w-btn{position:fixed;bottom:24px;' + position + ':24px;z-index:2147483000;display:inline-flex;align-items:center;gap:9px;padding:10px 18px 10px 12px;border:1px solid rgba(255,255,255,.22);border-radius:999px;background:#111827;color:#fff;font:600 13.5px/1 "Plus Jakarta Sans",Inter,-apple-system,BlinkMacSystemFont,"Segoe UI",Roboto,sans-serif;letter-spacing:-0.01em;box-shadow:0 14px 34px -8px rgba(15,23,42,.38),0 0 0 2px ' + color + '44;cursor:pointer;transition:transform .28s cubic-bezier(.34,1.56,.64,1),box-shadow .22s ease,background .18s ease;}',
    '.rr-w-btn:hover{transform:translateY(-3px) scale(1.04);box-shadow:0 20px 42px -10px rgba(15,23,42,.46),0 0 0 3px ' + color + '66;background:#0F172A;}',
    '.rr-w-btn:active{transform:translateY(0) scale(.96);}',
    '.rr-w-btn-icon{width:22px;height:22px;border-radius:6px;display:block;object-fit:contain;flex-shrink:0;}',
    '.rr-w-backdrop{position:fixed;inset:0;z-index:2147483001;background:rgba(11,17,32,.48);backdrop-filter:blur(5px);display:flex;align-items:flex-end;justify-content:' + (position === 'left' ? 'flex-start' : 'flex-end') + ';padding:20px;opacity:0;pointer-events:none;transition:opacity .24s ease;}',
    '.rr-w-backdrop.open{opacity:1;pointer-events:auto;}',
    '.rr-w-dialog{position:relative;width:420px;max-width:calc(100vw - 24px);height:620px;max-height:calc(100vh - 40px);background:#fff;border-radius:20px;overflow:hidden;border:1px solid rgba(15,23,42,.1);box-shadow:0 32px 72px -14px rgba(11,17,32,.44);transform:translateY(28px) scale(.93);opacity:0;transition:transform .38s cubic-bezier(.34,1.56,.64,1),opacity .22s ease;}',
    '.rr-w-backdrop.open .rr-w-dialog{transform:translateY(0) scale(1);opacity:1;}',
    '.rr-w-close{position:absolute;top:14px;right:48px;z-index:3;width:28px;height:28px;display:inline-flex;align-items:center;justify-content:center;border:none;border-radius:8px;background:rgba(255,255,255,.12);color:#fff;cursor:pointer;transition:background .16s ease,transform .2s cubic-bezier(.34,1.56,.64,1);}',
    '.rr-w-close:hover{background:rgba(255,255,255,.24);transform:scale(1.08);}',
    '.rr-w-iframe{width:100%;height:100%;border:0;display:block;background:#fff;}',
    '@media (max-width: 520px){.rr-w-backdrop{padding:0;align-items:flex-end;}.rr-w-dialog{width:100vw;max-width:100vw;height:86vh;max-height:86vh;border-radius:22px 22px 0 0;transform:translateY(100%);transition:transform .36s cubic-bezier(.22,1,.36,1),opacity .2s ease;}.rr-w-backdrop.open .rr-w-dialog{transform:translateY(0);}.rr-w-btn{bottom:16px;' + position + ':16px;padding:11px 16px;}}'
  ].join('\n');
  document.head.appendChild(style);

  var btn = document.createElement('button');
  btn.type = 'button';
  btn.className = 'rr-w-btn';
  btn.id = 'rr-widget-trigger';
  btn.setAttribute('aria-label', label);
  btn.innerHTML =
    '<img class="rr-w-btn-icon" src="' + iconUrl + '" alt="" aria-hidden="true" />' +
    '<span>' + label.replace(/[<>]/g, '') + '</span>';

  var backdrop = document.createElement('div');
  backdrop.className = 'rr-w-backdrop';
  backdrop.id = 'rr-widget-backdrop';
  backdrop.setAttribute('role', 'dialog');
  backdrop.setAttribute('aria-modal', 'true');
  backdrop.setAttribute('aria-hidden', 'true');

  var dialog = document.createElement('div');
  dialog.className = 'rr-w-dialog';

  var closeBtn = document.createElement('button');
  closeBtn.type = 'button';
  closeBtn.className = 'rr-w-close';
  closeBtn.setAttribute('aria-label', 'Close feedback widget');
  closeBtn.innerHTML =
    '<svg width="14" height="14" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.4" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true">' +
    '<path d="M18 6 6 18"/><path d="m6 6 12 12"/></svg>';

  var iframe = document.createElement('iframe');
  iframe.className = 'rr-w-iframe';
  iframe.title = 'RoundRobin Feedback Widget';
  iframe.setAttribute('data-src', embedBase + '/embed/' + encodeURIComponent(board));

  dialog.appendChild(closeBtn);
  dialog.appendChild(iframe);
  backdrop.appendChild(dialog);

  function open() {
    if (!iframe.src) {
      iframe.src = iframe.getAttribute('data-src');
    }
    backdrop.classList.add('open');
    backdrop.setAttribute('aria-hidden', 'false');
  }

  function close() {
    backdrop.classList.remove('open');
    backdrop.setAttribute('aria-hidden', 'true');
  }

  function toggle() {
    if (backdrop.classList.contains('open')) close();
    else open();
  }

  btn.addEventListener('click', toggle);
  closeBtn.addEventListener('click', close);
  backdrop.addEventListener('click', function (e) {
    if (e.target === backdrop) close();
  });
  document.addEventListener('keydown', function (e) {
    if (e.key === 'Escape' && backdrop.classList.contains('open')) close();
  });

  function mount() {
    document.body.appendChild(btn);
    document.body.appendChild(backdrop);
  }

  if (document.body) mount();
  else document.addEventListener('DOMContentLoaded', mount);

  window.RoundRobinWidget = { open: open, close: close, toggle: toggle };
})();
