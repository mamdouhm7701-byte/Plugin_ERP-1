"""Render local Selenium state snapshots without loading remote resources."""
import json
import sys
from collections import Counter
from pathlib import Path

root = Path("target/ui/sales")
out = Path("outputs/ui-sales")
out.mkdir(parents=True, exist_ok=True)
screens = []
def section(route):
    if route in {"items-reports","analytical-items-reports","customers-and-suppliers","sales-reports","purchase-reports","accounts-reports","analytical-reports","analytical-customers-and-suppliers","analytical-accounts-reports"}:
        return "التقارير"
    if route in {"car-colors","cars-types","taxs","cars"}:
        return "السيارات"
    if route in {"Items","items-category","price-list","exchange-destinations","warehouses","units","customers","suppliers","agents","safes","banks","payment-methods","areas","agent-itineraries-status","income-type","expense-type","discount-types","safe-transaction","agentItinerary","dealersClassification","mainDealer"}:
        return "البيانات الأساسية"
    if route in {"post-vouchers","chart-of-account","accountGroups","cost-center","vouchers"}:
        return "الحسابات"
    if route.startswith("purch") or route in {"return-purch/new","purchOrder/new","purchase-dashboard"}:
        return "المشتريات"
    if route in {"collection-transactions","customer-discount","payment-transactions","supplier-discount","expense-transactions","income-transactions","transfers-and-settlements"}:
        return "الحركات المالية"
    if route in {"company","branches","users","actions","subscription-data","home","branches-dashboard","usersAndAgents-dashboard"}:
        return "الإعدادات"
    if route in {"concrete-reports","analytical-concrete-reports"}:
        return "تقارير الخرسانة"
    if route in {"storage-transfer","damage-adjustment","inventory","shortage-adjustment","overflow-adjustment","orders","exchange-order/new","addition-order/new","manufacturing-order/new","concrete-exchange-order/new"}:
        return "المخازن"
    if route in {"cars","drivers","projects","cementTypes","castingTypes","maxTemperature","concrete-dashboard"}:
        return "الخرسانة"
    return "المبيعات"


def snapshots(screen):
    reports = []
    for tab in screen.get("reportTabs", []):
        if "elements" in tab:
            key = f"report-{tab['index']} · {tab['title']}"
            screen[key] = tab.pop("elements")
            reports.append(key)
    for probe in screen.get("probes", []):
        for phase in ("opened", "escaped"):
            if phase in probe:
                screen[f"box-{probe['index']}-{phase}"] = probe.pop(phase)
    return [k for k in ("early","settled","exchangeSource","afterExchangeSource","dialog","afterEscape","dashboardLate") if k in screen]+[k for k in screen if k.startswith("box-")] + reports


def signature(e):
    return tuple(e.get(k) for k in ("tag","role","type","name","placeholder","label","controlLabel","testId","ariaLabel","field","column","widget","scope","dialog","periodOption","listPage"))


def compare(old, new):
    by_css = {e["css"]:e for e in old}
    counts = [Counter(map(signature, rows)) for rows in (old,new)]
    for item in new:
        item.pop("enabledInBoth", None)
        other = by_css.get(item["css"])
        key = signature(item)
        status = "unmatched"
        if other:
            if not other["unique"] or not item["unique"]:
                status = "duplicate"
            elif signature(other) != key:
                status = "changed-target"
            elif any(key[3:11]) and all(c[key]==1 for c in counts):
                status = "same-signature"
                if (other["strategy"] != "position" and item["strategy"] != "position"
                        and all(e.get("visible") and not e.get("disabled") and not e.get("readonly")
                                for e in (other, item))):
                    item["enabledInBoth"] = True
            else:
                status = "ambiguous"
        item["crossSession"] = status
    return sorted(set(by_css) - {e["css"] for e in new})


runs = sorted((d for d in root.iterdir() if d.is_dir() and ((d/"session.meta").exists() or len(list(d.glob("*.json")))==10)),
              key=lambda d:d.stat().st_mtime)
if len(sys.argv)>1:
    runs=[root/name for name in sys.argv[1:]]
