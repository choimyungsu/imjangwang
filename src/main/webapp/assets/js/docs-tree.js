/* =====================================================================
   임장왕 — 자료 폴더 트리 컴포넌트 (.iwtree)

   - 평면 데이터(.iwtree-src > li[data-id][data-parent]...)를 읽어 중첩 트리로 렌더
   - 접기/펼치기 · 모두 펼치기/접기 · 검색(하위 포함) · 선택
   - 공개 모드(data-mode="public"): 라벨 클릭 = 해당 폴더로 이동
   - 관리자 모드(data-mode="admin"): 라벨 클릭 = 선택 → 툴바(추가/수정/삭제) 활성화
     + 우측 자료 목록을 선택 폴더(하위 포함)로 필터
   ===================================================================== */
(function () {
    'use strict';

    var FOLDER_SVG =
        '<svg class="iwt-folder" viewBox="0 0 20 16" aria-hidden="true" focusable="false">' +
        '<path d="M1 2.6C1 1.7 1.7 1 2.6 1h4.1c.5 0 1 .3 1.3.7L9.2 3h8.2c.9 0 1.6.7 1.6 1.6v8.8c0 .9-.7 1.6-1.6 1.6H2.6C1.7 15 1 14.3 1 13.4V2.6z" fill="#f2c94c" stroke="#c19a24" stroke-width="1"/>' +
        '<path d="M1 5.4h18v8c0 .9-.7 1.6-1.6 1.6H2.6C1.7 15 1 14.3 1 13.4v-8z" fill="#fbe7a1" stroke="#c19a24" stroke-width="1"/>' +
        '</svg>';

    function init(root) {
        var src = root.querySelector('.iwtree-src');
        var body = root.querySelector('.iwtree-body');
        if (!src || !body) { return; }

        var mode = root.getAttribute('data-mode') || 'public';
        var folderLink = root.getAttribute('data-folder-link') || '';
        var folderUrl = root.getAttribute('data-folder-url') || '';
        var deleteUrl = root.getAttribute('data-delete-url') || '';
        var csrf = root.getAttribute('data-csrf') || '';
        var emptyText = root.getAttribute('data-empty-text') || '폴더가 없습니다.';

        /* ---------- 1) 평면 데이터 읽기 ---------- */
        var nodes = [];
        var byId = {};
        Array.prototype.forEach.call(src.children, function (li) {
            var n = {
                id: li.getAttribute('data-id'),
                parent: li.getAttribute('data-parent') || '0',
                name: li.getAttribute('data-name') || '',
                desc: li.getAttribute('data-desc') || '',
                count: li.getAttribute('data-count') || '0',
                active: li.getAttribute('data-active') !== '0',
                current: li.getAttribute('data-current') === '1',
                children: [],
                el: null,
                toggle: null
            };
            nodes.push(n);
            byId[n.id] = n;
        });

        var roots = [];
        nodes.forEach(function (n) {
            var p = byId[n.parent];
            if (p && p !== n) { p.children.push(n); } else { roots.push(n); }
        });

        /* ---------- 2) 트리 렌더 ---------- */
        function build(n) {
            var li = document.createElement('li');
            li.className = 'iwt-node';
            li.setAttribute('data-id', n.id);

            var row = document.createElement('div');
            row.className = 'iwt-row';

            var tog = document.createElement('button');
            tog.type = 'button';
            tog.className = 'iwt-toggle';
            tog.innerHTML = '<span class="iwt-tri" aria-hidden="true"></span>';
            if (n.children.length) {
                tog.setAttribute('aria-label', n.name + ' 하위 폴더 접기/펼치기');
                tog.setAttribute('aria-expanded', 'true');
            } else {
                tog.className += ' is-leaf';
                tog.disabled = true;
                tog.tabIndex = -1;
                tog.setAttribute('aria-hidden', 'true');
            }
            row.appendChild(tog);

            var ico = document.createElement('span');
            ico.className = 'iwt-icon';
            ico.innerHTML = FOLDER_SVG;
            row.appendChild(ico);

            var label;
            if (mode === 'admin') {
                label = document.createElement('span');
                label.className = 'iwt-label';
                label.tabIndex = 0;
                label.setAttribute('role', 'button');
            } else {
                label = document.createElement('a');
                label.className = 'iwt-label';
                label.href = folderLink + encodeURIComponent(n.id);
            }
            label.textContent = n.name;
            label.title = n.desc ? n.desc : n.name;
            row.appendChild(label);

            if (!n.active) {
                var flag = document.createElement('span');
                flag.className = 'iwt-flag';
                flag.textContent = '숨김';
                row.appendChild(flag);
            }

            var cnt = document.createElement('span');
            cnt.className = 'iwt-count';
            cnt.textContent = n.count;
            cnt.title = '하위 폴더 포함 자료 수';
            row.appendChild(cnt);

            li.appendChild(row);
            n.el = li;
            n.toggle = tog;

            if (n.children.length) {
                var ul = document.createElement('ul');
                ul.className = 'iwt-children';
                n.children.forEach(function (k) { ul.appendChild(build(k)); });
                li.appendChild(ul);
            }
            return li;
        }

        body.innerHTML = '';
        if (!roots.length) {
            var empty = document.createElement('p');
            empty.className = 'iwtree-empty';
            empty.textContent = emptyText;
            body.appendChild(empty);
            return;
        }

        var rootUl = document.createElement('ul');
        rootUl.className = 'iwt-root';
        roots.forEach(function (r) { rootUl.appendChild(build(r)); });
        body.appendChild(rootUl);

        /* 기본은 모두 펼침 */
        nodes.forEach(function (n) {
            if (n.children.length) { n.el.classList.add('is-open'); }
            if (n.current) { n.el.classList.add('is-current'); }
        });

        /* 검색 결과 없음 안내 */
        var noHit = document.createElement('p');
        noHit.className = 'iwtree-empty';
        noHit.textContent = '검색 결과가 없습니다.';
        noHit.hidden = true;
        body.appendChild(noHit);

        /* ---------- 3) 접기/펼치기 ---------- */
        function setOpen(n, open) {
            if (!n.children.length) { return; }
            n.el.classList.toggle('is-open', open);
            n.toggle.setAttribute('aria-expanded', open ? 'true' : 'false');
        }
        function toggleNode(n) {
            setOpen(n, !n.el.classList.contains('is-open'));
        }

        body.addEventListener('click', function (e) {
            var t = e.target;
            var tog = t.closest ? t.closest('.iwt-toggle') : null;
            if (tog) {
                var li = tog.closest('.iwt-node');
                var n = li ? byId[li.getAttribute('data-id')] : null;
                if (n) { toggleNode(n); }
                return;
            }
            if (mode === 'admin') {
                var lbl = t.closest ? t.closest('.iwt-label') : null;
                if (lbl) {
                    var li2 = lbl.closest('.iwt-node');
                    var n2 = li2 ? byId[li2.getAttribute('data-id')] : null;
                    if (n2) { select(n2); }
                }
            }
        });

        body.addEventListener('keydown', function (e) {
            if (e.key !== 'Enter' && e.key !== ' ') { return; }
            var t = e.target;
            if (t.classList && t.classList.contains('iwt-label') && mode === 'admin') {
                e.preventDefault();
                var li = t.closest('.iwt-node');
                var n = li ? byId[li.getAttribute('data-id')] : null;
                if (n) { select(n); }
            }
        });

        /* ---------- 4) 검색 (하위 일치 시 조상 자동 펼침) ---------- */
        var search = root.querySelector('.iwt-search');

        function applyFilter(q) {
            q = (q || '').trim().toLowerCase();
            function walk(n) {
                var self = !q
                    || n.name.toLowerCase().indexOf(q) >= 0
                    || (n.desc || '').toLowerCase().indexOf(q) >= 0;
                var kidHit = false;
                n.children.forEach(function (k) { if (walk(k)) { kidHit = true; } });
                var show = !q || self || kidHit;
                n.el.style.display = show ? '' : 'none';
                if (q) {
                    n.el.classList.toggle('is-hit', self);
                    if (kidHit) { n.el.classList.add('is-open'); }
                } else {
                    n.el.classList.remove('is-hit');
                }
                return show;
            }
            var any = false;
            roots.forEach(function (r) { if (walk(r)) { any = true; } });
            noHit.hidden = !q || any;
        }

        if (search) {
            search.addEventListener('input', function () { applyFilter(search.value); });
        }

        /* ---------- 5) 모두 펼치기 / 모두 접기 ---------- */
        var btnExpand = root.querySelector('[data-act="expandall"]');
        var btnCollapse = root.querySelector('[data-act="collapseall"]');
        if (btnExpand) {
            btnExpand.addEventListener('click', function () {
                nodes.forEach(function (n) { setOpen(n, true); });
            });
        }
        if (btnCollapse) {
            btnCollapse.addEventListener('click', function () {
                nodes.forEach(function (n) { setOpen(n, false); });
            });
        }

        /* ---------- 6) 관리자: 선택 + 툴바 + 자료 목록 필터 ---------- */
        if (mode !== 'admin') { return; }

        var selected = null;
        var btnAdd = root.querySelector('[data-act="add"]');
        var btnEdit = root.querySelector('[data-act="edit"]');
        var btnDelete = root.querySelector('[data-act="delete"]');
        var note = document.getElementById('docsFilterNote');
        var noteLabel = document.getElementById('docsFilterLabel');
        var noteClear = document.getElementById('docsFilterClear');

        function subtreeIds(n) {
            var out = [n.id];
            n.children.forEach(function (k) { out = out.concat(subtreeIds(k)); });
            return out;
        }

        function filterDocs(n) {
            var rows = document.querySelectorAll('[data-doc-folder]');
            var ids = n ? subtreeIds(n) : null;
            Array.prototype.forEach.call(rows, function (tr) {
                var f = tr.getAttribute('data-doc-folder');
                var show = !ids || ids.indexOf(f) >= 0;
                tr.style.display = show ? '' : 'none';
            });
            if (note) {
                note.hidden = !n;
                if (noteLabel && n) { noteLabel.textContent = n.name; }
            }
        }

        function select(n) {
            if (selected && selected.el) { selected.el.classList.remove('is-selected'); }
            selected = n;
            if (n && n.el) {
                n.el.classList.add('is-selected');
                n.el.scrollIntoView({ block: 'nearest' });
            }
            if (btnEdit) { btnEdit.disabled = !n; }
            if (btnDelete) { btnDelete.disabled = !n; }
            filterDocs(n);
        }

        if (btnAdd) {
            btnAdd.addEventListener('click', function () {
                location.href = folderUrl + (selected ? '?parentId=' + encodeURIComponent(selected.id) : '');
            });
        }
        if (btnEdit) {
            btnEdit.addEventListener('click', function () {
                if (selected) { location.href = folderUrl + '?id=' + encodeURIComponent(selected.id); }
            });
        }
        if (btnDelete) {
            btnDelete.addEventListener('click', function () {
                if (!selected) { return; }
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
                var id = document.createElement('input');
                id.type = 'hidden';
                id.name = 'folderId';
                id.value = selected.id;
                form.appendChild(id);
                document.body.appendChild(form);
                form.submit();
            });
        }
        if (noteClear) {
            noteClear.addEventListener('click', function () {
                if (selected && selected.el) { selected.el.classList.remove('is-selected'); }
                selected = null;
                if (btnEdit) { btnEdit.disabled = true; }
                if (btnDelete) { btnDelete.disabled = true; }
                filterDocs(null);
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

    function boot() {
        var all = document.querySelectorAll('.iwtree');
        Array.prototype.forEach.call(all, init);

        var frame = document.getElementById('docFrame');
        if (frame) { autoHeight(frame); }
    }

    if (document.readyState === 'loading') {
        document.addEventListener('DOMContentLoaded', boot);
    } else {
        boot();
    }
})();
