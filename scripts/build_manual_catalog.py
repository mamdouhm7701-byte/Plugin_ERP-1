"""Build the extensible manual case catalogue from actual suite selections and Arabic narratives."""
import json, re, hashlib, csv, zipfile, shutil, os
import xml.etree.ElementTree as ET
from datetime import datetime, timedelta
from pathlib import Path
ROOT = Path(__file__).resolve().parents[1]
OUT = Path(os.environ.get("ERP_MANUAL_OUTPUT", str(ROOT / "outputs/erp-manual-20261102")))
OUT.mkdir(parents=True, exist_ok=True)
def read(p): return json.loads(p.read_text(encoding="utf-8-sig"))
def write(p,v): p.write_text(json.dumps(v, ensure_ascii=False, indent=2)+"\n",encoding="utf-8")
# Retain editable execution fields by stable case ID before refreshing the workbook.
progress_path=OUT/"manual-progress.json"
progress=read(progress_path) if progress_path.exists() else {}
book=OUT/"ERP_Manual_Execution_AR.xlsx"
if book.exists():
 ns={"s":"http://schemas.openxmlformats.org/spreadsheetml/2006/main"}
 with zipfile.ZipFile(book) as z:
  shared=[]
  if "xl/sharedStrings.xml" in z.namelist():shared=["".join(n.itertext()) for n in ET.fromstring(z.read("xl/sharedStrings.xml"))]
  styles=ET.fromstring(z.read("xl/styles.xml"))
  custom={int(n.attrib["numFmtId"]):n.attrib["formatCode"] for n in styles.findall("s:numFmts/s:numFmt",ns)}
  date_styles=set()
  for i,x in enumerate(styles.findall("s:cellXfs/s:xf",ns)):
   fmt=int(x.attrib.get("numFmtId",0));code=re.sub(r'"[^"]*"|\\.',"",custom.get(fmt,""))
   if fmt in range(14,23) or re.search(r"[dy]",code,re.I):date_styles.add(i)
  def cell_value(c):
   if c.attrib.get("t")=="inlineStr":return "".join(c.find("s:is",ns).itertext())
   v=c.find("s:v",ns)
   if v is None:return ""
   if c.attrib.get("t")=="s":return shared[int(v.text)]
   if int(c.attrib.get("s",0)) in date_styles and re.fullmatch(r"[0-9]+(?:\.[0-9]+)?",v.text or ""):
    return (datetime(1899,12,30)+timedelta(days=float(v.text))).date().isoformat()
   return v.text or ""
  for name in z.namelist():
   if not re.fullmatch(r"xl/worksheets/sheet\d+\.xml",name):continue
   for row in ET.fromstring(z.read(name)).findall(".//s:sheetData/s:row",ns):
    values={re.sub(r"\d+","",c.attrib["r"]):cell_value(c) for c in row}
    key=values.get("A","")
    if not re.fullmatch(r"ERP-\d+",key):continue
    fields={k:values.get(col,"") for k,col in zip(("status","actual","tester","date","branch","year","defect"),("M","N","O","P","Q","R","S"))}
    if fields["status"]!="لم يُنفذ" or any(fields[k] for k in fields if k!="status"):
     progress[key]=fields
    else:
     progress.pop(key,None)
 if book.exists():
  backup=OUT/"execution-backups";backup.mkdir(exist_ok=True)
  shutil.copy2(book,backup/(datetime.now().strftime("%Y%m%d-%H%M%S")+".xlsx"))
write(progress_path,progress)
descriptions={}
for name in ("master","transactions","remaining","business","supplement"):
 for key,value in read(ROOT/f"src/main/resources/allure-case-descriptions-{name}.json").items(): descriptions.setdefault(key,value)
legacy={c["automationRef"]:c for c in read(ROOT/"outputs/manual-qa-20261025/normalized-cases.json") if c.get("automationRef")}
ids_path=OUT/"case-ids.json"
ids=read(ids_path) if ids_path.exists() else {k:v["id"] for k,v in legacy.items()}
vehicle_cases={k:v for k,v in descriptions.items() if v.get("story")==8637}
for method, item in vehicle_cases.items():
 case_id=item["manualId"]
 if ids.get(method,case_id)!=case_id or any(k!=method and v==case_id for k,v in ids.items()):
  raise ValueError("Conflicting vehicle case "+case_id)
 ids[method]=case_id
