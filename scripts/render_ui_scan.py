"""Render local Selenium state snapshots without loading remote resources."""
import json
import sys
from collections import Counter
from pathlib import Path

root = Path("target/ui/sales")
out = Path("outputs/ui-sales")
out.mkdir(parents=True, exist_ok=True)
screens = []
def snapshots(screen):
    for probe in screen.get("probes", []):
        for phase in ("opened", "escaped"):
            if phase in probe:
                screen[f"box-{probe['index']}-{phase}"] = probe.pop(phase)
    return [k for k in ("early","settled","dialog","afterEscape","dashboardLate") if k in screen]+[k for k in screen if k.startswith("box-")]


def signature(e):
    return tuple(e.get(k) for k in ("tag","role","type","name","placeholder","label","controlLabel","testId","ariaLabel"))


def compare(old, new):
    by_css = {e["css"]:e for e in old}
    counts = [Counter(map(signature, rows)) for rows in (old,new)]
    for item in new:
        other = by_css.get(item["css"])
        key = signature(item)
        status = "unmatched"
        if other:
            if not other["unique"] or not item["unique"]:
                status = "duplicate"
            elif signature(other) != key:
                status = "changed-target"
            elif any(key[3:]) and all(c[key]==1 for c in counts):
                status = "same-signature"
            else:
                status = "ambiguous"
        item["crossSession"] = status
    return sorted(set(by_css) - {e["css"] for e in new})


runs = sorted((d for d in root.iterdir() if d.is_dir() and len(list(d.glob("*.json")))==10),
              key=lambda d:d.stat().st_mtime)
if len(sys.argv)>1:
    runs=[root/name for name in sys.argv[1:]]
if len(runs)<2 or runs[-1].resolve()==runs[-2].resolve():
    raise ValueError("Two independent complete sessions required")
for path in sorted(runs[-1].glob("*.json")):
    screen = json.loads(path.read_text(encoding="utf8"))
    old = json.loads((runs[-2]/path.name).read_text(encoding="utf8"))
    if old["route"]!=screen["route"] or old["utc"]==screen["utc"]:
        raise ValueError("Different routes or duplicate session")
    screen["baselineUtc"]=old["utc"]
    screen["sessions"]=[d.name for d in runs[-2:]]
    states=snapshots(screen)
    baseline=snapshots(old)
    screen["baselineOnlyStates"]=sorted(set(baseline)-set(states))
    screen["baselineOnlyCss"]={}
    screen["baselineProbes"]=old.get("probes",[])
    previous = {}
    for key in states:
        if key.startswith("box-") and key.endswith("-opened"):
            previous={e["css"]:{a:b for a,b in e.items() if a not in ("change","crossSession")} for e in screen["settled"] if e["visible"] and ("expanded" in e or e.get("role") in ("option","listbox"))}
        current = {e["css"]: e for e in screen[key]}
        if len(current)!=len(screen[key]) or not all(e["unique"] for e in current.values()):
            raise ValueError("Duplicate or invalid locator in "+key)
        for css, item in current.items():
            if previous and item != previous.get(css):
                item["change"] = "changed" if css in previous else "added"
        screen[key + "Removed"] = list(previous.keys() - current.keys())
        previous = {k: {a:b for a,b in v.items() if a not in ("change","crossSession")} for k,v in current.items()}
        screen["baselineOnlyCss"][key]=compare(old.get(key,[]),screen[key])
    screen["states"] = states
    screen["comparison"]={k:dict(Counter(x["crossSession"] for x in screen[k])) for k in states}
    screen["baselineHeadings"]=old.get("headings",[])
    screen["baselineUnique"]=all(x["unique"] for k in baseline for x in old[k])
    screen["baselineCount"]={k:len(old[k]) for k in baseline}
    if not screen["baselineUnique"]:
        raise ValueError("Non-unique baseline selectors")
    for probe in screen.get("probes",[]):
        prefix=f"box-{probe['index']}-"
        for phase in ("opened","escaped"):
            if prefix+phase in screen:
                probe[phase+"Expanded"]=sum(e.get("expanded")=="true" for e in screen[prefix+phase])
                probe[phase+"Options"]=sum(e.get("role")=="option" for e in screen[prefix+phase])
    screens.append(screen)
    print(screen["route"], len(screen["settled"]), screen["utc"])
