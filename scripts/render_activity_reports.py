"""Render activity-level report catalogue inventory from paired scanner sessions."""
import json
import sys
from collections import defaultdict
from pathlib import Path

ROOT = Path("target/ui/reports")
OUT = Path("outputs/ui-reports")
LABELS = {
    "PUBLIC": "العام",
    "RESTAURANT": "المطاعم",
    "CONSTRUCTION": "المقاولات",
    "CONCRETE": "الخرسانة",
    "CAR_SHOWROOM": "معارض السيارات",
}
CATALOGUES = {
    "sales-reports": "تقارير المبيعات",
    "purchase-reports": "تقارير المشتريات",
    "items-reports": "تقارير الأصناف",
    "customers-and-suppliers": "تقارير العملاء والموردين",
    "accounts-reports": "تقارير الحسابات",
    "concrete-reports": "تقارير الخرسانة",
    "analytical-reports": "التقارير التحليلية",
    "analytical-items-reports": "تقارير الأصناف التحليلية",
    "analytical-customers-and-suppliers": "تقارير العملاء والموردين التحليلية",
    "analytical-accounts-reports": "تقارير الحسابات التحليلية",
    "analytical-concrete-reports": "تقارير الخرسانة التحليلية",
}


def titles(screen):
    names = [tab.get("title", "").strip() for tab in screen.get("reportTabs") or [] if tab.get("title")]
    if names:
        return names
    headings = (screen.get("form") or {}).get("headings") or []
    return [h for h in headings if "تقرير" in h]


def preview_buttons(tab):
    form = tab.get("form") or {}
    return [b for b in form.get("buttons") or [] if "استعراض" in b or "إستعراض" in b or b.startswith("تقرير ")]


def load_sessions():
    sessions = []
    if not ROOT.exists():
        raise SystemExit("No report scan sessions")
    for folder in sorted(ROOT.iterdir(), key=lambda p: p.stat().st_mtime):
        meta = folder / "session.meta"
        if not folder.is_dir() or not meta.exists():
            continue
        plan = json.loads(meta.read_text(encoding="utf8"))
        screens = {}
        for file in folder.glob("*.json"):
            raw = json.loads(file.read_text(encoding="utf8"))
            screens[raw["route"]] = raw
        expected = set(plan["routes"])
        if expected != set(screens):
            raise SystemExit("Incomplete report session " + folder.name)
        sessions.append({"id": folder.name, "plan": plan, "screens": screens, "mtime": folder.stat().st_mtime})
    return sessions


def pair_latest(sessions):
    groups = defaultdict(list)
    for session in sessions:
        groups[session["plan"]["activity"]].append(session)
    pairs = {}
    for activity, items in groups.items():
        if len(items) < 2:
            raise SystemExit("Two independent sessions required for " + activity)
        pairs[activity] = items[-2:]
    return pairs


def inventory(pairs):
    activities = []
    matrix = defaultdict(lambda: defaultdict(dict))
    for activity, (old, new) in pairs.items():
        catalogues = []
        missing = new["plan"].get("missing") or []
        for route in new["plan"]["routes"]:
            current = new["screens"][route]
            previous = old["screens"][route]
            current_titles = titles(current)
            previous_titles = titles(previous)
            tabs = []
            for tab in current.get("reportTabs") or []:
                tabs.append(
                    {
                        "title": tab.get("title"),
                        "index": tab.get("index"),
                        "error": tab.get("error"),
                        "previewButtons": preview_buttons(tab),
                        "labels": ((tab.get("form") or {}).get("labels") or [])[:12],
                        "comboboxes": (tab.get("form") or {}).get("comboboxes"),
                    }
                )
                matrix[route][tab.get("title")][activity] = True
            if not tabs:
                for title in current_titles:
                    matrix[route][title][activity] = True
            catalogues.append(
                {
                    "route": route,
                    "label": CATALOGUES.get(route, current.get("menuLabel") or route),
                    "menuLink": current.get("menuLink"),
                    "menuLabel": current.get("menuLabel"),
                    "redirected": current.get("redirected"),
                    "landed": current.get("landed"),
                    "error": current.get("error"),
                    "tabCount": len(current_titles),
                    "titles": current_titles,
                    "titlesMatch": current_titles == previous_titles,
                    "baselineTitles": previous_titles,
                    "tabs": tabs,
                    "pageButtons": preview_buttons({"form": current.get("form") or {}}),
                }
            )
        activities.append(
            {
                "activity": activity,
                "label": LABELS.get(activity, activity),
                "sessions": [old["id"], new["id"]],
                "branchId": new["plan"].get("branchId"),
                "discount": new["plan"].get("discount"),
                "tax": new["plan"].get("tax"),
                "inventory": new["plan"].get("inventory"),
                "missingMenuLinks": missing,
                "catalogues": catalogues,
                "reportCount": sum(c["tabCount"] for c in catalogues),
            }
        )
    rows = []
    activity_keys = [a["activity"] for a in activities]
    for route, reports in matrix.items():
        for title, present in reports.items():
            rows.append(
                {
                    "route": route,
                    "catalogue": CATALOGUES.get(route, route),
                    "report": title,
                    "activities": {key: bool(present.get(key)) for key in activity_keys},
                    "shared": all(present.get(key) for key in activity_keys),
                }
            )
    rows.sort(key=lambda r: (r["route"], r["report"] or ""))
    return {"activities": activities, "matrix": rows, "contentVerified": False}