from test_branch_review_manual import merge_test_review
from concrete_manual import CAR_MAINTENANCE, merge_concrete
reservation_cases={k:v for k,v in descriptions.items() if k.startswith("Invoice.ConcreteReservationDeliveryTest#")}
# Preserve the existing IDs and execution history when a known 8630 case gains automation.
previous_reservations={"CR-8630-01":"Invoice.ConcreteReservationDeliveryTest#deliveryDateReplacesExpiryOnReservation"}
filter_cases=read(ROOT/"docs/sales/concrete-reservation-filters.json")
for row in filter_cases:
 key=row["id"]
 previous_reservations[key]="Manual.ConcreteReservations#"+key
 matches=[item for item in reservation_cases.values() if item["manualId"]==key]
 if len(matches)!=1 or any(matches[0][field]!=row[field] for field in ("title","data","steps","expected")):
  raise ValueError("Reservation automation does not match manual case "+key)
for method, item in reservation_cases.items():
 case_id=item["manualId"]
 old=previous_reservations.get(case_id)
 if old and ids.get(old)==case_id:
  del ids[old]
 if ids.get(method,case_id)!=case_id or any(k!=method and v==case_id for k,v in ids.items()):
  raise ValueError("Conflicting reservation case "+case_id)
 ids[method]=case_id
for method, case_id in CAR_MAINTENANCE.items():
 if ids.get(method,case_id)!=case_id or any(k!=method and v==case_id for k,v in ids.items()):
  raise ValueError("Conflicting maintenance case "+case_id)
 ids[method]=case_id
review_rows=[]
merge_test_review(review_rows,ids)
# The saved inventory can predate the current regression XML. Curated rows take precedence.
curated=read(ROOT/"docs/purchases/manual-purchases-ar.json")+read(ROOT/"docs/testing/manual-posting-cases.json")
return_cases=read(ROOT/"docs/testing/manual-sales-return-8625.json")
curated.extend(return_cases)
curated.extend(read(ROOT/"docs/testing/manual-vehicle-orders.json"))
period_cases=read(ROOT/"docs/testing/manual-closed-period-8653.json")
curated.extend(period_cases)
app_cases=read(ROOT/"docs/testing/manual-customer-app-8503.json")
curated.extend(app_cases)
previous=read(OUT/"cases.json")["cases"] if (OUT/"cases.json").exists() else []
for row in curated:
 key=row["source"]
 if ids.get(key,row["id"])!=row["id"] or any(other!=key and value==row["id"] for other,value in ids.items()):
  raise ValueError("Conflicting source for "+row["id"])
 ids[key]=row["id"]
used=set(ids.values());number=max([int(x.split("-")[-1]) for x in used if re.fullmatch(r"ERP-\d+",x)]+[0])
period_methods={row["source"] for row in period_cases+app_cases+return_cases}
selections={}
for suite in read(ROOT/"target/documentation-suite-inventory.json"):
 file=suite["file"]
 if any(x in file for x in ("ci-testng","/internal/","/legacy/","fixture-lifecycle","refactor")): continue
 for key in suite.get("cases",[]):
  cls=key.split("#")[0]
  if key in period_methods:continue
  if cls=="CoverageTest.TestBranchPolicyReviewTest" or cls.startswith("ReportSmoke."):continue
  if cls.startswith(("TestSupport.","SuiteSupport.")):continue
  if cls.startswith("Plugin_ERP.") and not cls.startswith("Plugin_ERP.Tests."):continue
  selections.setdefault(key,[]).append(file.split("/")[-1])
# Parameterized and review methods already represented by hand-authored business rows.
from activity_reports_manual import AUTOMATION as report_methods
from public_activity_manual import MAP as public_map
linked=set(report_methods.values())|{v[0] for v in public_map.values()}
linked.update(v["method"] for v in read(ROOT/"docs/testing/manual-review-links.json").values())
linked.add("Invoice.AccountPostingTest#toggleOnlyWithoutPosting")
from car_showroom_manual import AUTOMATION as showroom_methods
linked.update(showroom_methods.values())
regression=ET.parse(ROOT/"src/test/resources/regression-testng.xml")
for cls in regression.iter("class"):
 for include in cls.iter("include"):
  key=cls.attrib["name"]+"#"+include.attrib["name"]
  if key in period_methods:continue
  if key in linked and key not in ids:
   selections.pop(key,None)
   continue
  files=selections.setdefault(key,[])
  if "regression-testng.xml" not in files: files.append("regression-testng.xml")