candidates = [{"route":s["route"], "state":k, "css":e["css"], "strategy":e["strategy"],
               "signature":signature(e), "sessions":s["sessions"]}
              for s in screens for k in s["states"] if k!="early" for e in s[k]
              if e["crossSession"]=="same-signature" and e["strategy"]!="position"
              and e["visible"] and e["tag"] in ("input","button","textarea","select","a")]
(out/"verified-controls.json").write_text(json.dumps(candidates, ensure_ascii=False, indent=2), encoding="utf8")
data = json.dumps(screens, ensure_ascii=False, separators=(",", ":"))
(out/"sales.json").write_text(data, encoding="utf8")
html = """<!doctype html><html lang=ar dir=rtl><meta charset=utf-8>
<title>فحص المبيعات</title><style>
body{font:16px Tahoma;background:#eef4f7;color:#16374b;margin:3%}
select,input,td,th{padding:10px;border:1px solid #dbe6eb;background:white}
table{width:100%;border-collapse:collapse}th{position:sticky;top:0;background:#095965;color:white}
td:last-child{direction:ltr;overflow-wrap:anywhere;font:13px monospace;width:48%}
</style><h1>المبيعات · النشاط العام</h1>
<p>مقارنة جلستين. same-signature يعني تطابق المحدد وبصمة وصفية فريدة. ambiguous يعني أن الهوية غير مؤكدة. changed-target يعني اختلاف البصمة. حالات القوائم تعرض العناصر التفاعلية المرتبطة بالتوسيع والخيارات فقط. المحددات الموضعية قد تتغير عند إعادة ترتيب الصفوف. التغيّر مقارنة بالمحدد نفسه في اللقطة السابقة. الظهور حسب تنسيق الصفحة ولا يضمن إمكانية النقر.</p>
<select id=s></select> <select id=t></select> <select id=filterBy><option value="">جميع المحددات</option><option>same-signature</option><option>ambiguous</option><option>changed-target</option><option>unmatched</option></select> <input placeholder="بحث في كل الخصائص" id=q>
<label><input type=checkbox id=c>التغييرات فقط</label><p id=n></p>
<table><thead><tr><th>العنصر<th>الحالة<th>التغيّر<th>بين الجلستين<th>CSS</thead><tbody id=b></tbody></table>
<script>const data=DATA;
function show(){let d=data[s.selectedIndex],k=t.value,a=d[k].filter(x=>(!filterBy.value||x.crossSession===filterBy.value)&&(!c.checked||x.change)&&JSON.stringify(x).toLowerCase().includes(q.value.toLowerCase()));
n.textContent=(d.headings?.[0]||d.route)+' · '+d.utc+' · بصمة فريدة '+(d.comparison[k]['same-signature']||0)+' · هوية غير محسومة '+(d.comparison[k].ambiguous||0)+' · اختلاف أو غياب '+((d.comparison[k]['changed-target']||0)+(d.comparison[k].unmatched||0))+' · '+a.length+' / '+d[k].length+' · محددات مكررة 0 · اختفى '+d[k+'Removed'].length;
b.replaceChildren();for(let x of a){let r=b.insertRow();r.title=JSON.stringify(x);
for(let v of [[x.tag,x.role,x.label,x.placeholder,x.name,x.controlLabel].filter(Boolean).join(' '),[x.visible?'ظاهر':'مخفي',x.disabled?'معطّل':'',x.readonly?'قراءة فقط':'',x.required?'مطلوب':'',x.expanded,x.checked].join(' '),x.change||'',x.crossSession,x.css])r.insertCell().textContent=v}}
function pick(){t.replaceChildren();for(let k of data[s.selectedIndex].states)t.add(new Option(k,k));t.value='settled';show()}
for(let d of data)s.add(new Option(d.route));s.value='invoice/new';s.onchange=pick;filterBy.onchange=t.onchange=c.onchange=q.oninput=show;pick()</script></html>"""
(out/"sales.html").write_text(html.replace("DATA",data.replace("<",r"\u003c")),encoding="utf8")