# Before activity tagging, UiScanCommand allowed PUBLIC only.
groups = {}
missing = {}
for run in runs:
    files = sorted(run.glob("*.json"))
    meta = run/"session.meta"
    if meta.exists():
        plan = json.loads(meta.read_text(encoding="utf8"))
        expected = set(plan["routes"]) - set(plan["missing"])
        if not expected or {r.replace("/", "-")+".json" for r in expected} != {f.name for f in files}:
            raise ValueError("Incomplete route inventory " + run.name)
        missing[run] = plan["missing"]
    elif len(files) != 10:
        raise ValueError("Incomplete session " + run.name)
    identities = set()
    for file in files:
        raw = json.loads(file.read_text(encoding="utf8"))
        identities.add((raw.get("activity", "PUBLIC"), raw.get("blockEnabled", False)))
    if len(identities) != 1:
        raise ValueError("Mixed activities or settings in " + run.name)
    key, block = identities.pop()
    if key == "CONCRETE" and not meta.exists():
        continue
    if meta.exists() and key != plan["activity"]:
        raise ValueError("Activity mismatch")
    if block and (not meta.exists() or plan.get("scope") != "block"):
        raise ValueError("Block session requires a dedicated scope")
    scope = plan.get("scope", "sales") if meta.exists() else "sales"
    subset = tuple(sorted(plan["routes"])) if scope == "block" else ()
    groups.setdefault((key, scope, subset), []).append(run)
for (activity, scope, subset), pair in groups.items():
    if len(pair) < 2 or pair[-1].resolve() == pair[-2].resolve():
        if len(sys.argv) > 1:
            raise ValueError("Two independent sessions per activity required")
        print("Waiting for second session", activity)
        continue
    if {f.name for f in pair[-1].glob("*.json")} != {f.name for f in pair[-2].glob("*.json")}:
        raise ValueError("Session route sets differ for " + activity)
    for path in sorted(pair[-1].glob("*.json")):
        screen = json.loads(path.read_text(encoding="utf8"))
        old = json.loads((pair[-2]/path.name).read_text(encoding="utf8"))
        if old["route"]!=screen["route"] or old["utc"]==screen["utc"]:
            raise ValueError("Different routes or duplicate session")
        if scope == "block":
            if activity != "CONCRETE" or any(d.get("blockEnabled") is not True for d in (screen, old)):
                raise ValueError("Both captures must confirm the Concrete block setting")
            screen["activity"] = "CONCRETE_BLOCK"
        else:
            screen["activity"] = activity
        screen["section"] = section(screen["route"])
        screen["missingMenuLinks"] = missing.get(pair[-1], [])
        screen["baselineUtc"]=old["utc"]
        screen["sessions"]=[d.name for d in pair[-2:]]
        states=snapshots(screen)
        baseline=snapshots(old)
        screen["baselineOnlyStates"]=sorted(set(baseline)-set(states))
        screen["baselineOnlyCss"]={}
        screen["baselineProbes"]=old.get("probes",[])
        previous = {}
        for key in states:
            if key.startswith("box-") and key.endswith("-opened"):
                previous={e["css"]:{a:b for a,b in e.items() if a not in ("change","crossSession","enabledInBoth")} for e in screen["settled"] if e["visible"] and ("expanded" in e or e.get("role") in ("option","listbox"))}
            current = {e["css"]: e for e in screen[key]}
            duplicates = [e["css"] for e in screen[key] if not e.get("unique")]
            if len(current)!=len(screen[key]):
                raise ValueError("Duplicate or invalid locator in "+key)
            screen.setdefault("duplicateLocators", {})[key] = duplicates
            for css, item in current.items():
                if previous and item != previous.get(css):
                    item["change"] = "changed" if css in previous else "added"
            screen[key + "Removed"] = list(previous.keys() - current.keys())
            previous = {k: {a:b for a,b in v.items() if a not in ("change","crossSession","enabledInBoth")} for k,v in current.items()}
            screen["baselineOnlyCss"][key]=compare(old.get(key,[]),screen[key])
        screen["states"] = states
        screen["comparison"]={k:dict(Counter(x["crossSession"] for x in screen[k])) for k in states}
        screen["baselineHeadings"]=old.get("headings",[])
        screen["baselineUnique"]=all(x["unique"] for k in baseline for x in old[k])
        screen["baselineCount"]={k:len(old[k]) for k in baseline}
        screen["duplicateLocators"] = screen.get("duplicateLocators", {})
        screen["duplicateCount"] = sum(len(v) for v in screen["duplicateLocators"].values())
        for probe in screen.get("probes",[]):
            prefix=f"box-{probe['index']}-"
            for phase in ("opened","escaped"):
                if prefix+phase in screen:
                    probe[phase+"Expanded"]=sum(e.get("expanded")=="true" for e in screen[prefix+phase])
                    probe[phase+"Options"]=sum(e.get("role")=="option" for e in screen[prefix+phase])
        screens.append(screen)
        print(screen["route"], len(screen["settled"]), screen["utc"])
