<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<%@ taglib prefix="fn" uri="http://java.sun.com/jsp/jstl/functions" %>
<c:set var="ctx" value="${pageContext.request.contextPath}" />
<%@ include file="/WEB-INF/views/admin/layout-head.jsp" %>

<form method="post" action="<c:out value='${ctx}'/>/admin/docs/save" id="doc-form">
<input type="hidden" name="_csrf" value="<c:out value='${csrfToken}'/>">
<input type="hidden" name="docId" value="${doc.docId}">

<c:if test="${not empty formError}">
  <div class="flash flash-err"><c:out value="${formError}"/></div>
</c:if>

<div style="display:grid;grid-template-columns:minmax(0,1.7fr) minmax(0,1fr);gap:20px" class="editor-grid">

  <%-- ============ 좌측: HTML 본문 (업로드 / 편집) ============ --%>
  <div>
    <section class="panel">
      <div class="panel-head">
        <h2>자료 HTML</h2>
        <span style="font-size:12px;color:var(--muted)">${isEdit ? '편집 중' : '신규 등록'}</span>
      </div>
      <div class="panel-body">

        <%-- HTML 파일 업로드 (파일을 읽어 편집 영역에 채웁니다) --%>
        <div class="upload-zone" id="html-drop" tabindex="0" role="button" aria-label="HTML 파일 업로드">
          <strong>HTML 파일을 끌어다 놓거나 클릭하세요</strong>
          <small>.html / .htm 파일을 올리면 아래 편집 영역에 불러옵니다 &middot; 올린 뒤 자유롭게 수정할 수 있습니다</small>
          <input type="file" id="html-file" accept=".html,.htm,text/html" hidden>
        </div>
        <div id="html-status" style="font-size:12.5px;color:var(--muted);margin-top:8px"></div>

        <div class="form-row" style="margin-top:14px">
          <label class="lbl" for="htmlBody">HTML 소스 (직접 입력·수정 가능)</label>
          <textarea class="textarea is-code" id="htmlBody" name="htmlBody" spellcheck="false"
                    placeholder="<!doctype html>&#10;<html>&#10;<body>&#10;  <h1>제목</h1>&#10;  <p>내용…</p>&#10;</body>&#10;</html>"><c:out value="${doc.htmlBody}"/></textarea>
          <div class="help">script · iframe · on* 속성은 저장 시 자동 제거됩니다. 문서의 <code>&lt;style&gt;</code> · <code>class</code> · 색상/타이포그래피는 그대로 유지됩니다.</div>
        </div>

        <div class="btn-row" style="margin-bottom:6px">
          <button type="button" class="btn btn-sm" id="btn-preview">미리보기 갱신</button>
          <span class="check-row" style="margin-left:4px;font-size:12.5px">
            <label><input type="checkbox" id="visual-edit"> 비주얼 편집 (미리보기에서 직접 수정)</label>
          </span>
        </div>
        <div class="doc-preview-wrap">
          <div id="doc-preview" class="doc-preview"></div>
          <p class="doc-preview-note" id="doc-preview-note">미리보기 — 문서에 포함된 &lt;style&gt; 까지 반영됩니다. script·on* 속성만 제거됩니다.</p>
        </div>
      </div>
    </section>
  </div>

  <%-- ============ 우측: 기본 정보 ============ --%>
  <div>
    <section class="panel">
      <div class="panel-head"><h2>기본 정보</h2></div>
      <div class="panel-body">
        <div class="form-row">
          <label class="lbl" for="title">제목 <span class="req">*</span></label>
          <input class="input" type="text" id="title" name="title" required maxlength="300"
                 value="<c:out value='${doc.title}'/>" placeholder="예) 2026년 도시계획 지침 요약">
        </div>
        <div class="form-row">
          <label class="lbl" for="summary">요약 (목록에 노출)</label>
          <textarea class="textarea" id="summary" name="summary" maxlength="500" style="min-height:74px"
                    placeholder="한두 문장으로 핵심을 정리하세요."><c:out value="${doc.summary}"/></textarea>
        </div>
        <div class="form-row">
          <label class="lbl" for="folderId">자료 폴더</label>
          <select class="select" id="folderId" name="folderId">
            <option value="0">— 폴더 없음 —</option>
            <c:forEach var="f" items="${flatFolders}">
              <option value="${f.folderId}" ${doc.folderId eq f.folderId ? 'selected' : ''}>
                <c:forEach var="i" begin="1" end="${f.depth - 1}">　</c:forEach><c:out value="${f.folderName}"/>
              </option>
            </c:forEach>
          </select>
          <div class="help">왼쪽 트리에서 폴더를 넣으면 <a href="<c:out value='${ctx}'/>/admin/docs/folder">폴더 추가</a>로 만들 수 있습니다.</div>
        </div>
        <div class="form-row">
          <label class="lbl" for="status">상태</label>
          <select class="select" id="status" name="status">
            <option value="PUBLISHED" ${doc.status eq 'PUBLISHED' ? 'selected' : ''}>공개</option>
            <option value="DRAFT" ${doc.status eq 'DRAFT' ? 'selected' : ''}>임시저장 (미노출)</option>
            <option value="PRIVATE" ${doc.status eq 'PRIVATE' ? 'selected' : ''}>비공개</option>
          </select>
        </div>
        <div class="form-row">
          <label class="lbl">노출 옵션</label>
          <div class="check-row">
            <label><input type="checkbox" name="isMain" value="1" ${doc.main ? 'checked' : ''}> 메인 노출</label>
            <label><input type="checkbox" name="isFeatured" value="1" ${doc.featured ? 'checked' : ''}> 헤드라인</label>
            <label><input type="checkbox" name="isNotice" value="1" ${doc.notice ? 'checked' : ''}> 공지</label>
          </div>
          <div class="help">공개(PUBLISHED) 상태인 자료만 메인 화면에 노출됩니다. 공지·헤드라인은 메인 '자료' 영역의 상단에 우선 표시됩니다.</div>
        </div>
        <div class="form-row">
          <label class="lbl" for="sourceName">출처</label>
          <input class="input" type="text" id="sourceName" name="sourceName" maxlength="150"
                 value="<c:out value='${doc.sourceName}'/>" placeholder="예) 인천광역시 도시계획과">
        </div>
        <div class="form-row">
          <label class="lbl" for="sourceUrl">출처 URL</label>
          <input class="input" type="url" id="sourceUrl" name="sourceUrl" maxlength="1000"
                 value="<c:out value='${doc.sourceUrl}'/>" placeholder="https://...">
        </div>
        <div class="form-row">
          <label class="lbl" for="sortOrder">정렬 순서</label>
          <input class="input" type="number" id="sortOrder" name="sortOrder" min="0" max="9999"
                 value="${doc.sortOrder}">
          <div class="help">숫자가 작을수록 먼저 표시됩니다.</div>
        </div>
      </div>
    </section>

    <div class="btn-row">
      <button class="btn btn-primary" type="submit"><c:out value="${isEdit ? '저장' : '등록'}"/></button>
      <a class="btn" href="<c:out value='${ctx}'/>/admin/docs">목록</a>
      <c:if test="${isEdit and doc.published}">
        <a class="btn" href="<c:out value='${ctx}'/>/archive?doc=${doc.docId}" target="_blank" rel="noopener">공개 화면 &#8599;</a>
      </c:if>
    </div>
  </div>
