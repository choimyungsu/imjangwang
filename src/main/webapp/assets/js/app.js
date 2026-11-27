/* =====================================================================
   임장왕 (salzip.kr) — 공개 화면 스크립트
   ===================================================================== */
(function () {
    'use strict';

    // 모바일 메뉴 토글
    var toggle = document.getElementById('menu-toggle');
    var nav = document.getElementById('main-nav');
    if (toggle && nav) {
        toggle.addEventListener('click', function () {
            var open = nav.classList.toggle('is-open');
            toggle.setAttribute('aria-expanded', open ? 'true' : 'false');
            toggle.textContent = open ? '닫기' : '메뉴';
        });
    }

    // 이미지 로딩 실패 → 유튜브 썸네일 폴백 또는 숨김
    document.querySelectorAll('img[data-fallback]').forEach(function (img) {
        img.addEventListener('error', function () {
            var fb = img.getAttribute('data-fallback');
            if (fb && !img.dataset.tried) {
                img.dataset.tried = '1';
                img.src = fb;
            } else {
                img.style.visibility = 'hidden';
            }
        }, { once: false });
    });

    // 유튜브 카드 클릭 시 상세로 이동 (iframe 지연 로딩)
    document.querySelectorAll('[data-lazy-embed]').forEach(function (box) {
        var id = box.getAttribute('data-lazy-embed');
        if (!id) { return; }
        var btn = box.querySelector('.js-play');
        if (!btn) { return; }
        btn.addEventListener('click', function (e) {
            e.preventDefault();
            var iframe = document.createElement('iframe');
            iframe.src = 'https://www.youtube-nocookie.com/embed/' + encodeURIComponent(id) + '?autoplay=1&rel=0';
            iframe.setAttribute('title', '유튜브 영상');
            iframe.setAttribute('allow', 'accelerometer; autoplay; clipboard-write; encrypted-media; gyroscope; picture-in-picture');
            iframe.setAttribute('allowfullscreen', 'allowfullscreen');
            iframe.setAttribute('loading', 'lazy');
            box.innerHTML = '';
            box.appendChild(iframe);
        });
    });

    // 검색어 하이라이트 유틸 (서버에서 처리하지만 클라이언트 보조)
    window.IW = {
        escapeHtml: function (s) {
            return String(s).replace(/[&<>"']/g, function (c) {
                return { '&': '&amp;', '<': '&lt;', '>': '&gt;', '"': '&quot;', "'": '&#39;' }[c];
            });
        }
    };
})();