# Supplemental scans can revisit report pages. Keep the newest compared pair per route.
latest = {}
for screen in sorted(screens, key=lambda x: x["utc"]):
    latest[screen["activity"], screen["route"]] = screen
screens = list(latest.values())
available = {(s["activity"], s["route"]) for s in screens}
for s in screens:
    s["missingMenuLinks"] = [r for r in s["missingMenuLinks"] if (s["activity"], r) not in available]
if not screens:
    raise ValueError("No comparable sessions")
candidates = [{"activity":s["activity"], "section":s["section"], "route":s["route"], "state":k, "css":e["css"], "strategy":e["strategy"],
               "signature":signature(e), "sessions":s["sessions"]}
              for s in screens for k in s["states"] if k!="early" for e in s[k]
              if e["crossSession"]=="same-signature" and e["strategy"]!="position"
              and e.get("enabledInBoth") and e["tag"] in ("input","button","textarea","select","a")]
(out/"verified-controls.json").write_text(json.dumps(candidates, ensure_ascii=False, indent=2), encoding="utf8")
data = json.dumps(screens, ensure_ascii=False, separators=(",", ":"))
(out/"sales.json").write_text(data, encoding="utf8")
html = """<!doctype html><html lang=ar dir=rtl><meta charset=utf-8>
<title>فحص المبيعات</title><style>
body{font:16px/1.7 Tahoma;background:#eef4f7;color:#16374b;margin:3%}
h1{margin-bottom:0}p{max-width:100ch}#scopeInfo{color:#095965;font-weight:bold}
select,input{border-radius:6px;max-width:100%;margin:4px 0}label{display:inline-block}
#activityFilter,#sectionFilter{font-weight:bold;color:#095965}
td{overflow-wrap:anywhere}tr:nth-child(even) td{background:#f7fbfc}
select,input,td,th{padding:10px;border:1px solid #dbe6eb;background:white}
table{width:100%;border-collapse:collapse}th{position:sticky;top:0;background:#095965;color:white}
td:last-child{direction:ltr;overflow-wrap:anywhere;font:13px monospace;width:48%}
</style><h1>فحص شاشات الأنشطة</h1>
<p>مقارنة جلستين. same-signature يعني تطابق المحدد وبصمة وصفية فريدة. ambiguous يعني أن الهوية غير مؤكدة. changed-target يعني اختلاف البصمة. حالات القوائم تعرض العناصر التفاعلية المرتبطة بالتوسيع والخيارات فقط. المحددات الموضعية قد تتغير عند إعادة ترتيب الصفوف. التغيّر مقارنة بالمحدد نفسه في اللقطة السابقة. الظهور حسب تنسيق الصفحة ولا يضمن إمكانية النقر.</p>
<p id=scopeInfo></p><p id=scanNote></p><label>النشاط <select id=activityFilter></select></label> <label>القسم <select id=sectionFilter></select></label> <select id=s aria-label="الشاشة"></select> <label>الحالة أو التقرير <select id=t aria-label="حالة الشاشة"></select></label> <select id=filterBy><option value="">جميع المحددات</option><option>same-signature</option><option>ambiguous</option><option>changed-target</option><option>unmatched</option></select> <input placeholder="بحث في كل الخصائص" id=q>
<label><input type=checkbox id=c>التغييرات فقط</label><p id=n></p>
<table><thead><tr><th>العنصر<th>الحالة<th>التغيّر<th>بين الجلستين<th>CSS</thead><tbody id=b></tbody></table>
<script>const allScreens=DATA;let data=[];
function show(){let d=data[s.selectedIndex],k=t.value,a=d[k].filter(x=>(!filterBy.value||x.crossSession===filterBy.value)&&(!c.checked||x.change)&&JSON.stringify(x).toLowerCase().includes(q.value.toLowerCase()));
n.textContent=(d.headings?.[0]||d.route)+' · '+d.utc+' · بصمة فريدة '+(d.comparison[k]['same-signature']||0)+' · هوية غير محسومة '+(d.comparison[k].ambiguous||0)+' · اختلاف أو غياب '+((d.comparison[k]['changed-target']||0)+(d.comparison[k].unmatched||0))+' · '+a.length+' / '+d[k].length+' · محددات مكررة 0 · اختفى '+d[k+'Removed'].length;
const noPopup=(d.probes||[]).some(p=>p.status==='query-no-popup');
scanNote.textContent=noPopup?'لم تظهر قائمة اقتراحات عند تجربة البحث. لم يتم اختيار صنف.':
 d.exchangeSource?'راجع حالة «بعد اختيار أذونات الصرف» لعرض عناصر نافذة اختيار الأذونات.':'';
b.replaceChildren();for(let x of a){let r=b.insertRow();r.title=JSON.stringify(x);
for(let v of [[x.tag,x.role,x.label,x.placeholder,x.name,x.controlLabel,x.field,x.column,x.widget,x.scope,x.dialog?'داخل نافذة':'',x.periodOption?'فترة مخصصة':''].filter(Boolean).join(' '),[x.visible?'ظاهر':'مخفي',x.disabled?'معطّل':'',x.readonly?'قراءة فقط':'',x.required?'مطلوب':'',x.expanded,x.checked,x.rowCount!=null?'صفوف البيانات '+x.rowCount:'',x.keyedRows?'معرّفات صفوف':'',x.listPage===false?'خارج ps-list-page':''].join(' '),x.change||'',x.crossSession,[x.css,x.proxyCss?'عنصر التفاعل '+x.proxyCss:''].filter(Boolean).join(' · ')])r.insertCell().textContent=v}}
const stateNames={exchangeSource:'بعد اختيار أذونات الصرف',afterExchangeSource:'بعد إغلاق اختيار الأذونات',settled:'بعد التحميل',early:'بداية التحميل',dialog:'النافذة المفتوحة',afterEscape:'بعد الإغلاق',dashboardLate:'بعد تحميل الرسم'};
function pick(){t.replaceChildren();for(let k of data[s.selectedIndex].states)t.add(new Option(k.startsWith('report-')?k.split(' · ').slice(1).join(' · '):(stateNames[k]||k),k));t.value='settled';show()}
const routeNames={'sales-order/new':'أمر بيع','underReview/new':'تحت الإجراء العادي','exchange-order/new':'إذن صرف','manufacturing-order/new':'إذن تصنيع','addition-order/new':'إذن استلام'};
const labels={PUBLIC:'العام',CONCRETE:'الخرسانة',CONCRETE_BLOCK:'الخرسانة مع البلوك',CONSTRUCTION:'المقاولات',RESTAURANT:'المطاعم',CAR_SHOWROOM:'معارض السيارات'};
for(const key of new Set(allScreens.map(d=>d.activity)))activityFilter.add(new Option(labels[key]||key,key));
if(allScreens.some(d=>d.activity==='CAR_SHOWROOM'))activityFilter.value='CAR_SHOWROOM';
else if(allScreens.some(d=>d.activity==='CONCRETE_BLOCK'))activityFilter.value='CONCRETE_BLOCK';
else if(allScreens.some(d=>d.activity==='CONCRETE'))activityFilter.value='CONCRETE';
function changeActivity(){
 const sections=new Set(allScreens.filter(d=>d.activity===activityFilter.value).map(d=>d.section));
 sectionFilter.replaceChildren(new Option('كل الأقسام',''));
 for(const name of sections)sectionFilter.add(new Option(name,name));
 changeSection()
}
function changeSection(){
 const route=s.value||(activityFilter.value.startsWith('CONCRETE')?'concrete-sales-invoice/new':'invoice/new');
 const activityScreens=allScreens.filter(d=>d.activity===activityFilter.value);
 data=activityScreens.filter(d=>!sectionFilter.value||d.section===sectionFilter.value);
 const absent=[...new Set(activityScreens.flatMap(d=>d.missingMenuLinks))].filter(r=>!activityScreens.some(d=>d.route===r));
 scopeInfo.textContent='عدد الشاشات المعروضة '+data.length+' من '+activityScreens.length+(absent.length?' · روابط لم تظهر في قائمة النشاط — '+absent.map(r=>routeNames[r]||r).join('، '):'');
 s.replaceChildren();
 for(const d of data)s.add(new Option((d.headings?.[0]||d.route)+" · "+d.route,d.route));
 if(data.some(d=>d.route===route))s.value=route;
 pick()
}
sectionFilter.onchange=changeSection;activityFilter.onchange=changeActivity;s.onchange=pick;filterBy.onchange=t.onchange=c.onchange=q.oninput=show;changeActivity()</script></html>"""
(out/"sales.html").write_text(html.replace("DATA",data.replace("<",r"\u003c")),encoding="utf8")
