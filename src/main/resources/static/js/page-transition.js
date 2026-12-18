// File: src/main/resources/static/js/page-transition.js
// 1) Seamless 60/120fps canvas spiral brushstroke page transition in BarangKita blue (#1A5FCC).
// 2) Smooth ease-in-out sliding transition for product cards and all other internal page navigations.
// 3) Global 90-degree square corners + Uiverse e-coders diagonal curtain hover effect in BarangKita colors (excluding navbar & /login).
// 4) Universal mobile & multi-desktop responsive styles across all pages.
(function () {
    'use strict';

    const BRAND_BLUE = '#1A5FCC';
    const BRAND_SECONDARY = '#4DD9D5';
    const STORAGE_KEY = 'bk_spiral_transition';
    const SLIDE_STORAGE_KEY = 'bk_product_slide';
    const STORAGE_TTL_MS = 8000;

    // Reference spiral transition durations (60fps video: 57f cover, ~8f hold, 59.5f reveal)
    const DRAW_DURATION_MS = 950;
    const MIN_HOLD_MS = 120;
    const MAX_SETTLE_WAIT_MS = 280;
    const ERASE_DURATION_MS = 990;
    const MAX_FRAME_DT_MS = 25;

    // Sliding transition timing (starts slow -> speeds up -> slows back down)
    const SLIDE_EASE = 'cubic-bezier(0.76, 0, 0.24, 1)';
    const SLIDE_OUT_DURATION_MS = 520;
    const SLIDE_IN_DURATION_MS = 680;

    const VB_W = 1605;
    const VB_H = 1000;
    const PEAK_WIDTH = 480;
    const START_WIDTH = 50;
    const END_WIDTH = 50;

    // Spiral waypoints normalized to [0..1] x [0..1]
    const WAYPOINTS = [
        [-0.06, 0.15], [0.10, 0.03], [0.25, -0.01], [0.50, -0.04],
        [0.75, -0.02], [0.94, 0.10], [1.02, 0.35], [1.01, 0.62],
        [0.87, 0.89], [0.58, 1.04], [0.30, 1.05], [0.03, 0.94],
        [-0.03, 0.62], [0.07, 0.32], [0.28, 0.225], [0.55, 0.215],
        [0.77, 0.25], [0.835, 0.39], [0.77, 0.59], [0.56, 0.80],
        [0.36, 0.81], [0.22, 0.72], [0.205, 0.56], [0.32, 0.465],
        [0.51, 0.447], [0.72, 0.485], [0.875, 0.595], [0.985, 0.76],
        [1.14, 1.11]
    ];

    function createCubicBezier(x1, y1, x2, y2) {
        const cx = 3 * x1;
        const bx = 3 * (x2 - x1) - cx;
        const ax = 1 - cx - bx;

        const cy = 3 * y1;
        const by = 3 * (y2 - y1) - cy;
        const ay = 1 - cy - by;

        function sampleX(t) { return ((ax * t + bx) * t + cx) * t; }
        function sampleY(t) { return ((ay * t + by) * t + cy) * t; }
        function sampleDerivX(t) { return (3 * ax * t + 2 * bx) * t + cx; }

        return function evaluate(u) {
            if (u <= 0) return 0;
            if (u >= 1) return 1;

            let t = u;
            for (let i = 0; i < 6; i++) {
                const err = sampleX(t) - u;
                if (Math.abs(err) < 1e-6) return sampleY(t);
                const d = sampleDerivX(t);
                if (Math.abs(d) < 1e-6) break;
                t -= err / d;
            }
            if (t < 0 || t > 1 || Math.abs(sampleX(t) - u) > 1e-5) {
                let lo = 0;
                let hi = 1;
                t = u;
                for (let i = 0; i < 16; i++) {
                    const x = sampleX(t);
                    if (Math.abs(x - u) < 1e-6) break;
                    if (x < u) lo = t;
                    else hi = t;
                    t = 0.5 * (lo + hi);
                }
            }
            return sampleY(t);
        };
    }

    const easeHead = createCubicBezier(0.468, 0.190, 0.456, 0.624);
    const easeTail = createCubicBezier(0.548, 0.290, 0.432, 0.744);
    const easeWidthDraw = createCubicBezier(0.642, 0.278, 0.500, 0.674);
    const easeWidthErase = createCubicBezier(0.194, 0.110, 0.392, 0.632);

    let sampledPath = null;
    function getSampledPath() {
        if (sampledPath) return sampledPath;

        const pts = WAYPOINTS.map(function (p) { return [p[0] * VB_W, p[1] * VB_H]; });
        const first = pts[0];
        const second = pts[1];
        const prevLast = pts[pts.length - 2];
        const last = pts[pts.length - 1];

        const ext = [
            [2 * first[0] - second[0], 2 * first[1] - second[1]]
        ].concat(pts, [
            [2 * last[0] - prevLast[0], 2 * last[1] - prevLast[1]]
        ]);

        const STEPS_PER_SEG = 18;
        const count = (pts.length - 1) * STEPS_PER_SEG + 1;
        const xs = new Float32Array(count);
        const ys = new Float32Array(count);
        const cum = new Float32Array(count);

        xs[0] = pts[0][0];
        ys[0] = pts[0][1];
        cum[0] = 0;

        let idx = 1;
        let totalLen = 0;
        for (let i = 1; i < ext.length - 2; i++) {
            const p0 = ext[i - 1];
            const p1 = ext[i];
            const p2 = ext[i + 1];
            const p3 = ext[i + 2];

            const c1x = p1[0] + (p2[0] - p0[0]) / 6;
            const c1y = p1[1] + (p2[1] - p0[1]) / 6;
            const c2x = p2[0] - (p3[0] - p1[0]) / 6;
            const c2y = p2[1] - (p3[1] - p1[1]) / 6;

            for (let s = 1; s <= STEPS_PER_SEG; s++) {
                const t = s / STEPS_PER_SEG;
                const mt = 1 - t;
                const mt2 = mt * mt;
                const t2 = t * t;
                const x = mt2 * mt * p1[0] + 3 * mt2 * t * c1x + 3 * mt * t2 * c2x + t2 * t * p2[0];
                const y = mt2 * mt * p1[1] + 3 * mt2 * t * c1y + 3 * mt * t2 * c2y + t2 * t * p2[1];
                totalLen += Math.hypot(x - xs[idx - 1], y - ys[idx - 1]);
                xs[idx] = x;
                ys[idx] = y;
                cum[idx] = totalLen;
                idx++;
            }
        }

        sampledPath = { xs: xs, ys: ys, cum: cum, count: count, totalLen: totalLen };
        return sampledPath;
    }

    function findSegmentIndex(cum, count, dist) {
        let lo = 0;
        let hi = count - 1;
        while (hi - lo > 1) {
            const mid = (lo + hi) >> 1;
            if (cum[mid] <= dist) lo = mid;
            else hi = mid;
        }
        return lo;
    }

    let isTransitioning = false;
    let activeRaf = null;
    let resizeHandler = null;
    let slideEnterPending = false;
    let slideEnterDone = false;

    function isLoginPage() {
        return (
            document.documentElement.classList.contains('bk-login-page') ||
            window.location.pathname === '/login'
        );
    }

    if (window.location.pathname === '/login') {
        document.documentElement.classList.add('bk-login-page');
    }

    function ensureStyle() {
        if (document.getElementById('bk-tr-style')) return;
        const style = document.createElement('style');
        style.id = 'bk-tr-style';
        style.textContent =
            /* ── Spiral Transition Styles ── */
            'html.bk-tr-hold { background-color: ' + BRAND_BLUE + ' !important; }' +
            '#bk-tr-overlay {' +
            '  position: fixed;' +
            '  inset: 0;' +
            '  width: 100%;' +
            '  height: 100%;' +
            '  z-index: 2147483647;' +
            '  overflow: hidden;' +
            '  pointer-events: all;' +
            '  user-select: none;' +
            '  -webkit-user-select: none;' +
            '  contain: strict;' +
            '  will-change: transform;' +
            '  transform: translateZ(0);' +
            '}' +
            '#bk-tr-overlay.bk-tr-solid { background-color: ' + BRAND_BLUE + '; }' +
            '#bk-tr-overlay.bk-tr-revealing { pointer-events: none; }' +
            '#bk-tr-canvas {' +
            '  position: absolute;' +
            '  inset: 0;' +
            '  width: 100%;' +
            '  height: 100%;' +
            '  display: block;' +
            '}' +

            /* ── Universal Slide Transition Styles ── */
            'html.bk-slide-lock, html.bk-slide-lock body { overflow-x: hidden !important; }' +
            'html.bk-slide-entering body > :not(nav.navbar):not(script):not(style):not(.toast):not(.modal-overlay):not(.proof-modal-overlay):not(#langToggleBtn) {' +
            '  opacity: 0 !important;' +
            '  visibility: hidden !important;' +
            '}' +

            /* ── Global 90-degree Square Corners for Buttons (excluding /login and main navbar) ── */
            'html:not(.bk-login-page) button:not(.nav-icon-btn):not(.btn-admin-panel):not(.clear-search-btn):not(.lang-toggle-btn):not(.btn-lihat-pesanan),' +
            'html:not(.bk-login-page) input[type="button"],' +
            'html:not(.bk-login-page) input[type="submit"],' +
            'html:not(.bk-login-page) a[class*="btn-"],' +
            'html:not(.bk-login-page) .preview-card-btn {' +
            '  border-radius: 0 !important;' +
            '}' +

            /* ── Uiverse.io by e-coders Diagonal Curtain Hover Effect using BarangKita Primary/Secondary Colors ── */
            '.bk-uiverse-btn {' +
            '  overflow: hidden !important;' +
            '  border-radius: 0 !important;' +
            '  user-select: none;' +
            '  -webkit-user-select: none;' +
            '  touch-action: manipulation;' +
            '}' +
            '.bk-uiverse-btn > .bk-btn-front {' +
            '  position: relative;' +
            '  display: inline-flex;' +
            '  align-items: center;' +
            '  justify-content: center;' +
            '  gap: inherit;' +
            '  transition: color 600ms cubic-bezier(0.48, 0, 0.12, 1);' +
            '  z-index: 10;' +
            '}' +
            '.bk-uiverse-btn > .bk-btn-hover {' +
            '  color: #ffffff !important;' +
            '  display: inline-flex;' +
            '  align-items: center;' +
            '  justify-content: center;' +
            '  gap: inherit;' +
            '  position: absolute;' +
            '  top: 50%;' +
            '  left: 50%;' +
            '  width: 100%;' +
            '  padding: 0 6px;' +
            '  white-space: nowrap;' +
            '  pointer-events: none;' +
            '  z-index: 100;' +
            '  opacity: 0;' +
            '  transform: translateX(-50%) translateY(225%);' +
            '  transition: all 500ms cubic-bezier(0.48, 0, 0.12, 1);' +
            '}' +
            '.bk-uiverse-btn > .bk-btn-hover svg { stroke: currentColor; }' +
            '.bk-uiverse-btn:after {' +
            '  content: "";' +
            '  position: absolute;' +
            '  bottom: -200%;' +
            '  left: 0;' +
            '  width: 100%;' +
            '  height: 200%;' +
            '  background-color: var(--bk-curtain-bg, ' + BRAND_BLUE + ');' +
            '  transform-origin: bottom center;' +
            '  transition: transform 600ms cubic-bezier(0.48, 0, 0.12, 1);' +
            '  transform: skewY(9.3deg) scaleY(0);' +
            '  z-index: 50;' +
            '  pointer-events: none;' +
            '}' +
            '.bk-uiverse-btn:hover:not(:disabled):after {' +
            '  transform-origin: bottom center;' +
            '  transform: skewY(9.3deg) scaleY(2.6);' +
            '}' +
            '.bk-uiverse-btn:hover:not(:disabled) > .bk-btn-hover {' +
            '  transform: translateX(-50%) translateY(-50%);' +
            '  opacity: 1;' +
            '  transition: all 900ms cubic-bezier(0.48, 0, 0.12, 1);' +
            '}' +

            /* ══════════════════════════════════════════════════════
               UNIVERSAL MOBILE & MULTI-DESKTOP RESPONSIVE RULES
            ══════════════════════════════════════════════════════ */
            'html, body { max-width: 100%; }' +
            'img { max-width: 100%; }' +
            '.toast { max-width: calc(100vw - 32px) !important; text-align: center; white-space: normal; }' +

            /* Tablet & Small Laptop Navbar */
            '@media (max-width: 1024px) {' +
            '  .navbar { padding: 0 24px !important; }' +
            '  .nav-search { margin: 0 20px !important; }' +
            '}' +

            /* Mobile Two-Row Navbar + Universal Page Adaptations */
            '@media (max-width: 768px) {' +
            '  .navbar {' +
            '    height: auto !important;' +
            '    min-height: 58px;' +
            '    padding: 10px 16px 12px !important;' +
            '    flex-wrap: wrap !important;' +
            '    row-gap: 10px;' +
            '    column-gap: 12px;' +
            '  }' +
            '  .nav-logo img { height: 30px !important; }' +
            '  .nav-logo-fallback .logo-name { font-size: 18px !important; }' +
            '  .nav-icons { gap: 14px !important; margin-left: auto; }' +
            '  .nav-search {' +
            '    order: 3 !important;' +
            '    flex: 1 0 100% !important;' +
            '    max-width: none !important;' +
            '    margin: 0 !important;' +
            '    width: 100% !important;' +
            '  }' +
            '  .nav-search input {' +
            '    font-size: 16px !important;' +
            '    padding: 9px 44px 9px 16px !important;' +
            '  }' +
            '  .btn-lihat-pesanan {' +
            '    padding: 7px 12px !important;' +
            '    font-size: 12px !important;' +
            '  }' +

            /* Cart Page Mobile */
            '  .cart-content { margin: 20px auto !important; padding: 0 14px 40px !important; }' +
            '  .cart-item { flex-wrap: wrap !important; padding: 14px !important; gap: 12px !important; }' +
            '  .cart-item .item-thumb { width: 72px !important; height: 72px !important; }' +
            '  .cart-item .item-details { min-width: calc(100% - 124px); }' +
            '  .cart-item .item-right {' +
            '    flex-direction: row !important;' +
            '    align-items: center !important;' +
            '    justify-content: space-between !important;' +
            '    flex-wrap: wrap;' +
            '    width: 100% !important;' +
            '    min-width: 0 !important;' +
            '    padding-top: 10px;' +
            '    border-top: 1px solid #f0ece0;' +
            '  }' +
            '  .cart-item .price-label, .cart-item .price-satuan, .cart-item .price-total-label, .cart-item .price-total { text-align: left !important; }' +
            '  .qty-btn { width: 32px !important; height: 32px !important; }' +
            '  .summary-card { padding: 16px !important; }' +
            '  .total-amount { font-size: 19px !important; }' +
            '  .empty-cart { padding: 48px 20px !important; }' +

            /* Checkout Page Mobile */
            '  .checkout-content { margin: 20px auto !important; padding: 0 14px 48px !important; }' +
            '  .checkout-content .card { padding: 18px 16px !important; }' +
            '  .checkout-item { flex-wrap: wrap !important; gap: 12px !important; }' +
            '  .checkout-item .item-thumb { width: 72px !important; height: 72px !important; }' +
            '  .checkout-item .item-pricing {' +
            '    width: 100% !important;' +
            '    min-width: 0 !important;' +
            '    flex-direction: row !important;' +
            '    justify-content: space-between !important;' +
            '    align-items: center !important;' +
            '    flex-wrap: wrap;' +
            '    padding-top: 8px;' +
            '    border-top: 1px solid #f0ece0;' +
            '  }' +
            '  .dest-search-row { flex-direction: column !important; }' +
            '  .btn-dest-search { padding: 12px 18px !important; width: 100%; }' +
            '  .courier-option { flex-direction: column !important; align-items: flex-start !important; gap: 8px !important; }' +
            '  .courier-price { align-self: flex-end; }' +
            '  .checkout-content .action-buttons { flex-direction: column-reverse !important; gap: 10px !important; }' +
            '  .total-row-amount { font-size: 19px !important; }' +

            /* Final Checkout Page Mobile */
            '  .payment-container, .final-content, .content { padding-left: 14px !important; padding-right: 14px !important; }' +
            '  .proof-actions, .footer-nav-actions { flex-direction: column !important; width: 100%; }' +
            '  .proof-actions button, .footer-nav-actions a { width: 100% !important; text-align: center; justify-content: center; }' +

            /* Profile & Edit Profile Mobile */
            '  .profile-card .card-body, .edit-card .card-body { padding: 66px 20px 26px !important; }' +
            '  .edit-card .card-body.no-banner { padding: 24px 20px !important; }' +
            '  .edit-card .action-buttons { flex-direction: column-reverse !important; gap: 10px !important; }' +
            '  .field-input { font-size: 16px !important; }' +

            /* Order History Mobile */
            '  .order-card { flex-direction: column !important; align-items: stretch !important; gap: 12px !important; padding: 16px !important; }' +
            '  .order-card .card-left { gap: 12px !important; }' +
            '  .order-card .card-right {' +
            '    flex-direction: row !important;' +
            '    height: auto !important;' +
            '    align-items: center !important;' +
            '    justify-content: space-between !important;' +
            '    width: 100%;' +
            '    padding-top: 10px;' +
            '    border-top: 1px solid #f0ece0;' +
            '  }' +
            '  .detail-section { padding: 16px !important; }' +
            '  .detail-header-flex { flex-wrap: wrap; gap: 6px; }' +
            '  .detail-product { gap: 12px !important; align-items: flex-start !important; }' +
            '  .proof-info-col { min-width: 0 !important; width: 100%; }' +
            '  .proof-btn-row { flex-direction: column; align-items: stretch !important; }' +
            '  .btn-proof-action { width: 100%; }' +

            /* Admin Dashboard & Admin Orders Mobile */
            '  .header-card { flex-direction: column !important; align-items: stretch !important; gap: 14px !important; padding: 18px !important; }' +
            '  .btn-tambah { width: 100%; justify-content: center; }' +
            '  .item-row { flex-wrap: wrap !important; padding: 16px !important; gap: 12px !important; }' +
            '  .item-row .item-thumb { width: 68px !important; height: 68px !important; }' +
            '  .item-row .item-right {' +
            '    width: 100% !important;' +
            '    justify-content: space-between !important;' +
            '    padding-top: 12px;' +
            '    border-top: 1px solid #f0ece0;' +
            '  }' +
            '  .item-row .item-price { min-width: 0 !important; text-align: left !important; font-size: 16px !important; }' +
            '  .order-card-top { flex-direction: column !important; align-items: stretch !important; gap: 12px !important; }' +
            '  .order-shipping-bar { flex-direction: column !important; align-items: stretch !important; }' +
            '  .shipping-input-group, .proof-group { min-width: 0 !important; width: 100%; }' +
            '  .btn-save-shipping, .btn-view-proof { width: 100%; justify-content: center; }' +
            '  .modal-box, .proof-modal { padding: 20px 16px !important; }' +
            '}' +

            /* Small Phones (<= 420px) */
            '@media (max-width: 420px) {' +
            '  .navbar { padding: 8px 12px 10px !important; }' +
            '  .nav-logo img { height: 26px !important; }' +
            '  .nav-icons { gap: 10px !important; }' +
            '}';

        (document.head || document.documentElement).appendChild(style);
    }

    ensureStyle();

    /* ══════════════════════════════════════════════════════
       1. CANVAS SPIRAL BRUSHSTROKE PAGE TRANSITION
    ══════════════════════════════════════════════════════ */

    function createCanvasOverlay(solidInitial) {
        ensureStyle();
        const existing = document.getElementById('bk-tr-overlay');
        if (existing) existing.remove();
        if (resizeHandler) {
            window.removeEventListener('resize', resizeHandler);
            resizeHandler = null;
        }

        const overlay = document.createElement('div');
        overlay.id = 'bk-tr-overlay';
        overlay.setAttribute('aria-hidden', 'true');
        if (solidInitial) overlay.classList.add('bk-tr-solid');

        const canvas = document.createElement('canvas');
        canvas.id = 'bk-tr-canvas';
        overlay.appendChild(canvas);

        document.documentElement.appendChild(overlay);

        const ctx = canvas.getContext('2d', { alpha: true });
        let widthPx = 0;
        let heightPx = 0;
        let scaleX = 1;
        let scaleY = 1;

        function sizeCanvas() {
            const dpr = Math.min(window.devicePixelRatio || 1, 2);
            const cssW = Math.max(1, overlay.clientWidth || window.innerWidth);
            const cssH = Math.max(1, overlay.clientHeight || window.innerHeight);
            widthPx = Math.round(cssW * dpr);
            heightPx = Math.round(cssH * dpr);
            if (canvas.width !== widthPx || canvas.height !== heightPx) {
                canvas.width = widthPx;
                canvas.height = heightPx;
            }
            scaleX = widthPx / VB_W;
            scaleY = heightPx / VB_H;
        }

        sizeCanvas();
        resizeHandler = sizeCanvas;
        window.addEventListener('resize', resizeHandler, { passive: true });

        function renderSlice(startFrac, endFrac, strokeWidth) {
            ctx.setTransform(1, 0, 0, 1, 0, 0);
            ctx.clearRect(0, 0, widthPx, heightPx);

            if (endFrac <= startFrac || strokeWidth <= 0) return;

            const sp = getSampledPath();
            const d0 = Math.max(0, startFrac) * sp.totalLen;
            const d1 = Math.min(1, endFrac) * sp.totalLen;
            if (d1 - d0 < 0.5) return;

            const i0 = findSegmentIndex(sp.cum, sp.count, d0);
            const i1 = findSegmentIndex(sp.cum, sp.count, d1);

            const seg0Len = sp.cum[i0 + 1] - sp.cum[i0];
            const f0 = seg0Len > 0 ? (d0 - sp.cum[i0]) / seg0Len : 0;
            const sx = sp.xs[i0] + (sp.xs[i0 + 1] - sp.xs[i0]) * f0;
            const sy = sp.ys[i0] + (sp.ys[i0 + 1] - sp.ys[i0]) * f0;

            const seg1Len = i1 + 1 < sp.count ? sp.cum[i1 + 1] - sp.cum[i1] : 0;
            const f1 = seg1Len > 0 ? (d1 - sp.cum[i1]) / seg1Len : 0;
            const ex = i1 + 1 < sp.count ? sp.xs[i1] + (sp.xs[i1 + 1] - sp.xs[i1]) * f1 : sp.xs[sp.count - 1];
            const ey = i1 + 1 < sp.count ? sp.ys[i1] + (sp.ys[i1 + 1] - sp.ys[i1]) * f1 : sp.ys[sp.count - 1];

            ctx.setTransform(scaleX, 0, 0, scaleY, 0, 0);
            ctx.beginPath();
            ctx.moveTo(sx, sy);
            for (let i = i0 + 1; i <= i1; i++) {
                ctx.lineTo(sp.xs[i], sp.ys[i]);
            }
            ctx.lineTo(ex, ey);
            ctx.strokeStyle = BRAND_BLUE;
            ctx.lineWidth = strokeWidth;
            ctx.lineCap = 'round';
            ctx.lineJoin = 'round';
            ctx.stroke();
        }

        function fillSolid() {
            ctx.setTransform(1, 0, 0, 1, 0, 0);
            ctx.fillStyle = BRAND_BLUE;
            ctx.fillRect(0, 0, widthPx, heightPx);
        }

        if (solidInitial) fillSolid();

        return { overlay: overlay, renderSlice: renderSlice, fillSolid: fillSolid, sizeCanvas: sizeCanvas };
    }

    function cleanupOverlay() {
        if (activeRaf !== null) {
            cancelAnimationFrame(activeRaf);
            activeRaf = null;
        }
        if (resizeHandler) {
            window.removeEventListener('resize', resizeHandler);
            resizeHandler = null;
        }
        const overlay = document.getElementById('bk-tr-overlay');
        if (overlay) overlay.remove();
        document.documentElement.classList.remove('bk-tr-hold', 'bk-slide-lock', 'bk-slide-entering');
        isTransitioning = false;
    }

    function prefetchUrl(url) {
        try {
            if (!url || url.charAt(0) !== '/') return;
            const link = document.createElement('link');
            link.rel = 'prefetch';
            link.as = 'document';
            link.href = url;
            (document.head || document.documentElement).appendChild(link);
        } catch (e) {}
    }

    function bkTransitionTo(url) {
        if (!url || isTransitioning) return;
        isTransitioning = true;

        prefetchUrl(url);
        getSampledPath();

        const view = createCanvasOverlay(false);
        let lastNow = null;
        let elapsed = 0;

        function step(now) {
            if (lastNow === null) {
                lastNow = now;
            } else {
                const dt = Math.min(Math.max(0, now - lastNow), MAX_FRAME_DT_MS);
                elapsed += dt;
                lastNow = now;
            }

            const u = Math.min(1, elapsed / DRAW_DURATION_MS);
            const headFrac = easeHead(u);
            const strokeWidth = START_WIDTH + (PEAK_WIDTH - START_WIDTH) * easeWidthDraw(u);

            view.renderSlice(0, headFrac, strokeWidth);

            if (u < 1) {
                activeRaf = requestAnimationFrame(step);
            } else {
                view.fillSolid();
                view.overlay.classList.add('bk-tr-solid');
                document.documentElement.classList.add('bk-tr-hold');
                try {
                    sessionStorage.setItem(STORAGE_KEY, String(Date.now()));
                } catch (e) {}
                activeRaf = requestAnimationFrame(function () {
                    window.location.href = url;
                });
            }
        }

        activeRaf = requestAnimationFrame(step);
    }

    function bkTransitionLink(event, url) {
        if (event && (event.metaKey || event.ctrlKey || event.shiftKey || event.altKey || event.button !== 0)) {
            return true;
        }
        if (event) event.preventDefault();
        bkTransitionTo(url);
        return false;
    }

    function runRevealTransition(startedTs) {
        document.documentElement.classList.add('bk-tr-hold');
        const view = createCanvasOverlay(true);
        view.overlay.classList.add('bk-tr-revealing');
        getSampledPath();

        let started = false;

        function beginUnwind(startNow) {
            if (started) return;
            started = true;

            view.sizeCanvas();
            view.renderSlice(0, 1, PEAK_WIDTH);
            view.overlay.classList.remove('bk-tr-solid');
            document.documentElement.classList.remove('bk-tr-hold');

            let lastNow = typeof startNow === 'number' ? startNow : null;
            let elapsed = 0;

            function step(now) {
                if (lastNow === null) {
                    lastNow = now;
                } else {
                    const dt = Math.min(Math.max(0, now - lastNow), MAX_FRAME_DT_MS);
                    elapsed += dt;
                    lastNow = now;
                }

                const u = Math.min(1, elapsed / ERASE_DURATION_MS);
                const tailFrac = easeTail(u);
                const strokeWidth = PEAK_WIDTH - (PEAK_WIDTH - END_WIDTH) * easeWidthErase(u);

                view.renderSlice(tailFrac, 1, strokeWidth);

                if (u < 1) {
                    activeRaf = requestAnimationFrame(step);
                } else {
                    cleanupOverlay();
                }
            }

            activeRaf = requestAnimationFrame(step);
        }

        function waitUntilSettled() {
            const settleDeadline = Date.now() + MAX_SETTLE_WAIT_MS;
            let fontsReady = !(document.fonts && document.fonts.ready);

            if (!fontsReady) {
                document.fonts.ready.then(function () { fontsReady = true; }, function () { fontsReady = true; });
            }

            let prevTs = null;
            let quietFrames = 0;

            function checkFrame(now) {
                const elapsedTotal = Date.now() - startedTs;
                const pastDeadline = Date.now() >= settleDeadline;

                if (prevTs !== null) {
                    if (now - prevTs <= 24) quietFrames++;
                    else quietFrames = 0;
                }
                prevTs = now;

                if (pastDeadline || (elapsedTotal >= MIN_HOLD_MS && fontsReady && quietFrames >= 2)) {
                    beginUnwind(now);
                } else {
                    activeRaf = requestAnimationFrame(checkFrame);
                }
            }

            activeRaf = requestAnimationFrame(checkFrame);
        }

        if (document.readyState === 'loading') {
            document.addEventListener('DOMContentLoaded', waitUntilSettled, { once: true });
        } else {
            waitUntilSettled();
        }
    }

    /* ══════════════════════════════════════════════════════
       2. UNIVERSAL SMOOTH SLIDING TRANSITION
          Slow start -> fast middle -> slow finish
          Used for product cards & all pages without spiral transition
    ══════════════════════════════════════════════════════ */

    function collectSlideTargets() {
        const path = window.location.pathname;
        let selectors = null;

        if (path === '/home' || path === '/') {
            selectors = ['.hero-content h1', '.hero-content p', '.hero-image', '#searchStatusBar', '.items-grid', 'footer'];
        } else if (path === '/item-detail') {
            selectors = ['.image-card', '.detail-name', '.detail-price', '.detail-desc-label', '.detail-desc', '.action-row', '.other-section h2', '.other-grid'];
        } else if (path === '/cart') {
            selectors = ['.cart-content .cart-item', '.cart-content .empty-cart', '.summary-card'];
        } else if (path === '/checkout') {
            selectors = ['.checkout-content .card'];
        } else if (path === '/profile') {
            selectors = ['.profile-card'];
        } else if (path === '/edit-profile') {
            selectors = ['.edit-card'];
        } else if (path === '/order-history') {
            selectors = ['.content .page-title', '.order-card', '#detailView .btn-back-detail', '#detailView .detail-section', '.empty-state'];
        } else if (path === '/admin-dashboard') {
            selectors = ['.header-card', '.items-list'];
        } else if (path === '/admin-orders') {
            selectors = ['.header-card', '.orders-list'];
        }

        const targets = [];
        if (selectors) {
            for (let i = 0; i < selectors.length; i++) {
                const found = document.querySelectorAll(selectors[i]);
                for (let j = 0; j < found.length; j++) {
                    const el = found[j];
                    if (el && el.offsetParent !== null && targets.indexOf(el) === -1) {
                        targets.push(el);
                        if (targets.length >= 10) break;
                    }
                }
                if (targets.length >= 10) break;
            }
        }

        // Universal fallback: all visible top-level non-navbar/non-overlay blocks
        if (targets.length === 0 && document.body) {
            const kids = document.body.children;
            for (let i = 0; i < kids.length; i++) {
                const el = kids[i];
                const tag = el.tagName;
                if (
                    tag === 'SCRIPT' ||
                    tag === 'STYLE' ||
                    tag === 'NAV' ||
                    el.id === 'langToggleBtn' ||
                    el.classList.contains('toast') ||
                    el.classList.contains('modal-overlay') ||
                    el.classList.contains('proof-modal-overlay')
                ) {
                    continue;
                }
                if (el.offsetParent !== null) {
                    targets.push(el);
                }
            }
        }

        return targets;
    }

    function bkSlideTo(url) {
        if (!url || isTransitioning) return;
        isTransitioning = true;

        prefetchUrl(url);
        document.documentElement.classList.add('bk-slide-lock');

        const targets = collectSlideTargets();
        const maxDelay = Math.min(110, Math.max(0, targets.length - 1) * 20);

        targets.forEach(function (el, idx) {
            const delay = Math.min(110, idx * 20);
            el.style.willChange = 'transform, opacity';
            el.style.transition =
                'transform ' + SLIDE_OUT_DURATION_MS + 'ms ' + SLIDE_EASE + ' ' + delay + 'ms, ' +
                'opacity ' + Math.round(SLIDE_OUT_DURATION_MS * 0.82) + 'ms ' + SLIDE_EASE + ' ' + delay + 'ms';
        });

        requestAnimationFrame(function () {
            targets.forEach(function (el) {
                el.style.transform = 'translate3d(-95vw, 0, 0)';
                el.style.opacity = '0';
            });
        });

        try {
            sessionStorage.setItem(SLIDE_STORAGE_KEY, String(Date.now()));
        } catch (e) {}

        setTimeout(function () {
            window.location.href = url;
        }, SLIDE_OUT_DURATION_MS + Math.round(maxDelay * 0.7));
    }

    function runSlideEnterAnimation() {
        if (!slideEnterPending || slideEnterDone) return;
        slideEnterDone = true;
        slideEnterPending = false;

        try { window.scrollTo(0, 0); } catch (e) {}

        const targets = collectSlideTargets();
        const delays = [0, 35, 70, 100, 130, 160, 190, 220, 240, 260];

        targets.forEach(function (el) {
            el.style.transition = 'none';
            el.style.transform = 'translate3d(68vw, 0, 0)';
            el.style.opacity = '0';
            el.style.willChange = 'transform, opacity';
        });

        document.documentElement.classList.remove('bk-slide-entering');
        void document.documentElement.offsetWidth;

        requestAnimationFrame(function () {
            let maxFinish = SLIDE_IN_DURATION_MS;
            targets.forEach(function (el, idx) {
                const delay = idx < delays.length ? delays[idx] : 220;
                const finish = SLIDE_IN_DURATION_MS + delay;
                if (finish > maxFinish) maxFinish = finish;

                el.style.transition =
                    'transform ' + SLIDE_IN_DURATION_MS + 'ms ' + SLIDE_EASE + ' ' + delay + 'ms, ' +
                    'opacity ' + Math.round(SLIDE_IN_DURATION_MS * 0.78) + 'ms ' + SLIDE_EASE + ' ' + delay + 'ms';
                el.style.transform = 'translate3d(0, 0, 0)';
                el.style.opacity = '1';
            });

            setTimeout(function () {
                targets.forEach(function (el) {
                    el.style.transition = '';
                    el.style.transform = '';
                    el.style.opacity = '';
                    el.style.willChange = '';
                });
                document.documentElement.classList.remove('bk-slide-lock');
            }, maxFinish + 60);
        });
    }

    function bkNotifyDetailReady() {
        if (!slideEnterPending) return;
        runSlideEnterAnimation();
    }

    // Delegated click handler catches ALL internal <a> links that aren't already spiral-handled
    document.addEventListener('click', function (event) {
        if (
            event.defaultPrevented ||
            event.metaKey ||
            event.ctrlKey ||
            event.shiftKey ||
            event.altKey ||
            event.button !== 0
        ) {
            return;
        }
        const target = event.target;
        if (!target || typeof target.closest !== 'function') return;
        const link = target.closest('a[href]');
        if (!link) return;

        // Skip external links, new-tab links, download links, hash-only links, or spiral-handled links
        if (link.hasAttribute('download')) return;
        const targetAttr = link.getAttribute('target');
        if (targetAttr && targetAttr !== '_self') return;
        if (link.id === 'navLogo') return;

        const href = link.getAttribute('href');
        if (!href || href.charAt(0) !== '/' || href.indexOf('//') === 0) return;
        if (href === '/tentang-kami') return;

        event.preventDefault();
        bkSlideTo(href);
    });

    /* ══════════════════════════════════════════════════════
       3. UNIVERSAL BUTTON ENHANCER (90° ANGLES + UIVERSE HOVER)
          Uses BarangKita Primary (#1A5FCC) / Secondary (#4DD9D5)
          Excludes main navbar buttons and /login page
    ══════════════════════════════════════════════════════ */

    const BUTTON_SELECTOR = 'button, a[class*="btn-"], .preview-card-btn';
    let isMutatingButtons = false;

    function stripDuplicateIds(node) {
        if (node.nodeType !== 1) return;
        if (node.hasAttribute('id')) node.removeAttribute('id');
        if (node.hasAttribute('data-i18n')) node.removeAttribute('data-i18n');
        if (node.hasAttribute('data-i18n-html')) node.removeAttribute('data-i18n-html');
        const children = node.children;
        for (let i = 0; i < children.length; i++) {
            stripDuplicateIds(children[i]);
        }
    }

    function pickCurtainColor(btn) {
        const bg = window.getComputedStyle(btn).backgroundColor || '';
        const match = bg.match(/rgba?\(\s*(\d+)\s*,\s*(\d+)\s*,\s*(\d+)(?:\s*,\s*([\d.]+))?\s*\)/);
        if (match) {
            const r = parseInt(match[1], 10);
            const g = parseInt(match[2], 10);
            const b = parseInt(match[3], 10);
            const a = match[4] !== undefined ? parseFloat(match[4]) : 1;
            if (a > 0.5 && b > 150 && r < 80 && g < 140) {
                return BRAND_SECONDARY;
            }
        }
        return BRAND_BLUE;
    }

    function enhanceButton(btn) {
        if (!btn || btn.nodeType !== 1) return;
        if (isLoginPage()) return;
        if (btn.classList.contains('bk-no-uiverse')) return;
        if (btn.closest && btn.closest('.navbar')) return;

        const existingFront = btn.querySelector(':scope > .bk-btn-front');
        const existingHover = btn.querySelector(':scope > .bk-btn-hover');
        if (existingFront && existingHover) return;

        const hasVisibleContent = Array.from(btn.childNodes).some(function (n) {
            if (n.nodeType === 1 && n.classList.contains('cart-badge')) return false;
            if (n.nodeType === 3) return n.textContent.trim().length > 0;
            return n.nodeType === 1;
        });
        if (!hasVisibleContent) return;

        isMutatingButtons = true;
        try {
            const computedPos = window.getComputedStyle(btn).position;
            if (computedPos === 'static') {
                btn.style.position = 'relative';
            }

            btn.style.setProperty('--bk-curtain-bg', pickCurtainColor(btn));
            btn.classList.add('bk-uiverse-btn');

            const badges = [];
            const contentNodes = [];
            Array.from(btn.childNodes).forEach(function (node) {
                if (node.nodeType === 1 && node.classList.contains('cart-badge')) {
                    badges.push(node);
                } else {
                    contentNodes.push(node);
                }
            });

            const frontSpan = document.createElement('span');
            frontSpan.className = 'bk-btn-front';

            const hoverSpan = document.createElement('span');
            hoverSpan.className = 'bk-btn-hover';
            hoverSpan.setAttribute('aria-hidden', 'true');

            contentNodes.forEach(function (node) {
                const clone = node.cloneNode(true);
                stripDuplicateIds(clone);
                frontSpan.appendChild(node);
                hoverSpan.appendChild(clone);
            });

            btn.textContent = '';
            btn.appendChild(frontSpan);
            btn.appendChild(hoverSpan);
            badges.forEach(function (badge) { btn.appendChild(badge); });
        } finally {
            isMutatingButtons = false;
        }
    }

    function enhanceAllButtons(root) {
        if (isLoginPage()) return;
        const scope = root || document;
        if (scope.nodeType === 1 && scope.matches && scope.matches(BUTTON_SELECTOR)) {
            enhanceButton(scope);
        }
        const list = scope.querySelectorAll ? scope.querySelectorAll(BUTTON_SELECTOR) : [];
        for (let i = 0; i < list.length; i++) {
            enhanceButton(list[i]);
        }
    }

    function initButtonEnhancer() {
        if (isLoginPage()) return;
        enhanceAllButtons(document);

        if (typeof MutationObserver === 'function' && document.body) {
            const observer = new MutationObserver(function (mutations) {
                if (isMutatingButtons) return;
                for (let i = 0; i < mutations.length; i++) {
                    const m = mutations[i];
                    if (m.target && m.target.nodeType === 1) {
                        const parentBtn = m.target.closest ? m.target.closest(BUTTON_SELECTOR) : null;
                        if (parentBtn && !(parentBtn.closest && parentBtn.closest('.navbar'))) {
                            const front = parentBtn.querySelector(':scope > .bk-btn-front');
                            const hover = parentBtn.querySelector(':scope > .bk-btn-hover');
                            if (!front || !hover) {
                                enhanceButton(parentBtn);
                            } else if (front.contains(m.target)) {
                                isMutatingButtons = true;
                                try {
                                    hover.innerHTML = '';
                                    Array.from(front.childNodes).forEach(function (n) {
                                        const c = n.cloneNode(true);
                                        stripDuplicateIds(c);
                                        hover.appendChild(c);
                                    });
                                } finally {
                                    isMutatingButtons = false;
                                }
                            }
                        }
                    }
                    for (let j = 0; j < m.addedNodes.length; j++) {
                        const added = m.addedNodes[j];
                        if (added.nodeType === 1) {
                            enhanceAllButtons(added);
                        }
                    }
                }
            });
            observer.observe(document.body, { childList: true, subtree: true, characterData: true });
        }

        window.addEventListener('languageChanged', function () {
            enhanceAllButtons(document);
        });
    }

    if (document.readyState === 'loading') {
        document.addEventListener('DOMContentLoaded', initButtonEnhancer, { once: true });
    } else {
        initButtonEnhancer();
    }

    /* ══════════════════════════════════════════════════════
       4. INCOMING TRANSITION BOOTSTRAP (SYNCHRONOUS IN <head>)
    ══════════════════════════════════════════════════════ */

    (function checkIncomingTransitions() {
        try {
            const spiralRaw = sessionStorage.getItem(STORAGE_KEY);
            if (spiralRaw) {
                sessionStorage.removeItem(STORAGE_KEY);
                const ts = parseInt(spiralRaw, 10);
                if (!isNaN(ts) && Date.now() - ts < STORAGE_TTL_MS) {
                    runRevealTransition(ts);
                    return;
                }
            }

            const slideRaw = sessionStorage.getItem(SLIDE_STORAGE_KEY);
            if (slideRaw) {
                sessionStorage.removeItem(SLIDE_STORAGE_KEY);
                const ts = parseInt(slideRaw, 10);
                if (!isNaN(ts) && Date.now() - ts < STORAGE_TTL_MS) {
                    slideEnterPending = true;
                    document.documentElement.classList.add('bk-slide-lock', 'bk-slide-entering');

                    const onReady = function () {
                        if (window.location.pathname === '/item-detail') {
                            // Wait for item detail renderDetail() (with fallback)
                            setTimeout(function () {
                                if (slideEnterPending) runSlideEnterAnimation();
                            }, 700);
                        } else {
                            // All other pages slide in cleanly right after DOM settles
                            requestAnimationFrame(function () {
                                if (slideEnterPending) runSlideEnterAnimation();
                            });
                        }
                    };
                    if (document.readyState === 'loading') {
                        document.addEventListener('DOMContentLoaded', onReady, { once: true });
                    } else {
                        onReady();
                    }
                }
            }
        } catch (e) {}
    })();

    window.addEventListener('pageshow', function (event) {
        if (event.persisted) {
            cleanupOverlay();
            const targets = collectSlideTargets();
            targets.forEach(function (el) {
                el.style.transition = '';
                el.style.transform = '';
                el.style.opacity = '';
                el.style.willChange = '';
            });
        }
    });

    window.bkTransitionTo = bkTransitionTo;
    window.bkTransitionLink = bkTransitionLink;
    window.bkSlideTo = bkSlideTo;
    window.bkSlideToProduct = bkSlideTo;
    window.bkNotifyDetailReady = bkNotifyDetailReady;
})();