modules={"SuiteSupport":"الإعدادات والصلاحيات","Invoice":"المبيعات","StoreTest":"المخازن","FinancialMovementsTest":"الحركات المالية","Purches":"المشتريات","HumanResourcesTest":"شؤون الموظفين","ProductsTest":"الأصناف","DealerModelTest":"المتعاملون","CoverageTest":"الإعدادات والصلاحيات","SpecialSalesTest":"المبيعات المتخصصة","GenralAccountantTest":"الحسابات العامة","Plugin_ERP":"البيانات الأساسية"}
sources={}
for p in (ROOT/"src/test/java").rglob("*.java"):
 text=p.read_text(encoding="utf-8-sig");m=re.search(r"package\s+([\w.]+);",text)
 if m:sources[m[1]+"."+p.stem]=(p,text)
def narrative(key):
 if key in descriptions:return descriptions[key]
 cls,method=key.split("#");seen=set()
 while cls in sources and cls not in seen:
  seen.add(cls);text=sources[cls][1];m=re.search(r"\bextends\s+([\w.]+)",text)
  if not m:break
  parent=m[1];cls=parent if "." in parent else cls.rsplit(".",1)[0]+"."+parent
  if cls+"#"+method in descriptions:return descriptions[cls+"#"+method]
 return None
screen_names={}
for row in read(ROOT/"outputs/manual-qa-20261025/automation-inventory.json"):
 if row.get("screen"):screen_names.setdefault(row["className"],row["screen"])
for row in csv.DictReader((ROOT/"docs/testing/SCREEN_DEPTH_AUDIT.csv").open(encoding="utf-8-sig")):
 for cls in row["classes_found"].split(";"):
  if cls.strip():screen_names.setdefault(cls.strip(),row["screen"])
screen_names.update({"Invoice.ReservationProgressReportContentTest":"تقرير الحجوزات والمنفذ منها","StoreTest.InventoryReportContentTest":"تقرير الجرد","Invoice.ItemBarcodeReportContentTest":"تقرير باركود الأصناف","Invoice.CreditLimitReportContentTest":"تقرير تجاوز الحد الائتماني","Invoice.PlanningProgressReportContentTest":"تقارير تقدم عرض السعر وأمر البيع","GenralAccountantTest.VoucherReportContentTest":"تقرير القيود اليومية","StoreTest.ExchangeTransferReportContentTest":"تقارير جهات الصرف والتحويل المخزني","StoreTest.WarehouseReportContentTest":"تقارير أذون الاستلام والتالف","Invoice.SalesRelatedReportContentTest":"تقارير المبيعات والعميل والدفع والدين","Invoice.MainLedgerReportContentTest":"كشف الأستاذ بالرئيسي","Invoice.CustomerMonthlySalesContentTest":"مبيعات العملاء بالشهور","Invoice.SalesTaxReportContentTest":"تقرير الضرائب","Invoice.ItemThresholdReportContentTest":"تقارير الأصناف والحد الأدنى","FinancialMovementsTest.AllocationReportContentTest":"تقارير السندات والفواتير المخصصة","FinancialMovementsTest.TransferBalanceReportContentTest":"تقارير الخزن والبنوك والتحويلات","DealerModelTest.RouteReportContentTest":"تقرير خطوط السير","HumanResourcesTest.HrAdjustmentLifecycleTest":"الاستحقاقات والاستقطاعات"})
issues={}
for issue in read(ROOT/"src/main/resources/issue-register.json"):
 if issue.get("confirmed") and issue.get("state")=="OPEN":
  kind={"APPLICATION_DEFECT":"عيب تطبيق","TEST_DEFECT":"عيب اختبار","ENVIRONMENT":"مشكلة بيئة"}.get(issue.get("kind"),"تصنيف يحتاج مراجعة")
  issues.setdefault(issue.get("method",""),[]).append(issue["id"]+" ("+kind+")")
