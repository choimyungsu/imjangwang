/* =====================================================================
   임장왕 — 자료 폴더 트리 (jsTree)

   · 좌측 폴더 트리를 jsTree (jquery + jstree) 로 렌더합니다.
   · 공개 모드 : 노드를 선택하면 오른쪽에 그 폴더(하위 포함)의
                 HTML 자료 목록을 /api/docs/list 로 받아 표시합니다.
   · 관리자 모드: 노드를 선택하면 오른쪽 자료 표를 필터링하고
                 툴바(추가·수정·삭제·펼침·접힘)를 활성화합니다.
   · 자료 본문 iframe (/archive/frame) 높이 자동 맞춤도 담당합니다.
   ===================================================================== */
(function () {
    'use strict';

    /* ---------- 유틸 ---------- */
    function readJson(id) {
        var el = document.getElementById(id);
        if (!el) { return null; }
        try {
            return JSON.parse(el.textContent || el.innerText || '[]');
        } catch (e) {
            return null;
        }
    }

    function getJson(url, cb) {
        var xhr = new XMLHttpRequest();
        xhr.open('GET', url, true);
        xhr.setRequestHeader('Accept', 'application/json');
        xhr.onreadystatechange = function () {
            if (xhr.readyState !== 4) { return; }
            if (xhr.status >= 200 && xhr.status < 300) {
                try {
                    cb(JSON.parse(xhr.responseText));
                    return;
                } catch (e) { /* fallthrough */ }
            }
            cb(null);
        };
        try {
            xhr.send();
        } catch (e) {
            cb(null);
        }
    }

    function newNode(tag, cls) {
        var n = document.createElement(tag);
        if (cls) { n.className = cls; }
        return n;
    }

    function flagBadge(label) {
        var f = newNode('span', 'flag on');
        f.textContent = label;
        return f;
    }

    function emptyState(title, text) {
        var box = newNode('div', 'empty-state');
        var strong = newNode('strong');
        strong.textContent = title;
        box.appendChild(strong);
        var p = newNode('p');
        p.textContent = text;
        box.appendChild(p);
        return box;
    }

    /* ---------- 공개 화면: 오른쪽 자료 목록 렌더 ---------- */
    function renderPublicList(data) {
        var body = document.getElementById('docsListBody');
        if (!body) { return; }

        var title = document.getElementById('docsListTitle');
        var count = document.getElementById('docsListCount');
        var desc = document.getElementById('docsListDesc');

        var name = data && data.folderName ? data.folderName : '전체 자료';
        if (title) { title.textContent = name; }
        if (count) { count.textContent = (data ? data.total : 0) + '건'; }
        if (desc) {
            var d = data && data.folderDesc ? data.folderDesc : '';
            desc.textContent = d;
            desc.hidden = !d;
        }

        body.innerHTML = '';
        var docs = data && data.docs ? data.docs : [];
        if (!docs.length) {
            body.appendChild(emptyState('표시할 자료가 없습니다',
                '관리자가 자료를 올리면 이곳에 표시됩니다.'));
            return;
        }

        var ul = newNode('ul', 'doc-list');
        docs.forEach(function (d) {
            var li = newNode('li', 'doc-list-item');
            li.setAttribute('data-doc-id', String(d.docId));

            var a = newNode('a');
            a.href = '/archive?doc=' + encodeURIComponent(d.docId);
            a.setAttribute('data-doc-link', String(d.docId));
            if (d.featured) { a.appendChild(flagBadge('헤드라인')); }
            if (d.notice) { a.appendChild(flagBadge('공지')); }
            if (d.main) { a.appendChild(flagBadge('메인')); }
            var span = newNode('span', 'doc-list-title');
            span.textContent = d.title || '(제목 없음)';
            a.appendChild(span);
            li.appendChild(a);

            if (d.summary) {
                var p = newNode('p', 'doc-list-summary');
                p.textContent = d.summary;
                li.appendChild(p);
            }

            var meta = newNode('div', 'doc-list-meta');
            if (d.folderName) {
                var chip = newNode('span', 'doc-folder-chip');
                chip.textContent = d.folderName;
                meta.appendChild(chip);
            }
            var upd = newNode('span');
            upd.textContent = d.updatedText || '';
            meta.appendChild(upd);
            var view = newNode('span');
            view.textContent = '조회 ' + (d.viewCount || 0);
            meta.appendChild(view);
            li.appendChild(meta);

            ul.appendChild(li);
        });
        body.appendChild(ul);
    }

    /* =================================================================
       초기화
       ================================================================= */
    function boot() {
        var box = document.getElementById('docsJstree');
        var frame = document.getElementById('docFrame');
        if (frame) { autoHeight(frame); }

        if (!box || !window.jQuery || !window.jQuery.jstree) { return; }
        var $ = window.jQuery;

        var mode = box.getAttribute('data-mode') || 'public';
        var listUrl = box.getAttribute('data-list-url') || '/api/docs/list';
        var baseUrl = box.getAttribute('data-base-url') || '/archive';
        var currentFolder = box.getAttribute('data-current-folder') || '0';
        var folderUrl = box.getAttribute('data-folder-url') || '';
        var deleteUrl = box.getAttribute('data-delete-url') || '';
        var csrf = box.getAttribute('data-csrf') || '';
        var emptyText = box.getAttribute('data-empty-text') || '등록된 폴더가 없습니다.';

        var data = readJson('docsTreeData') || [];
        if (!data.length) {
            var wrap = box.parentNode;
            wrap.appendChild(emptyState('폴더가 없습니다', emptyText));
            return;
        }

        var $tree = $(box);
        var inst = null;
        var suppress = true;
        var selectedId = null;

        $tree.jstree({
            core: {
                data: data,
                multiple: false,
                check_callback: false,
                animation: 120,
                /* CSP(script-src 'self') 가 blob 워커를 막으므로 jsTree 워커를 끕니다 */
                worker: false,
                themes: { name: 'default', dots: true, icons: true, ellipsis: false, responsive: false }
            },
            plugins: ['search'],
            search: {
                show_only_matches: true,
                show_only_matches_children: true,
                close_opened_onclear: true,
                search_leaves_only: false
            }
        });

        /* ---------- 검색 ---------- */
        var searchInput = document.querySelector('[data-role="tree-search"]');
        if (searchInput) {
            var timer = null;
            searchInput.addEventListener('input', function () {
                if (timer) { clearTimeout(timer); }
                timer = setTimeout(function () {
                    var v = searchInput.value;
                    if (!inst) { return; }
                    if (v && v.trim()) {
                        inst.search(v.trim());
                    } else {
                        inst.clear_search();
                    }
                }, 160);
            });
        }

        /* ---------- 준비 완료: 현재 폴더(또는 전체) 선택 ---------- */
        $tree.on('ready.jstree', function () {
            inst = $tree.jstree(true);
            var target = (currentFolder && String(currentFolder) !== '0') ? String(currentFolder) : '0';
            if (!inst.get_node(target)) { target = '0'; }
            inst.select_node(target);
            selectedId = target;
            suppress = false;
        });

        /* ---------- 노드 선택 ---------- */
        $tree.on('select_node.jstree', function (e, d) {
            if (suppress) { return; }
            var node = d && d.node ? d.node : null;
            if (!node) { return; }
            selectedId = String(node.id);
            if (mode === 'admin') {
                adminSelect(node);
            } else {
                publicSelect(node);
            }
        });

        /* ===============================================================
           공개 모드 — 오른쪽 영역: 목록 ↔ 본문 전환(읽기 모드)

           · 목록에서 자료를 누르면 목록 패널을 접고 본문이 오른쪽 영역
             전체를 씁니다(3단 → 2단, 글자가 훨씬 커짐).
           · '넓게 보기' 토글은 폴더 트리까지 접어 본문을 화면 전체 폭으로.
           · 목록이 접힌 대신 '이전 / 다음' 버튼으로 폴더 안 자료를 넘깁니다.
           =============================================================== */
        var docUrl = box.getAttribute('data-doc-url') || '/api/docs/doc';
        var split = document.querySelector('.docs-split');
        var layoutEl = document.getElementById('docsLayout');
        var viewer = document.getElementById('docsViewer');
        var viewFrame = document.getElementById('docFrame');
        var focusBtn = document.getElementById('docViewFocus');
        var prevBtn = document.getElementById('docViewPrev');
        var nextBtn = document.getElementById('docViewNext');
        var openedDocId = null;

        function markActive(docId) {
            var items = document.querySelectorAll('#docsListBody .doc-list-item');
            Array.prototype.forEach.call(items, function (li) {
                var on = String(li.getAttribute('data-doc-id')) === String(docId);
                if (on) { li.classList.add('is-active'); } else { li.classList.remove('is-active'); }
            });
        }

        /* 목록에 렌더된 자료 id 순서 (이전/다음 이동용). 목록 패널이 접혀 있어도 DOM 은 살아 있습니다. */
        function listDocIds() {
            var out = [];
            var items = document.querySelectorAll('#docsListBody .doc-list-item');
            Array.prototype.forEach.call(items, function (li) { out.push(li.getAttribute('data-doc-id')); });
            return out;
        }

        function syncNav(docId) {
            var ids = listDocIds();
            var i = ids.indexOf(String(docId));
            var prev = i > 0 ? ids[i - 1] : null;
            var next = (i >= 0 && i < ids.length - 1) ? ids[i + 1] : null;
            if (prevBtn) {
                if (prev) { prevBtn.href = baseUrl + '?doc=' + encodeURIComponent(prev); prevBtn.hidden = false; }
                else { prevBtn.hidden = true; }
            }
            if (nextBtn) {
                if (next) { nextBtn.href = baseUrl + '?doc=' + encodeURIComponent(next); nextBtn.hidden = false; }
                else { nextBtn.hidden = true; }
            }
        }

        function setFocus(on) {
            if (layoutEl) { layoutEl.classList.toggle('is-focus', !!on); }
            if (focusBtn) {
                focusBtn.setAttribute('aria-pressed', on ? 'true' : 'false');
                focusBtn.textContent = on ? '↔ 보통 보기' : '↔ 넓게 보기';
            }
        }

        function showViewer(data) {
            if (!viewer) { return; }
            openedDocId = String(data.docId);
            var chip = document.getElementById('docViewChip');
            var title = document.getElementById('docViewTitle');
            var upd = document.getElementById('docViewUpdated');
            var vc = document.getElementById('docViewCount');
            var snWrap = document.getElementById('docViewSourceNameWrap');
            var sn = document.getElementById('docViewSourceName');
            var srcP = document.getElementById('docViewSource');
            var srcA = document.getElementById('docViewSourceLink');
            var fb = document.getElementById('docViewFallback');
            var ed = document.getElementById('docViewEdit');
            var cl = document.getElementById('docViewClose');
            var back = document.getElementById('docViewBack');

            if (title) { title.textContent = data.title || ''; }
            if (upd) { upd.textContent = data.updatedText || ''; }
            if (vc) { vc.textContent = data.viewCount || 0; }
            if (chip) {
                if (data.folderName) {
                    chip.textContent = data.folderName;
                    chip.href = baseUrl + '?folder=' + encodeURIComponent(data.folderId);
                    chip.hidden = false;
                } else {
                    chip.hidden = true;
                }
            }
            if (snWrap && sn) {
                sn.textContent = data.sourceName || '';
                snWrap.hidden = !data.sourceName;
            }
            if (srcP && srcA) {
                if (data.sourceUrl) { srcA.href = data.sourceUrl; srcA.textContent = data.sourceUrl; srcP.hidden = false; }
                else { srcP.hidden = true; }
            }
            if (fb) { fb.href = baseUrl + '/frame?doc=' + encodeURIComponent(data.docId); }
            if (ed) { ed.href = baseUrl.replace(/\/archive$/, '') + '/admin/docs/edit?docId=' + encodeURIComponent(data.docId); }
            if (cl) { cl.href = baseUrl + (data.folderId ? '?folder=' + encodeURIComponent(data.folderId) : ''); }
            if (back) { back.href = cl ? cl.href : baseUrl; }

            if (viewFrame) {
                viewFrame.title = data.title || '자료 본문';
                viewFrame.src = baseUrl + '/frame?doc=' + encodeURIComponent(data.docId);
            }
            viewer.hidden = false;
            if (split) { split.classList.add('is-open'); }
            markActive(data.docId);
            syncNav(data.docId);
        }

        function openDoc(docId, push) {
            getJson(docUrl + '?id=' + encodeURIComponent(docId), function (data) {
                if (!data || !data.docId) { return; }
                showViewer(data);
                if (push && window.history && window.history.pushState) {
                    window.history.pushState({ doc: String(docId), folder: selectedId },
                        '', baseUrl + '?doc=' + encodeURIComponent(docId));
                }
            });
        }

        function closeViewer() {
            if (!viewer) { return; }
            viewer.hidden = true;
            if (split) { split.classList.remove('is-open'); }
            if (viewFrame) { viewFrame.src = 'about:blank'; }
            openedDocId = null;
            markActive(null);
            setFocus(false);
            if (prevBtn) { prevBtn.hidden = true; }
            if (nextBtn) { nextBtn.hidden = true; }
        }

        if (mode === 'public' && !document.getElementById('docsListBody')) {
            /* 옛 자료 1건 보기 화면(목록 본문 없음) — 아무것도 하지 않음 */
        }

        if (mode === 'public') {
            document.addEventListener('click', function (ev) {
                var a = ev.target && ev.target.closest ? ev.target.closest('[data-doc-link]') : null;
                if (!a) { return; }
                if (ev.metaKey || ev.ctrlKey || ev.shiftKey || ev.altKey || ev.button !== 0) { return; }
                if (!viewer) { return; }
                ev.preventDefault();
                openDoc(a.getAttribute('data-doc-link'), true);
            });

            /* 이전 / 다음 자료 — 목록이 접혀 있어도 폴더 안 자료를 이어서 읽습니다 */
            function navClick(btn) {
                if (!btn) { return; }
                btn.addEventListener('click', function (ev) {
                    var m = /[?&]doc=(\d+)/.exec(btn.getAttribute('href') || '');
                    if (!m) { return; }
                    ev.preventDefault();
                    openDoc(m[1], true);
                });
            }
            navClick(prevBtn);
            navClick(nextBtn);

            /* 넓게 보기 — 폴더 트리까지 접어 본문이 화면 전체 폭을 쓰게 합니다 */
            if (focusBtn) {
                focusBtn.addEventListener('click', function () {
                    var on = !(layoutEl && layoutEl.classList.contains('is-focus'));
                    setFocus(on);
                });
            }

            var closeBtn = document.getElementById('docViewClose');
            if (closeBtn) {
                closeBtn.addEventListener('click', function (ev) {
                    if (!viewer) { return; }
                    ev.preventDefault();
                    closeViewer();
                    if (window.history && window.history.pushState) {
                        window.history.pushState({ folder: selectedId }, '',
                            baseUrl + (String(selectedId) === '0' ? '' : '?folder=' + encodeURIComponent(selectedId)));
                    }
                });
            }
            if (viewer && !viewer.hidden) {
                if (split) { split.classList.add('is-open'); }
                openedDocId = (document.querySelector('#docsListBody .doc-list-item.is-active')
                    || { getAttribute: function () { return null; } }).getAttribute('data-doc-id');
                syncNav(openedDocId);
            }
        }

        function publicSelect(node) {
            var id = String(node.id);
            if (!document.getElementById('docsListBody')) { return; }  /* 자료 1건 보기 화면 */
            if (viewer) { closeViewer(); }
            loadPublicList(id, true);
        }

        function loadPublicList(id, push) {
            var url = listUrl + '?mode=public&folder=' + encodeURIComponent(id);
            getJson(url, function (data) {
                renderPublicList(data);
                var pane = document.getElementById('docsListPane');
                if (pane) { pane.setAttribute('data-folder', id); }
                if (push && window.history && window.history.pushState) {
                    var next = baseUrl + (String(id) === '0' ? '' : '?folder=' + encodeURIComponent(id));
                    window.history.pushState({ folder: id }, '', next);
                }
            });
        }

        if (mode === 'public') {
            window.addEventListener('popstate', function () {
                if (!inst) { return; }
                var dm = /[?&]doc=(\d+)/.exec(window.location.search || '');
                if (dm) {
                    openDoc(dm[1], false);
                    return;
                }
                if (viewer && !viewer.hidden) { closeViewer(); }
                var m = /[?&]folder=(\d+)/.exec(window.location.search || '');
                var id = m ? m[1] : '0';
                if (!inst.get_node(id)) { id = '0'; }
                if (String(selectedId) === String(id)) { return; }
                suppress = true;
                inst.select_node(id);
                suppress = false;
                selectedId = id;
                loadPublicList(id, false);
            });
        }

        /* ===============================================================
           관리자 모드
           =============================================================== */
        var btnAdd = document.querySelector('[data-act="add"]');
        var btnEdit = document.querySelector('[data-act="edit"]');
        var btnDelete = document.querySelector('[data-act="delete"]');
        var btnExpand = document.querySelector('[data-act="expandall"]');
        var btnCollapse = document.querySelector('[data-act="collapseall"]');
        var note = document.getElementById('docsFilterNote');
        var noteLabel = document.getElementById('docsFilterLabel');
        var noteClear = document.getElementById('docsFilterClear');

        function setButtons() {
            var real = selectedId && String(selectedId) !== '0';
            if (btnEdit) { btnEdit.disabled = !real; }
            if (btnDelete) { btnDelete.disabled = !real; }
        }

        function subtreeIds(node) {
            var ids = [String(node.id)];
            var kids = node.children_d || [];
            for (var i = 0; i < kids.length; i++) { ids.push(String(kids[i])); }
            return ids;
        }

        function adminSelect(node) {
            var id = String(node.id);
            var rows = document.querySelectorAll('[data-doc-folder]');
            var ids = id === '0' ? null : subtreeIds(node);
            var shown = 0;
            Array.prototype.forEach.call(rows, function (tr) {
                var f = String(tr.getAttribute('data-doc-folder'));
                var show = !ids || ids.indexOf(f) >= 0;
                tr.style.display = show ? '' : 'none';
                if (show) { shown++; }
            });

            if (note) {
                note.hidden = (id === '0');
                if (noteLabel) {
                    noteLabel.textContent = node.text || '';
                }
            }
            setButtons();

            var empty = document.getElementById('docsFilterEmpty');
            if (empty) { empty.hidden = shown > 0; }
        }

        function selectFolderOfRow() { /* placeholder */ }

        if (btnAdd) {
            btnAdd.addEventListener('click', function () {
                var real = selectedId && String(selectedId) !== '0';
                window.location.href = folderUrl + (real ? '?parentId=' + encodeURIComponent(selectedId) : '');
            });
        }
        if (btnEdit) {
            btnEdit.addEventListener('click', function () {
                if (!selectedId || String(selectedId) === '0') { return; }
                window.location.href = folderUrl + '?id=' + encodeURIComponent(selectedId);
            });
        }
        if (btnDelete) {
            btnDelete.addEventListener('click', function () {
                if (!selectedId || String(selectedId) === '0') { return; }
                if (!window.confirm('이 폴더를 삭제할까요? 하위 폴더도 함께 삭제됩니다. (자료는 보존되지만 폴더에서 빠집니다)')) {
                    return;
                }
                var form = document.createElement('form');
                form.method = 'post';
                form.action = deleteUrl;
                var c = document.createElement('input');
                c.type = 'hidden';
                c.name = '_csrf';
                c.value = csrf;
                form.appendChild(c);
                var idf = document.createElement('input');
                idf.type = 'hidden';
                idf.name = 'folderId';
                idf.value = selectedId;
                form.appendChild(idf);
                document.body.appendChild(form);
                form.submit();
            });
        }
        if (btnExpand) {
            btnExpand.addEventListener('click', function () {
                if (inst) { inst.open_all(); }
            });
        }
        if (btnCollapse) {
            btnCollapse.addEventListener('click', function () {
                if (inst) { inst.close_all(); }
            });
        }
        if (noteClear) {
            noteClear.addEventListener('click', function () {
                if (!inst) { return; }
                suppress = true;
                inst.deselect_all();
                inst.select_node('0');
                suppress = false;
                selectedId = '0';
            });
        }

        /* 관리자 모드 초기 상태: 아무것도 선택되지 않았으면 전체(루트) 선택 */
        if (mode === 'admin') {
            $tree.on('ready.jstree', function () {
                /* 루트를 선택해 두면 자료 표 전체가 그대로 보입니다. */
                if (selectedId && String(selectedId) !== '0') {
                    var n = inst.get_node(selectedId);
                    if (n) { adminSelect(n); return; }
                }
                adminSelect({ id: '0', text: '전체 자료', children_d: [] });
            });
        }
    }

    /* ---------- 자료 본문 iframe 높이 자동 맞춤 (같은 출처) ---------- */
    function autoHeight(frame) {
        if (!frame) { return; }
        function fit() {
            try {
                var d = frame.contentDocument;
                if (!d || !d.body) { return; }
                var h = Math.max(d.body.scrollHeight, d.documentElement.scrollHeight);
                frame.style.height = Math.max(260, h + 8) + 'px';
            } catch (e) { /* cross-origin: 기본 높이 유지 */ }
        }
        frame.addEventListener('load', function () {
            fit();
            setTimeout(fit, 250);
            setTimeout(fit, 900);
        });
        window.addEventListener('resize', fit);
    }

    if (document.readyState === 'loading') {
        document.addEventListener('DOMContentLoaded', boot);
    } else {
        boot();
    }
})();