def render_html(data):
    payload = json.dumps(data, ensure_ascii=False).replace("<", "\\u003c")
    return f"""<!doctype html><html lang=ar dir=rtl><meta charset=utf-8>
<title>حصر التقارير حسب النشاط</title>
<style>
body{{font:16px/1.7 Tahoma;background:#eef4f7;color:#16374b;margin:3%}}
h1{{margin-bottom:0}} p{{max-width:110ch}}
select,input{{border-radius:6px;margin:4px 8px 4px 0;padding:6px}}
table{{width:100%;border-collapse:collapse;margin:12px 0 28px}}
th,td{{border:1px solid #dbe6eb;padding:8px;vertical-align:top}}
th{{background:#095965;color:white;position:sticky;top:0}}
tr:nth-child(even) td{{background:#f7fbfc}}
.yes{{color:#0a7a32;font-weight:bold}} .no{{color:#9a3412}}
.note{{color:#095965}}
</style>
<h1>حصر التقارير حسب النشاط</h1>
<p>الحصر من جلستين مستقلتين لكل نشاط. الظهور يعني أن تبويب التقرير فُتح وسُجّلت فلاتره وأزرار الاستعراض. هذا لا يثبت محتوى التقرير أو الأرصدة أو القيود.</p>
<p class=note id=summary></p>
<label>النشاط <select id=activity></select></label>
<label>الدليل <select id=catalogue></select></label>
<input id=q placeholder="بحث في اسم التقرير">
<h2>الأدلة والتبويبات</h2>
<table><thead><tr><th>الدليل<th>التقرير<th>أزرار الاستعراض<th>ثبات الجلستين</tr></thead><tbody id=tabs></tbody></table>
<h2>مصفوفة الأنشطة</h2>
<table><thead><tr id=head></tr></thead><tbody id=matrix></tbody></table>
<script>
const data={payload};
const labels={{PUBLIC:'العام',RESTAURANT:'المطاعم',CONSTRUCTION:'المقاولات',CONCRETE:'الخرسانة',CAR_SHOWROOM:'معارض السيارات'}};
const activity=document.getElementById('activity');
const catalogue=document.getElementById('catalogue');
for (const item of data.activities) activity.add(new Option(item.label+' · '+item.reportCount, item.activity));
function current(){{return data.activities.find(a=>a.activity===activity.value)}}
function fillCatalogues(){{
  const item=current();
  catalogue.replaceChildren(new Option('كل الأدلة',''));
  for (const c of item.catalogues) catalogue.add(new Option((c.label||c.route)+' · '+c.tabCount, c.route));
  show();
}}
function show(){{
  const item=current();
  const q=document.getElementById('q').value.trim();
  document.getElementById('summary').textContent='الفرع '+item.branchId+' · الخصم '+item.discount+' · الضريبة '+item.tax+' · الجرد '+item.inventory+' · روابط غائبة من القائمة: '+(item.missingMenuLinks.join('، ')||'لا يوجد');
  const body=document.getElementById('tabs'); body.replaceChildren();
  for (const c of item.catalogues) {{
    if (catalogue.value && c.route!==catalogue.value) continue;
    const rows=c.tabs.length?c.tabs:c.titles.map(title=>({{title,previewButtons:c.pageButtons}}));
    if (!rows.length) {{
      const tr=body.insertRow();
      tr.insertCell().textContent=c.label||c.route;
      tr.insertCell().textContent=c.redirected?'أُعيد التوجيه إلى '+(c.landed||''):(c.error||'لا توجد تبويبات ظاهرة');
      tr.insertCell().textContent=(c.pageButtons||[]).join('، ');
      tr.insertCell().textContent=c.titlesMatch?'متطابق':'مختلف';
      continue;
    }}
    for (const tab of rows) {{
      if (q && !(tab.title||'').includes(q)) continue;
      const tr=body.insertRow();
      tr.insertCell().textContent=c.label||c.route;
      tr.insertCell().textContent=tab.title||'';
      tr.insertCell().textContent=(tab.previewButtons||[]).join('، ')||'—';
      tr.insertCell().textContent=c.titlesMatch?'متطابق':'مختلف';
    }}
  }}
  const head=document.getElementById('head'); head.replaceChildren();
  for (const name of ['الدليل','التقرير',...data.activities.map(a=>a.label),'مشترك']) {{
    const th=document.createElement('th'); th.textContent=name; head.appendChild(th);
  }}
  const matrix=document.getElementById('matrix'); matrix.replaceChildren();
  for (const row of data.matrix) {{
    if (catalogue.value && row.route!==catalogue.value) continue;
    if (q && !(row.report||'').includes(q)) continue;
    if (activity.value && !row.activities[activity.value] && document.getElementById('onlyCurrent') ) {{}}
    const tr=matrix.insertRow();
    tr.insertCell().textContent=row.catalogue;
    tr.insertCell().textContent=row.report||'';
    for (const a of data.activities) {{
      const td=tr.insertCell();
      td.textContent=row.activities[a.activity]?'ظاهر':'غير ظاهر';
      td.className=row.activities[a.activity]?'yes':'no';
    }}
    tr.insertCell().textContent=row.shared?'نعم':'لا';
  }}
}}
activity.onchange=fillCatalogues; catalogue.onchange=show; document.getElementById('q').oninput=show; fillCatalogues();
</script></html>"""


def main():
    sessions = load_sessions()
    if len(sys.argv) > 1:
        wanted = set(sys.argv[1:])
        sessions = [s for s in sessions if s["id"] in wanted]
    data = inventory(pair_latest(sessions))
    OUT.mkdir(parents=True, exist_ok=True)
    (OUT / "reports.json").write_text(json.dumps(data, ensure_ascii=False, indent=2), encoding="utf8")
    (OUT / "reports.html").write_text(render_html(data), encoding="utf8")
    for activity in data["activities"]:
        print(activity["activity"], activity["reportCount"], "sessions", ",".join(activity["sessions"]))
    print("matrix", len(data["matrix"]))


if __name__ == "__main__":
    main()