cases=[];gaps=[]
for key,suites in sorted(selections.items()):
 if key not in ids:
  number+=1
  while f"ERP-{number:04d}" in used:number+=1
  ids[key]=f"ERP-{number:04d}";used.add(ids[key])
 old=legacy.get(key,{});d=narrative(key);cls,method=key.split("#")
 if not d and not old:gaps.append(key)
 known_issues=issues.get(key.replace("#","."),[])
 steps=d.get("steps",[]) if d else old.get("steps",[])
 if isinstance(steps,list):steps="\n".join(f"{i+1}. {s}" for i,s in enumerate(steps))
 group=modules.get(cls.split(".")[0],"أخرى")
 cases.append(dict(id=ids[key],screen=old.get("screen") or screen_names.get(cls) or group,title=(d or {}).get("title") or old.get("title") or "وصف الحالة يحتاج استكمالًا",group=group,type=old.get("type","حالة وظيفية"),priority=old.get("priority","غير محددة"),pre=(d or {}).get("preconditions") or old.get("preconditions", "تحتاج متطلبات هذه الحالة إلى استكمال من مصدرها قبل التنفيذ."),data=(d or {}).get("data") or old.get("data","راجع وصف الحالة قبل التنفيذ."),steps=steps or "وصف الخطوات غير مكتمل؛ لا تنفذ الحالة اعتمادًا على اسمها فقط.",expected=(d or {}).get("expected") or old.get("expected","تحتاج النتيجة المتوقعة إلى استكمال قبل التنفيذ."),cleanup=old.get("cleanup") or "نظّف بيانات التجربة المملوكة فقط، المستندات قبل مراجعها. احتفظ بالسجلات المقفولة في فرع المراجعة المخصص ولا تحذفها.",reason=("مشكلات مفتوحة مرتبطة بهذه الحالة وتصنيفها المسجل: "+"، ".join(known_issues)+". لا تعتبر الحالة ناجحة بسبب كون العيب معروفًا. " if known_issues else "")+"سجّل رقم الخطوة والقيمة المتوقعة والفعلية وصورة الدليل. صنّف السبب بعد المراجعة: عيب تطبيق، عيب اختبار، مشكلة بيئة، أو حالة لم تنفذ.",scope="شؤون الموظفين — تشغيل مستقل" if group=="شؤون الموظفين" else "الحالات الحالية — تغطية مستمرة",status="لم يُنفذ",auto="مرتبطة بالأتمتة؛ راجع دليل الجولة المحددة. لا تعني نجاحًا آليًا أو تنفيذًا يدويًا.",source=key,reference=key,suites=suites,descriptionStatus="موصوفة" if d or old else "تحتاج استكمال وصف"))
cases.extend(curated)
merge_concrete(cases, ids)
from car_showroom_manual import merge_carshowroom
merge_carshowroom(cases, ids)
from activity_reports_manual import merge_activity_reports
merge_activity_reports(cases, ids)
from public_activity_manual import merge_public_activity
merge_public_activity(cases, ids)
merge_test_review(cases, ids)
for case in cases:
 if case["source"] in reservation_cases:
  item=reservation_cases[case["source"]]
  case.update(screen=item["screen"],activity="الخرسانة",priority="عالية",
              section="تقارير الخرسانة" if item["screen"].startswith("تقرير") else "المبيعات",
              reference="Azure 8630 • "+case["source"],scope="معايير القبول "+item["criteria"],
              cleanup="احتفظ بفرع الاختبار وبيانات الحجز والتسليم للمراجعة دون حذف.")
  if "concrete-reservation-delivery-testng.xml" not in case["suites"]:
   case["suites"].append("concrete-reservation-delivery-testng.xml")
 if case["source"] in vehicle_cases:
  case.update(screen=vehicle_cases[case["source"]]["screen"],group="المخازن",section="المخازن",
              activity="جميع الأنشطة",priority="عالية",reference="Azure 8637 • "+case["source"])
 elif case["id"]=="ERP-1467":
  case.update(reference="Azure 8637 / 8666 • "+case["source"])
# Preserve saved manual-only/history rows and progress. A removed method is not current coverage.
current={c["id"]:c for c in cases}
for row in previous:
 if row["id"] in current and row["source"]==previous_reservations.get(row["id"]):
  target=current[row["id"]]["source"]
  if target in reservation_cases and ids.get(target)==row["id"]:
   row=dict(row,source=target)
 if row["id"] not in current:
  if ids.get(row["source"])!=row["id"]: raise ValueError("Unverified historical ID "+row["id"])
  cases.append(dict(row,auto="مرجع سابق خارج الحصر الحالي. يلزم التحقق من مسار التشغيل قبل التنفيذ.",suites=[]))
 elif current[row["id"]]["source"]!=row["source"]:
  raise ValueError("Manual source changed for "+row["id"])
 else:
  for k in ("status","actual","tester","date","branch","year","defect"):
   if k in row:current[row["id"]][k]=row[k]
