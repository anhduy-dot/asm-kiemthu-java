#!/usr/bin/env python3
"""Tổng hợp kết quả kiểm thử (Y3 JUnit + Y4 Selenium/TestNG) theo mã test case của Y2.

  python3 scripts/test_summary.py [--title "..."] [--markdown]   (chạy ở thư mục gốc dự án)

Đọc target/surefire-reports/TEST-*.xml (JUnit) và target/testng-reports/testng-results.xml (Selenium),
ghi target/reports/test-summary.html + target/reports/tc-results.json; --markdown in bảng tóm tắt
(dùng cho Job Summary của GitHub Actions).
"""
import argparse, datetime, glob, html, json, os, re, sys
import xml.etree.ElementTree as ET

TC = re.compile(r"TC-([A-Z]+)-(\d+)([a-z]?)((?:/\d+[a-z]?)*)")


def tc_ids(text):
    ids = []
    for m in TC.finditer(text or ""):
        mod = m.group(1)
        ids.append(f"TC-{mod}-{m.group(2)}")
        for extra in filter(None, m.group(4).split("/")):
            ids.append(f"TC-{mod}-{re.sub(r'[a-z]$', '', extra)}")
    return list(dict.fromkeys(ids))


def junit(paths):
    rows = []
    for p in sorted(paths):
        root = ET.parse(p).getroot()
        for tc in root.iter("testcase"):
            status, msg = "PASS", ""
            for tag, st in (("failure", "FAIL"), ("error", "ERROR"), ("skipped", "SKIP")):
                el = tc.find(tag)
                if el is not None:
                    status, msg = st, (el.get("message") or (el.text or "").strip().split("\n")[0])
            name = tc.get("name", "")
            rows.append(dict(source="JUnit", suite=tc.get("classname", ""), name=name, status=status,
                             time=float(tc.get("time", 0) or 0), message=msg, tcs=tc_ids(name),
                             defect=bool(re.search(r"\[(DEF|RISK)-", name))))
    return rows


def testng(path):
    rows = []
    if not os.path.exists(path):
        return rows
    root = ET.parse(path).getroot()
    for cls in root.iter("class"):
        for m in cls.iter("test-method"):
            if m.get("is-config") == "true":
                continue
            st = {"PASS": "PASS", "FAIL": "FAIL", "SKIP": "SKIP"}.get(m.get("status"), m.get("status"))
            desc = m.get("description") or m.get("name")
            ex = m.find("exception/message")
            msg = (ex.text or "").strip().split("\n")[0] if ex is not None else ""
            params = [v.text.strip() for v in m.iter("value") if v.text]
            if params:
                desc = f"{desc} [{', '.join(params)}]"
            rows.append(dict(source="Selenium", suite=cls.get("name", "").split(".")[-1], name=desc, status=st,
                             time=int(m.get("duration-ms", 0)) / 1000, message=msg, tcs=tc_ids(desc + " " + " ".join(params)),
                             defect=False))
    return rows


def counts(rows):
    c = {"total": len(rows)}
    for s in ("PASS", "FAIL", "ERROR", "SKIP"):
        c[s] = sum(r["status"] == s for r in rows)
    return c


def by_tc(rows):
    out = {}
    for r in rows:
        for t in r["tcs"]:
            out.setdefault(t, []).append({k: r[k] for k in ("source", "suite", "name", "status", "message")})
    return dict(sorted(out.items(), key=lambda kv: (kv[0].split("-")[1], int(re.sub(r"\D", "", kv[0].split("-")[2])))))


def tc_status(results):
    sts = {r["status"] for r in results}
    return "FAIL" if sts & {"FAIL", "ERROR"} else ("PASS" if "PASS" in sts else "SKIP")


