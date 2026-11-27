/* =====================================================================
   임장왕 (salzip.kr) — 관리자 스크립트 (파일 업로드 · 미리보기)
   ===================================================================== */
(function () {
    'use strict';

    var cfg = window.IW_UPLOAD;
    if (!cfg) { return; }

    var zone = document.getElementById('upload-zone');
    var input = document.getElementById('file-input');
    var list = document.getElementById('upload-list');
    var status = document.getElementById('upload-status');

    if (!zone || !input || !list) { return; }

    function setStatus(msg, isError) {
        if (!status) { return; }
        status.textContent = msg || '';
        status.style.color = isError ? '#b91c1c' : '';
    }

    function humanSize(n) {
        if (n < 1024) { return n + ' B'; }
        if (n < 1048576) { return Math.round(n / 1024) + ' KB'; }
        return (n / 1048576).toFixed(1) + ' MB';
    }

    function addItem(data) {
        var li = document.createElement('li');
        li.className = 'upload-item';
        li.setAttribute('data-file-id', data.fileId);

        var preview = document.createElement('div');
        preview.className = 'preview';
        if (data.isImage) {
            var img = document.createElement('img');
            img.src = data.url;
            img.alt = data.originalName;
            preview.appendChild(img);
        } else {
            var span = document.createElement('span');
            span.className = 'doc';
            var dot = String(data.originalName).lastIndexOf('.');
            span.textContent = dot >= 0 ? String(data.originalName).slice(dot + 1).toUpperCase() : 'FILE';
            preview.appendChild(span);
        }

        var meta = document.createElement('div');
        meta.className = 'meta';
        meta.title = data.originalName;
        meta.textContent = data.originalName + ' · ' + (data.sizeText || humanSize(data.size));

        var hidden = document.createElement('input');
        hidden.type = 'hidden';
        hidden.name = 'fileIds';
        hidden.value = data.fileId;

        var del = document.createElement('button');
        del.type = 'button';
        del.className = 'del';
        del.setAttribute('aria-label', '삭제');
        del.title = '삭제';
        del.innerHTML = '&#10005;';
        del.addEventListener('click', function () {
            del.disabled = true;
            fetch(cfg.deleteEndpoint, {
                method: 'POST',
                headers: { 'Content-Type': 'application/x-www-form-urlencoded', 'X-CSRF-Token': cfg.csrf },
                body: 'fileId=' + encodeURIComponent(data.fileId) + '&contentId=0&_csrf=' + encodeURIComponent(cfg.csrf),
                credentials: 'same-origin'
            }).then(function () {
                li.remove();
                setStatus('파일이 삭제되었습니다.');
            }).catch(function () {
                del.disabled = false;
                setStatus('삭제에 실패했습니다.', true);
            });
        });

        li.appendChild(preview);
        li.appendChild(meta);
        li.appendChild(hidden);
        li.appendChild(del);
        list.appendChild(li);
    }

    function upload(files) {
        if (!files || !files.length) { return; }
        var form = new FormData();
        for (var i = 0; i < files.length; i++) {
            form.append('files', files[i]);
        }
        setStatus('업로드 중… (' + files.length + '개)');

        fetch(cfg.endpoint, {
            method: 'POST',
            headers: { 'X-CSRF-Token': cfg.csrf },
            body: form,
            credentials: 'same-origin'
        }).then(function (res) {
            return res.json().then(function (body) { return { ok: res.ok, body: body }; });
        }).then(function (r) {
            if (!r.ok) {
                setStatus((r.body && r.body.error) || '업로드에 실패했습니다.', true);
                return;
            }
            if (!r.body || !r.body.length) {
                setStatus('업로드된 파일이 없습니다.', true);
                return;
            }
            r.body.forEach(addItem);
            setStatus(r.body.length + '개 파일이 업로드되었습니다. 저장을 눌러 연결하세요.');
        }).catch(function () {
            setStatus('네트워크 오류로 업로드에 실패했습니다.', true);
        });
    }

    zone.addEventListener('click', function () { input.click(); });
    zone.addEventListener('keydown', function (e) {
        if (e.key === 'Enter' || e.key === ' ') { e.preventDefault(); input.click(); }
    });
    input.addEventListener('change', function () {
        upload(input.files);
        input.value = '';
    });

    ['dragenter', 'dragover'].forEach(function (ev) {
        zone.addEventListener(ev, function (e) {
            e.preventDefault();
            zone.classList.add('is-drag');
        });
    });
    ['dragleave', 'drop'].forEach(function (ev) {
        zone.addEventListener(ev, function (e) {
            e.preventDefault();
            zone.classList.remove('is-drag');
        });
    });
    zone.addEventListener('drop', function (e) {
        if (e.dataTransfer && e.dataTransfer.files) {
            upload(e.dataTransfer.files);
        }
    });

    // 폼 제출 시 저장 여부 확인
    var form = document.getElementById('content-form');
    if (form) {
        form.addEventListener('submit', function () {
            var btn = form.querySelector('button[type="submit"]');
            if (btn) {
                btn.disabled = true;
                btn.textContent = '저장 중…';
            }
        });
    }
})();
