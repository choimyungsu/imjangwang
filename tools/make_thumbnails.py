#!/usr/bin/env python3
# -*- coding: utf-8 -*-
"""
임장왕 에디토리얼 썸네일 SVG 생성기.

외부 스톡 이미지를 쓰지 않고, 주제별 라인아트를 코드로 그립니다.
(라이선스 리스크 없음 + 용량 최소 + 다크/라이트 모두 대응)

실행: python3 tools/make_thumbnails.py
출력: src/main/webapp/assets/images/*.svg
"""
import os

OUT = os.path.join(os.path.dirname(os.path.dirname(os.path.abspath(__file__))),
                   "src", "main", "webapp", "assets", "images")

W, H = 1200, 750

# 주제별 팔레트 (배경, 선, 강조)
THEMES = {
    "rail":    ("#eef3f8", "#1f3a5f", "#b3121b"),
    "subway":  ("#eef3f8", "#1f3a5f", "#0f766e"),
    "road":    ("#f4f4f1", "#2b2b2b", "#b3121b"),
    "dev":     ("#f2f4ef", "#26402c", "#b45309"),
    "estate":  ("#f6f2ec", "#4a3a28", "#b3121b"),
    "city":    ("#f0f1f5", "#2f3550", "#b3121b"),
    "policy":  ("#f1f3f6", "#293445", "#1d4ed8"),
    "park":    ("#eff4ee", "#2d4a33", "#15803d"),
    "video":   ("#f2f0f4", "#33263f", "#b3121b"),
    "photo":   ("#f5f3f0", "#3a342c", "#b3121b"),
    "doc":     ("#f4f4f4", "#333333", "#b45309"),
    "link":    ("#f2f4f6", "#2a3644", "#1d4ed8"),
    "bus":     ("#f4f4f1", "#2b2b2b", "#0f766e"),
}


def grid(bg, line):
    """신문 지면 느낌의 얇은 그리드."""
    out = []
    for x in range(0, W + 1, 60):
        out.append(f'<line x1="{x}" y1="0" x2="{x}" y2="{H}" stroke="{line}" stroke-opacity="0.05" stroke-width="1"/>')
    for y in range(0, H + 1, 60):
        out.append(f'<line x1="0" y1="{y}" x2="{W}" y2="{y}" stroke="{line}" stroke-opacity="0.05" stroke-width="1"/>')
    return "".join(out)


def glyph(kind, ink, accent):
    """주제별 라인아트. 좌표계는 1200x750 중앙 기준."""
    s = f'stroke="{ink}" stroke-width="10" fill="none" stroke-linecap="round" stroke-linejoin="round"'
    if kind == "rail":
        return f'''
        <g {s}>
          <path d="M420 620 L520 210 L680 210 L780 620"/>
          <path d="M462 520 H738 M486 430 H714 M508 340 H692"/>
          <path d="M400 650 H800" stroke-width="14"/>
        </g>
        <g stroke="{accent}" stroke-width="12" fill="none" stroke-linecap="round">
          <path d="M470 250 H730"/><path d="M600 140 V110 M600 90 V70"/>
        </g>'''
    if kind == "subway":
        return f'''
        <g {s}>
          <circle cx="600" cy="330" r="120"/>
          <path d="M480 330 H720 M600 210 V450"/>
          <path d="M600 450 V590 M520 620 H680"/>
        </g>
        <circle cx="600" cy="330" r="42" fill="{accent}" stroke="none"/>'''
    if kind == "road":
        return f'''
        <g {s}>
          <path d="M300 660 L470 120"/><path d="M900 660 L730 120"/>
          <path d="M600 160 V210" stroke="{accent}" stroke-width="16"/>
          <path d="M600 260 V330" stroke="{accent}" stroke-width="16"/>
          <path d="M600 380 V450" stroke="{accent}" stroke-width="16"/>
          <path d="M600 500 V570" stroke="{accent}" stroke-width="16"/>
          <path d="M600 620 V690" stroke="{accent}" stroke-width="16"/>
        </g>'''
    if kind == "dev":
        return f'''
        <g {s}>
          <path d="M330 620 V380 L470 300 V620"/>
          <path d="M510 620 V270 H650 V620"/>
          <path d="M690 620 V430 L830 350 V620"/>
          <path d="M280 620 H880"/>
          <path d="M540 330 H620 M540 400 H620 M540 470 H620" stroke-width="8"/>
        </g>
        <g stroke="{accent}" stroke-width="10" fill="none">
          <path d="M830 350 V180 H930"/><path d="M930 180 V260"/>
        </g>'''
    if kind == "estate":
        return f'''
        <g {s}>
          <path d="M300 640 H900"/><path d="M340 640 V520 H520 V640"/>
          <path d="M560 640 V420 H760 V640"/>
          <path d="M790 640 V560 H880 V640"/>
        </g>
        <g {s} stroke="{accent}">
          <path d="M330 300 L430 250 L530 320 L640 230 L760 290 L870 210"/>
          <circle cx="870" cy="210" r="14" fill="{accent}" stroke="none"/>
        </g>'''
    if kind == "city":
        return f'''
        <g {s}>
          <path d="M560 660 V210 H640 V660"/>
          <path d="M520 660 V480 H560 M640 660 V480 H680"/>
          <path d="M300 660 H900"/>
          <path d="M600 210 V150" stroke="{accent}" stroke-width="12"/>
        </g>
        <g stroke="{accent}" stroke-width="8" fill="none">
          <path d="M300 420 H470 M730 420 H900 M300 520 H470 M730 520 H900"/>
        </g>'''
    if kind == "policy":
        return f'''
        <g {s}>
          <path d="M360 200 H760 L840 280 V620 H360 Z"/>
          <path d="M760 200 V280 H840"/>
          <path d="M430 380 H680 M430 450 H700 M430 520 H600"/>
        </g>
        <circle cx="700" cy="560" r="46" stroke="{accent}" stroke-width="10" fill="none"/>
        <path d="M676 560 L694 578 L728 542" stroke="{accent}" stroke-width="10" fill="none" stroke-linecap="round"/>'''
    if kind == "park":
        return f'''
        <g {s}>
          <path d="M600 660 V420"/>
          <circle cx="600" cy="320" r="110"/>
          <circle cx="470" cy="400" r="70"/><circle cx="730" cy="400" r="70"/>
          <path d="M300 660 H900"/>
        </g>
        <path d="M330 660 Q600 560 870 660" stroke="{accent}" stroke-width="10" fill="none"/>'''
    if kind == "video":
        return f'''
        <g {s}>
          <rect x="330" y="230" width="540" height="320" rx="16"/>
          <path d="M520 320 L520 460 L640 390 Z" fill="{accent}" stroke="none"/>
          <path d="M300 660 H900"/>
        </g>
        <g stroke="{ink}" stroke-width="8" opacity="0.5">
          <path d="M410 610 H560 M660 610 H790"/>
        </g>'''
    if kind == "photo":
        return f'''
        <g {s}>
          <rect x="330" y="250" width="540" height="330" rx="14"/>
          <circle cx="470" cy="350" r="34"/>
          <path d="M360 540 L520 400 L630 500 L720 420 L840 540"/>
          <path d="M300 660 H900"/>
        </g>'''
    if kind == "doc":
        return f'''
        <g {s}>
          <path d="M430 200 H700 L800 300 V620 H430 Z"/>
          <path d="M700 200 V300 H800"/>
          <path d="M490 400 H740 M490 460 H740 M490 520 H640"/>
        </g>
        <path d="M640 560 H740" stroke="{accent}" stroke-width="14"/>'''
    if kind == "link":
        return f'''
        <g {s}>
          <circle cx="600" cy="390" r="150"/>
          <path d="M520 390 H680 M600 310 V470"/>
          <path d="M470 470 L380 560 M730 470 L820 560"/>
        </g>
        <g stroke="{accent}" stroke-width="10" fill="none">
          <path d="M330 610 Q470 540 600 610 Q730 680 870 610" stroke-dasharray="18 14"/>
        </g>'''
    if kind == "bus":
        return f'''
        <g {s}>
          <rect x="330" y="270" width="540" height="260" rx="28"/>
          <path d="M330 390 H870"/>
          <circle cx="450" cy="560" r="42"/><circle cx="750" cy="560" r="42"/>
          <path d="M390 320 H520 M580 320 H700" stroke-width="8"/>
        </g>'''
    return f'<g {s}><circle cx="600" cy="375" r="140"/></g>'