</div>
</form>

<script>
(function () {
    'use strict';

    var textarea = document.getElementById('htmlBody');
    var preview = document.getElementById('doc-preview');
    var statusEl = document.getElementById('html-status');
    var drop = document.getElementById('html-drop');
    var fileInput = document.getElementById('html-file');
    var visual = document.getElementById('visual-edit');
    var note = document.getElementById('doc-preview-note');

    if (!textarea || !preview) { return; }

    /* ---------- 미리보기: Shadow DOM 으로 스코프 격리 + 살균 ---------- */
    var shadow = preview.attachShadow ? preview.attachShadow({ mode: 'open' }) : null;

    var ALLOWED_URL = /^(https?:|mailto:|tel:|#|\/|\.\/|\.\.\/|data:image\/)/i;

    var BASE_CSS =
        '#doc-preview-root{margin:0;font-family:system-ui,-apple-system,"Malgun Gothic",sans-serif;' +
        'font-size:15px;line-height:1.75;color:#1f2430;word-break:keep-all;overflow-wrap:break-word;padding:4px}' +
        '#doc-preview-root img{max-width:100%;height:auto}' +
        '#doc-preview-root table{width:100%;border-collapse:collapse;margin:14px 0;font-size:14px}' +
        '#doc-preview-root th,#doc-preview-root td{border:1px solid #d9dce1;padding:8px 10px;text-align:left}' +
        '#doc-preview-root th{background:#f5f5f3}';

    /* 문서에 들어 있던 <style> 을 모아 미리보기 스코프(#doc-preview-root)에 맞게 변환 */
    function collectCss(doc) {
        var out = [];
        doc.querySelectorAll('style').forEach(function (st) {
            var css = String(st.textContent || '');
            /* 문서형 CSS 의 html/body/:root 선택자를 미리보기 루트로 치환 */
            css = css.replace(/(^|[^\w.#-])(html|body|:root)(?=[\s,{:.#\[])/gi, '$1#doc-preview-root');
            out.push(css);
        });
        return out.join('\n');
    }

    /* 저장 시 서버(HtmlSanitizer.cleanDoc)와 같은 수준으로 위험 요소/속성만 제거.
       style·class·id·인라인 style 은 문서 디자인 유지를 위해 남긴다. */
    function sanitize(html) {
        var doc = new DOMParser().parseFromString(html || '', 'text/html');
        doc.querySelectorAll('script, iframe, object, embed, link, meta, base, form').forEach(function (el) {
            el.remove();
        });
        doc.querySelectorAll('*').forEach(function (el) {
            Array.prototype.slice.call(el.attributes).forEach(function (attr) {
                var name = attr.name.toLowerCase();
                var value = String(attr.value || '').trim();
                if (name.indexOf('on') === 0) {
                    el.removeAttribute(attr.name);
                    return;
                }
                if (name === 'href' || name === 'src' || name === 'xlink:href') {
                    if (value && !ALLOWED_URL.test(value)) {
                        el.removeAttribute(attr.name);
                    }
                }
            });
        });
        return doc;
    }

    function paintPreview() {
        var doc = sanitize(textarea.value);
        var docCss = collectCss(doc);
        var body = doc.body;
        var clean = body ? body.innerHTML : '';
        if (shadow) {
            shadow.innerHTML = '<style>' + BASE_CSS + '\n' + docCss + '</style>' +
                '<div id="doc-preview-root">' + clean + '</div>';
            var root = shadow.getElementById('doc-preview-root');
            if (root) {
                root.contentEditable = visual && visual.checked ? 'true' : 'false';
                if (root.contentEditable === 'true') {
                    root.addEventListener('input', pushBack, false);
                }
            }
        } else {
            preview.innerHTML = clean;
        }
    }

    var pushing = false;
    function pushBack() {
        if (pushing) { return; }
        pushing = true;
        try {
            var root = shadow && shadow.getElementById('doc-preview-root');
            if (!root) { return; }
            var html = root.innerHTML;
            var src = textarea.value || '';
            /* 문서형(<body> 포함)이면 head의 <style> 을 잃지 않도록 body 안쪽만 교체 */
            var m = /<body[^>]*>([\s\S]*?)<\/body>/i.exec(src);
            if (m) {
                var at = src.indexOf(m[0]);
                textarea.value = src.slice(0, at) + m[0].replace(m[1], html) + src.slice(at + m[0].length);
            } else {
                textarea.value = html;
            }
        } finally {
            pushing = false;
        }
    }

    var timer = null;
    function schedulePreview() {
        if (timer) { clearTimeout(timer); }
        timer = setTimeout(function () { timer = null; paintPreview(); }, 300);
    }

    textarea.addEventListener('input', schedulePreview);
    var btn = document.getElementById('btn-preview');
    if (btn) { btn.addEventListener('click', paintPreview); }
    if (visual) {
        visual.addEventListener('change', function () {
            paintPreview();
            if (note) {
                note.textContent = visual.checked
                    ? '비주얼 편집 켜짐 — 미리보기를 직접 클릭해 글자를 고치면 HTML 소스에 반영됩니다.'
                    : '미리보기 — 문서에 포함된 <style> 까지 반영됩니다. script·on* 속성만 제거됩니다.';
            }
        });
    }

    /* ---------- HTML 파일 업로드 (읽어서 편집 영역에 채움) ---------- */
    function setStatus(msg, isErr) {
        if (!statusEl) { return; }
        statusEl.textContent = msg || '';
        statusEl.style.color = isErr ? '#b91c1c' : '';
    }

    function loadFile(file) {
        if (!file) { return; }
        var name = String(file.name || '');
        if (!/\.(html?|htm)$/i.test(name) && file.type !== 'text/html') {
            setStatus('HTML 파일(.html, .htm)만 올릴 수 있습니다: ' + name, true);
            return;
        }
        var reader = new FileReader();
        setStatus('읽는 중… ' + name);
        reader.onload = function () {
            textarea.value = String(reader.result || '');
            /* 제목이 비어 있으면 파일의 <title> 을 사용 */
            var titleEl = document.getElementById('title');
            if (titleEl && !titleEl.value.trim()) {
                var m = /<title[^>]*>([\s\S]*?)<\/title>/i.exec(textarea.value);
                if (m && m[1]) { titleEl.value = m[1].replace(/\s+/g, ' ').trim().slice(0, 300); }
            }
            paintPreview();
            setStatus(name + ' 불러오기 완료 (' + textarea.value.length.toLocaleString() + '자). 아래에서 편집 후 저장하세요.');
        };
        reader.onerror = function () { setStatus('파일을 읽지 못했습니다.', true); };
        reader.readAsText(file, 'UTF-8');
    }

    if (drop && fileInput) {
        drop.addEventListener('click', function () { fileInput.click(); });
        drop.addEventListener('keydown', function (e) {
            if (e.key === 'Enter' || e.key === ' ') { e.preventDefault(); fileInput.click(); }
        });
        fileInput.addEventListener('change', function () {
            loadFile(fileInput.files && fileInput.files[0]);
            fileInput.value = '';
        });
        ['dragenter', 'dragover'].forEach(function (ev) {
            drop.addEventListener(ev, function (e) { e.preventDefault(); drop.classList.add('is-drag'); });
        });
        ['dragleave', 'drop'].forEach(function (ev) {
            drop.addEventListener(ev, function (e) { e.preventDefault(); drop.classList.remove('is-drag'); });
        });
        drop.addEventListener('drop', function (e) {
            if (e.dataTransfer && e.dataTransfer.files && e.dataTransfer.files.length) {
                loadFile(e.dataTransfer.files[0]);
            }
        });
    }

    /* 첫 화면에서 한 번 미리보기 */
    paintPreview();

    /* 저장 중 버튼 잠금 */
    var form = document.getElementById('doc-form');
    if (form) {
        form.addEventListener('submit', function () {
            var submit = form.querySelector('button[type="submit"]');
            if (submit) { submit.disabled = true; submit.textContent = '저장 중…'; }
        });
    }
})();
</script>

<%@ include file="/WEB-INF/views/admin/layout-foot.jsp" %>
