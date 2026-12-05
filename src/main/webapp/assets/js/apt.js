/* =====================================================================
   임장왕 (salzip.kr) — 아파트 시세 차트 (외부 라이브러리 없이 canvas 렌더링)
   ===================================================================== */
(function () {
    'use strict';

    var node = document.getElementById('apt-chart-data');
    if (!node) { return; }

    var data;
    try {
        data = JSON.parse(node.textContent || node.innerText || '{}');
    } catch (e) {
        return;
    }
    if (!data || !data.labels || !data.labels.length) { return; }

    var CSS = {
        ink: '#16181c',
        soft: '#2f3540',
        muted: '#6b7280',
        line: '#e3e5e9',
        accent: '#b3121b',
        blue: '#1d4ed8',
        grid: '#eef0f2'
    };

    var FONT = '12px Pretendard, "Malgun Gothic", system-ui, -apple-system, sans-serif';

    function isNum(v) {
        return typeof v === 'number' && isFinite(v);
    }

    /** 캔버스를 CSS 픽셀 크기 * DPR 로 준비하고 ctx 를 돌려줍니다. */
    function prepare(canvas) {
        var dpr = window.devicePixelRatio || 1;
        var cssW = canvas.clientWidth || canvas.parentNode.clientWidth || 640;
        var cssH = parseInt(canvas.getAttribute('data-h'), 10) || 280;
        canvas.width = Math.round(cssW * dpr);
        canvas.height = Math.round(cssH * dpr);
        canvas.style.height = cssH + 'px';
        var ctx = canvas.getContext('2d');
        ctx.setTransform(dpr, 0, 0, dpr, 0, 0);
        ctx.clearRect(0, 0, cssW, cssH);
        ctx.font = FONT;
        return { ctx: ctx, w: cssW, h: cssH };
    }

    /** "2026-03" → "26.3" */
    function shortLabel(ym) {
        var m = /^(\d{4})-(\d{2})$/.exec(ym || '');
        if (!m) { return ym || ''; }
        return m[1].slice(2) + '.' + parseInt(m[2], 10);
    }

    /** 값 배열에서 min/max 를 여유 있게 잡습니다. */
    function bounds(values) {
        var min = Infinity, max = -Infinity;
        for (var i = 0; i < values.length; i++) {
            if (isNum(values[i])) {
                if (values[i] < min) { min = values[i]; }
                if (values[i] > max) { max = values[i]; }
            }
        }
        if (min === Infinity) { min = 0; max = 1; }
        if (min === max) { min = min * 0.9; max = max * 1.1; if (min === max) { max = min + 1; } }
        var pad = (max - min) * 0.18;
        return { min: Math.max(0, min - pad), max: max + pad };
    }

    function drawLineChart(canvas) {
        var c = prepare(canvas);
        var ctx = c.ctx, w = c.w, h = c.h;
        var padL = 46, padR = 14, padT = 16, padB = 26;
        var plotW = w - padL - padR;
        var plotH = h - padT - padB;

        var labels = data.labels;
        var trade = data.trade || [];
        var jeonse = data.jeonse || [];
        var all = trade.concat(jeonse);
        var b = bounds(all);

        // 가로 그리드 + y축 라벨 (억)
        ctx.strokeStyle = CSS.grid;
        ctx.fillStyle = CSS.muted;
        ctx.lineWidth = 1;
        ctx.textAlign = 'right';
        ctx.textBaseline = 'middle';
        var steps = 4;
        for (var g = 0; g <= steps; g++) {
            var yv = b.min + (b.max - b.min) * (g / steps);
            var y = padT + plotH - (plotH * (g / steps));
            ctx.beginPath();
            ctx.moveTo(padL, Math.round(y) + 0.5);
            ctx.lineTo(w - padR, Math.round(y) + 0.5);
            ctx.stroke();
            ctx.fillText(yv.toFixed(1), padL - 8, y);
        }

        // x축 라벨 (6개월 간격)
        ctx.textAlign = 'center';
        ctx.textBaseline = 'top';
        var n = labels.length;
        var stepX = n > 1 ? plotW / (n - 1) : 0;
        var xEvery = Math.max(1, Math.ceil(n / 8));
        for (var i = 0; i < n; i++) {
            if (i % xEvery !== 0 && i !== n - 1) { continue; }
            var x = padL + stepX * i;
            ctx.fillText(shortLabel(labels[i]), x, padT + plotH + 8);
        }

        function xy(i, v) {
            var x = padL + stepX * i;
            var y = padT + plotH - plotH * ((v - b.min) / (b.max - b.min));
            return { x: x, y: y };
        }

        // 선 + 영역
        function series(values, color, fill) {
            var pts = [];
            for (var i = 0; i < values.length; i++) {
                if (isNum(values[i])) {
                    pts.push({ i: i, p: xy(i, values[i]) });
                }
            }
            if (!pts.length) { return; }

            if (fill) {
                var grad = ctx.createLinearGradient(0, padT, 0, padT + plotH);
                grad.addColorStop(0, fill);
                grad.addColorStop(1, 'rgba(255,255,255,0)');
                ctx.beginPath();
                ctx.moveTo(pts[0].p.x, padT + plotH);
                for (var k = 0; k < pts.length; k++) {
                    ctx.lineTo(pts[k].p.x, pts[k].p.y);
                }
                ctx.lineTo(pts[pts.length - 1].p.x, padT + plotH);
                ctx.closePath();
                ctx.fillStyle = grad;
                ctx.fill();
            }

            ctx.beginPath();
            ctx.strokeStyle = color;
            ctx.lineWidth = 2.2;
            ctx.lineJoin = 'round';
            ctx.lineCap = 'round';
            for (var j = 0; j < pts.length; j++) {
                if (j === 0) { ctx.moveTo(pts[j].p.x, pts[j].p.y); }
                else { ctx.lineTo(pts[j].p.x, pts[j].p.y); }
            }
            ctx.stroke();

            // 마지막 점 강조
            var last = pts[pts.length - 1].p;
            ctx.beginPath();
            ctx.fillStyle = '#fff';
            ctx.arc(last.x, last.y, 3.6, 0, Math.PI * 2);
            ctx.fill();
            ctx.strokeStyle = color;
            ctx.lineWidth = 2;
            ctx.stroke();
        }

        series(jeonse, CSS.blue, 'rgba(29,78,216,0.10)');
        series(trade, CSS.accent, 'rgba(179,18,27,0.10)');
    }

    function drawBarChart(canvas) {
        var c = prepare(canvas);
        var ctx = c.ctx, w = c.w, h = c.h;
        var padL = 46, padR = 14, padT = 10, padB = 22;
        var plotW = w - padL - padR;
        var plotH = h - padT - padB;

        var counts = data.counts || [];
        var maxC = 0;
        for (var i = 0; i < counts.length; i++) {
            if (isNum(counts[i]) && counts[i] > maxC) { maxC = counts[i]; }
        }
        if (maxC <= 0) { maxC = 1; }

        ctx.strokeStyle = CSS.grid;
        ctx.fillStyle = CSS.muted;
        ctx.lineWidth = 1;
        ctx.textAlign = 'right';
        ctx.textBaseline = 'middle';
        ctx.beginPath();
        ctx.moveTo(padL, padT + 0.5);
        ctx.lineTo(w - padR, padT + 0.5);
        ctx.stroke();
        ctx.fillText(String(maxC), padL - 8, padT);
        ctx.beginPath();
        ctx.moveTo(padL, padT + plotH + 0.5);
        ctx.lineTo(w - padR, padT + plotH + 0.5);
        ctx.stroke();
        ctx.fillText('0', padL - 8, padT + plotH);

        var n = counts.length;
        var slot = plotW / n;
        var barW = Math.max(2, Math.min(16, slot * 0.6));

        for (var j = 0; j < n; j++) {
            var v = isNum(counts[j]) ? counts[j] : 0;
            var bh = plotH * (v / maxC);
            var x = padL + slot * j + (slot - barW) / 2;
            ctx.fillStyle = v > 0 ? 'rgba(179,18,27,0.55)' : CSS.line;
            ctx.fillRect(x, padT + plotH - Math.max(bh, v > 0 ? 1.5 : 0), barW, Math.max(bh, v > 0 ? 1.5 : 0));
        }

        // x축 라벨
        ctx.textAlign = 'center';
        ctx.textBaseline = 'top';
        var every = Math.max(1, Math.ceil(n / 8));
        for (var k = 0; k < n; k++) {
            if (k % every !== 0 && k !== n - 1) { continue; }
            ctx.fillText(shortLabel(data.labels[k]), padL + slot * k + slot / 2, padT + plotH + 6);
        }
    }

    var trend = document.getElementById('chart-trend');
    var volume = document.getElementById('chart-volume');

    function render() {
        if (trend) { drawLineChart(trend); }
        if (volume) { drawBarChart(volume); }
    }

    render();

    // 반응형: 리사이즈 시 다시 그립니다(디바운스).
    var timer = null;
    var lastW = window.innerWidth;
    window.addEventListener('resize', function () {
        if (Math.abs(window.innerWidth - lastW) < 8) { return; }
        lastW = window.innerWidth;
        if (timer) { window.clearTimeout(timer); }
        timer = window.setTimeout(render, 150);
    });
})();