def make(kind, title_lines, label):
    bg, ink, accent = THEMES.get(kind, ("#f4f4f4", "#222222", "#b3121b"))
    svg = [f'<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 {W} {H}" width="{W}" height="{H}" role="img" aria-label="{label}">']
    svg.append(f'<rect width="{W}" height="{H}" fill="{bg}"/>')
    svg.append(grid(bg, ink))
    svg.append(f'<rect x="0" y="0" width="14" height="{H}" fill="{accent}"/>')
    svg.append(glyph(kind, ink, accent))
    svg.append(f'<rect x="60" y="{H-120}" width="180" height="6" fill="{accent}"/>')
    svg.append(f'<rect x="0" y="{H-1}" width="{W}" height="1" fill="{ink}" fill-opacity="0.15"/>')
    svg.append("</svg>")
    return "".join(svg)


FILES = {
    # 카테고리 대표 이미지
    "cat-rail.svg":       ("rail",   "철도"),
    "cat-road.svg":       ("road",   "도로"),
    "cat-dev.svg":        ("dev",    "개발"),
    "cat-estate.svg":     ("estate", "부동산"),
    "cat-policy.svg":     ("policy", "교통정책"),
    "cat-note.svg":       ("photo",  "임장노트"),
    # 콘텐츠 썸네일
    "thumb-road.svg":     ("road",   "도로 현장"),
    "thumb-rail.svg":     ("rail",   "철도 노선"),
    "thumb-subway.svg":   ("subway", "도시철도"),
    "thumb-dev.svg":      ("dev",    "개발 사업"),
    "thumb-city.svg":     ("city",   "도시 계획"),
    "thumb-bus.svg":      ("bus",    "광역버스"),
    "thumb-estate.svg":   ("estate", "부동산 지표"),
    "thumb-policy.svg":   ("policy", "정책 문서"),
    "thumb-park.svg":     ("park",   "공원"),
    "thumb-video.svg":    ("video",  "영상"),
    "thumb-photo.svg":    ("photo",  "사진 기록"),
    "thumb-doc.svg":      ("doc",    "문서"),
    "thumb-link.svg":     ("link",   "외부 자료"),
}

if __name__ == "__main__":
    os.makedirs(OUT, exist_ok=True)
    for name, (kind, label) in FILES.items():
        path = os.path.join(OUT, name)
        with open(path, "w", encoding="utf-8") as f:
            f.write(make(kind, None, label))
        print("wrote", name, os.path.getsize(path), "bytes")
    print("total:", len(FILES))