if len({c["id"] for c in cases})!=len(cases): raise ValueError("Duplicate manual IDs")
brief=read(ROOT/"scripts/manual_coverage_brief.json")
brief["modules"]=[dict(group=g,count=sum(c["group"]==g for c in cases),**brief["moduleDescriptions"].get(g,{})) for g in dict.fromkeys(c["group"] for c in cases)]
brief.pop("moduleDescriptions",None)
brief["suiteCounts"]={s["file"].split("/")[-1]:len(set(s.get("cases",[]))) for s in read(ROOT/"target/documentation-suite-inventory.json") if s["file"] in ["src/test/resources/"+x+"-testng.xml" for x in ("smoke","sanity","e2e","regression")]}
write(ids_path,ids);write(OUT/"cases.json",dict(cases=cases,coverageBrief=brief,generatedDate=datetime.now().date().isoformat(),support={"بيانات الاختبار":[{"القاعدة":"استخدم أسماء QA_MAN مع رقم الحالة والتاريخ، وفرع تجربة مصرحًا به."},{"القاعدة":"النتائج المانويل تبدأ لم يُنفذ؛ النتائج المسجلة سابقًا محفوظة. النطاق لا يثبت اكتمال كل الشاشات أو الفلاتر."},{"القاعدة":"حالات البيانات المتكررة تمثل عائلة حالات؛ راجع معطيات كل تكرار قبل التنفيذ."}]},automated=sum(not c["auto"].startswith(("يدوية فقط","مرجع سابق")) for c in cases),descriptionGaps=gaps))
write(OUT/"catalog-validation.json",dict(cases=len(cases),uniqueIds=len(set(c["id"] for c in cases)),descriptionGaps=gaps,groups={g:sum(c["group"]==g for c in cases) for g in modules.values()},manualExecuted=sum(progress.get(c["id"],{}).get("status",c["status"]) in ("ناجح","فاشل") for c in cases)))
print(json.dumps(dict(cases=len(cases),descriptionGaps=len(gaps)),ensure_ascii=False))
lines=["# ملخص تغطية المشروع", "", "تاريخ التحديث: "+datetime.now().date().isoformat(), "", f"يضم الدليل {len(cases)} حالة أو عائلة حالات فريدة: {sum(c['group']!='شؤون الموظفين' for c in cases)} للـERP، و{sum(c['group']=='شؤون الموظفين' for c in cases)} لشؤون الموظفين في نطاق مستقل.", "", brief["meaning"], "", "| القسم | عدد الحالات | التغطية الحالية | المتبقي |", "| --- | ---: | --- | --- |"]
lines += [f"| {m['group']} | {m['count']} | {m['covered']} | {m['remaining']} |" for m in brief['modules']]
lines += ["", "## دليل التشغيل", "", brief['evidence'], "", "## حدود التغطية", ""]+["- "+v for v in brief['limits']]
lines += ["", "## أعداد ملفات التشغيل", "", "الأعداد متداخلة، ولا تعني أن كل الحالات تُشغل في كل نشاط أو أنها نجحت.", ""]+[f"- `{k}`: {v} حالة أو عائلة حالات." for k,v in brief['suiteCounts'].items()]
lines += ["", "## استخدام الملفات", "", "افتح Excel ثم «ملخص التغطية» و«متابعة التنفيذ»، أو افتح قسم «ملخص تغطية المشروع» في HTML. كل حالة لها رقم ثابت ومتطلبات وبيانات وخطوات ونتيجة متوقعة وتنظيف ومرجع المشروع. خانات التنفيذ منفصلة عن نتيجة الأتمتة.", "", "حفظ نتائج HTML مستقل عن Excel. صدّر تقدم HTML إلى JSON قبل نقل الملف. يحتفظ تحديث Excel بخانات التنفيذ حسب رقم الحالة، ولا يحوّل نجاح الأتمتة إلى نجاح مانويل."]
(OUT/"COVERAGE_BRIEF_AR.md").write_text("\n".join(lines)+"\n",encoding="utf-8")