def render_html(title, rows, tcs):
    now = datetime.datetime.now().strftime("%H:%M:%S %d/%m/%Y")
    groups = {}
    for r in rows:
        groups.setdefault((r["source"], r["suite"]), []).append(r)
    badge = lambda s: f'<span class="b {s.lower()}">{s}</span>'
    parts = [f"""<!DOCTYPE html><html lang="vi"><head><meta charset="utf-8"><title>{html.escape(title)}</title>
<style>
body{{font-family:-apple-system,Segoe UI,Roboto,sans-serif;margin:0;background:#f6f7fb;color:#1f2430}}
header{{background:#1f2a44;color:#fff;padding:22px 32px}} header h1{{margin:0;font-size:22px}} header p{{margin:6px 0 0;opacity:.8}}
main{{padding:24px 32px}} .cards{{display:flex;gap:14px;flex-wrap:wrap;margin-bottom:22px}}
.card{{background:#fff;border-radius:10px;padding:14px 20px;min-width:150px;box-shadow:0 1px 3px #0001}}
.card b{{display:block;font-size:28px}} .card span{{color:#667;font-size:13px}}
h2{{font-size:17px;margin:26px 0 10px}} table{{border-collapse:collapse;width:100%;background:#fff;border-radius:10px;overflow:hidden;box-shadow:0 1px 3px #0001;margin-bottom:18px}}
th,td{{text-align:left;padding:7px 12px;border-bottom:1px solid #eceef3;font-size:13px;vertical-align:top}} th{{background:#f0f2f7;font-weight:600}}
.b{{display:inline-block;padding:2px 8px;border-radius:5px;font-weight:700;font-size:11px}} .pass{{background:#dcf5e6;color:#137a3d}}
.fail,.error{{background:#fde2e1;color:#b42318}} .skip{{background:#eceef3;color:#555}} .msg{{color:#b42318;font-size:12px}}
.def{{background:#fff6e5;color:#9a5b00;font-size:11px;padding:1px 6px;border-radius:4px;margin-left:6px}}
details{{margin-bottom:10px}} summary{{cursor:pointer;font-weight:600;padding:8px 0}}
</style></head><body><header><h1>{html.escape(title)}</h1><p>Nguyễn Anh Duy – PS48450 • SOF3091 Kiểm thử nâng cao cùng AI • tạo lúc {now}</p></header><main>"""]
    for src in ("JUnit", "Selenium"):
        sub = [r for r in rows if r["source"] == src]
        if not sub:
            continue
        c = counts(sub)
        parts.append(f'<div class="cards"><div class="card"><b>{c["total"]}</b><span>{src}: số test</span></div>'
                     f'<div class="card"><b style="color:#137a3d">{c["PASS"]}</b><span>PASS</span></div>'
                     f'<div class="card"><b style="color:#b42318">{c["FAIL"] + c["ERROR"]}</b><span>FAIL / ERROR</span></div>'
                     f'<div class="card"><b>{c["SKIP"]}</b><span>SKIP</span></div>'
                     f'<div class="card"><b>{sum(r["defect"] for r in sub)}</b><span>test ghi nhận lỗi (DEF)</span></div></div>')
    bad = [r for r in rows if r["status"] in ("FAIL", "ERROR")]
    if bad:
        parts.append(f'<h2 id="loi">Test không đạt ({len(bad)}) – đối chiếu danh sách lỗi DEF</h2><table><tr><th>Test</th><th>Thông báo</th></tr>')
        for r in bad:
            parts.append(f'<tr><td>{badge(r["status"])} <small>{r["source"]} · {html.escape(r["suite"])}</small><br>{html.escape(r["name"])}</td>'
                         f'<td class="msg">{html.escape(r["message"][:400])}</td></tr>')
        parts.append("</table>")
    tc_pass = sum(tc_status(v) == "PASS" for v in tcs.values())
    parts.append(f'<h2 id="tc">Kết quả theo test case Y2 ({len(tcs)} mã TC có test tự động — {tc_pass} PASS, {len(tcs) - tc_pass} FAIL)</h2>'
                 '<table><tr><th>Test case</th><th>Kết quả</th><th>Test script</th></tr>')
    for t, res in tcs.items():
        lines = "<br>".join(f'{badge(r["status"])} <small>{r["source"]} · {html.escape(r["suite"])}</small> — {html.escape(r["name"])}'
                            + (f'<div class="msg">{html.escape(r["message"][:220])}</div>' if r["message"] else "") for r in res)
        parts.append(f"<tr><td><b>{t}</b></td><td>{badge(tc_status(res))}</td><td>{lines}</td></tr>")
    parts.append('</table><h2 id="chitiet">Chi tiết theo lớp test</h2>')
    for n, ((src, suite), rs) in enumerate(groups.items()):
        c = counts(rs)
        parts.append(f'<details id="g{n}" {"open" if c["FAIL"] + c["ERROR"] else ""}><summary>{src} · {html.escape(suite)} — '
                     f'{c["PASS"]}/{c["total"]} PASS</summary><table><tr><th>Test</th><th>Kết quả</th><th>Thời gian</th></tr>')
        for r in rs:
            d = '<span class="def">lỗi đã biết</span>' if r["defect"] else ""
            m = f'<div class="msg">{html.escape(r["message"][:300])}</div>' if r["message"] else ""
            parts.append(f'<tr><td>{html.escape(r["name"])}{d}{m}</td><td>{badge(r["status"])}</td><td>{r["time"]:.3f}s</td></tr>')
        parts.append("</table></details>")
    parts.append("</main></body></html>")
    return "".join(parts)


def main():
    ap = argparse.ArgumentParser()
    ap.add_argument("--title", default="Kết quả kiểm thử tự động – Hệ thống Quản lý kho")
    ap.add_argument("--markdown", action="store_true")
    ap.add_argument("--out", default="target/reports")
    ap.add_argument("--junit", action="append", help="thư mục báo cáo surefire (lặp lại được), mặc định target/surefire-reports")
    ap.add_argument("--testng", default="target/testng-reports/testng-results.xml")
    a = ap.parse_args()
    files = []
    for d in a.junit or ["target/surefire-reports"]:
        files += glob.glob(os.path.join(d, "TEST-*.xml"))
    rows = junit(files) + testng(a.testng)
    tcs = by_tc(rows)
    os.makedirs(a.out, exist_ok=True)
    with open(os.path.join(a.out, "test-summary.html"), "w", encoding="utf-8") as f:
        f.write(render_html(a.title, rows, tcs))
    with open(os.path.join(a.out, "tc-results.json"), "w", encoding="utf-8") as f:
        json.dump({"generated": datetime.datetime.now().isoformat(), "tests": rows, "testcases": tcs}, f, ensure_ascii=False, indent=1)
    if a.markdown:
        print(f"### {a.title}\n\n| Bộ test | Tổng | ✅ Pass | ❌ Fail | ⏭ Skip |\n|---|---|---|---|---|")
        for src in ("JUnit", "Selenium"):
            sub = [r for r in rows if r["source"] == src]
            if sub:
                c = counts(sub)
                print(f"| {src} | {c['total']} | {c['PASS']} | {c['FAIL'] + c['ERROR']} | {c['SKIP']} |")
        bad = [r for r in rows if r["status"] in ("FAIL", "ERROR")]
        if bad:
            print("\n**Test không đạt:**\n")
            for r in bad:
                print(f"- `{r['source']}` {r['name']} — {r['message'][:160]}")
        print(f"\nĐộ phủ test case Y2 bằng test tự động: **{len(tcs)}** mã TC.")
    else:
        print(f"Đã ghi {a.out}/test-summary.html và tc-results.json ({len(rows)} test, {len(tcs)} mã TC)")


if __name__ == "__main__":
    sys.exit(main())
