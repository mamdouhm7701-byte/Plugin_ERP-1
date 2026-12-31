"""Merge concrete manual checks by stable ID without rebuilding unrelated suite selections."""
import json
from pathlib import Path

ROOT = Path(__file__).resolve().parents[1]

CAR_MAINTENANCE = {
    "CoverageTest.ConcreteCarMaintenanceTest#" + method: "ERP-" + str(number)
    for number, method in {
        1979: "irregularDaysKeepTheirOwnTimesAndNotes",
        1980: "completionAndReversalAffectOnlyTheChosenTime",
        1981: "nextMonthAppearsBelowTheSavedPriorMonth",
        1982: "missingDateCannotAppendAnIncompleteAppointment",
        1983: "editingCompletedAppointmentKeepsStatusAndOtherCarUnchanged",
        1984: "ordinaryCarEditorCanScheduleWithoutExtraPermission",
    }.items()
}


def merge_concrete(cases, ids):
    evidence = ROOT / "outputs/ui-sales/coverage.json"
    public = {row[6] for row in json.loads(evidence.read_bytes())["methods"]
              if "invoice-133452" in row[-1]} if evidence.exists() else set()
    for case in cases:
        cls = case["source"].split("#")[0]
        case["section"] = case["group"]
        if cls.startswith(("CoverageTest.Concrete", "CoverageTest.CastingTypes", "CoverageTest.CementTypes", "CoverageTest.MaxTemperatures")):
            case.update(activity="الخرسانة", section="الخرسانة")
            if "CarDetails" in cls:
                case["screen"] = "السيارات"
            if case["source"] in CAR_MAINTENANCE:
                case.update(screen="السيارات", group="البيانات الأساسية",
                            scope="تعريفات الخرسانة — جدولة صيانة السيارات 8633",
                            cleanup="احتفظ بفرع التجربة وبياناته عند اختيار عدم التنظيف.")
                case["suites"] = list(dict.fromkeys([
                    *case["suites"], "concrete-cars-testng.xml", "car-maintenance-8633-testng.xml"
                ]))
            if "DriverEdit" in cls:
                case["screen"] = "السائقين"
            if "MaxTemperatures" in cls:
                case["screen"] = "أقصى درجة حرارة"
        elif cls == "Invoice.ReservationProgressReportContentTest":
            case.update(activity="الخرسانة", section="تقارير الخرسانة")
        elif cls == "Invoice.ConcreteStockJourneyTest":
            delivery = "deliveryConsumes" in case["source"]
            case.update(activity="الخرسانة", section="المخازن" if delivery else "المبيعات",
                        screen="إنشاء تسليم خرسانة" if delivery else "الحجوزات" if "reservationLeaves" in case["source"] else "فاتورة مبيعات خرسانة")
        elif "Restaurant" in cls:
            case["activity"] = "المطاعم"
        elif "CarShowroom" in cls:
            case["activity"] = "معارض السيارات"
        elif case["group"] == "شؤون الموظفين":
            case["activity"] = "شؤون الموظفين"
        elif case["source"].replace("#", ".") in public:
            case["activity"] = "العام"
        elif "النشاط العام" in case["pre"] or "النشاط العام" in case["data"]:
            case["activity"] = "العام"
        else:
            case["activity"] = "غير محدد"

    by_id = {c["id"]: c for c in cases}
    owners = {v:k for k,v in ids.items()}
    for entry in json.loads((ROOT / "docs/sales/concrete-manual.json").read_bytes()):
        key = entry["id"]
        source = "Manual.Concrete#" + key
        if owners.get(key, source) != source or ids.get(source, key) != key:
            raise ValueError("Reserved case ID " + key)
        if key in by_id and by_id[key]["source"] != source:
            raise ValueError("Duplicate manual case " + key)
        ids[source] = key
        section = entry["section"]
        group = {"الخرسانة":"البيانات الأساسية", "تقارير الخرسانة":"المبيعات"}.get(section,section)
        row = dict(entry, group=group, activity="الخرسانة", scope="فحص الخرسانة 2026-12-20",
                   type="حالة وظيفية", priority="غير محددة", status="لم يُنفذ",
                   pre="فرع اختبار بنشاط الخرسانة وصلاحية فتح الشاشة. جهّز بيانات الاختبار في السنة المالية المحددة.",
                   steps="١. افتح شاشة «"+entry["screen"]+"».\n٢. "+entry["steps"][0]+".\n٣. "+entry["steps"][1]+".",
                   cleanup="أغلق النموذج دون حفظ وألغِ التصفية. احتفظ بالمستندات المرجعية دون تعديل.",
                   reason="سجّل الخطوة وبيانات المقارنة والنتيجة الفعلية وأرفق دليل الاختلاف.",
                   auto="يدوية فقط", source=source, reference=source, suites=[], descriptionStatus="موصوفة")
        if key in by_id:
            by_id[key].update(row)
        else:
            cases.append(row)
            by_id[key] = row
    merge_block(cases, ids)
    if len({c["id"] for c in cases}) != len(cases):
        raise ValueError("Duplicate case IDs")

def merge_block(cases, ids):
    by_id = {c["id"]: c for c in cases}
    owners = {v: k for k, v in ids.items()}
    for item in json.loads((ROOT / "docs/sales/concrete-block-manual.json").read_bytes()):
        key = item["id"]
        method = item.pop("method")
        ref = "Invoice.ConcreteBlockSystemTest#" + method if method else ""
        source = owners.get(key, "Manual.ConcreteBlock#" + key)
        if source not in {ref, "Manual.ConcreteBlock#" + key} or ids.get(source, key) != key:
            raise ValueError("Conflicting block case " + key)
        ids[source] = key
        settings = item["route"] == "branches"
        pre = ("فرع خرسانة تجريبي معزول وصلاحية إدارة الفروع. سجّل حالة الخيار الأصلية." if settings
               else "فرع خرسانة تجريبي مفعّل به نظام البلوك وصلاحية استخدام الشاشة.")
        row = dict(item, source=source, reference=ref or source, group=item["section"],
                   activity="الخرسانة مع البلوك", scope="فحص نظام البلوك", type="حالة وظيفية",
                   priority="غير محددة", status="لم يُنفذ", pre=pre,
                   steps="١. افتح شاشة «"+item["screen"]+"».\n٢. "+item["steps"][0]+".\n٣. "+item["steps"][1]+".",
                   cleanup="أعد الخيار إلى حالته الأصلية وتحقق من حفظها." if settings else
                           "أغلق النموذج دون حفظ. تحقّق من عدم إنشاء مستند ولا تعدّل الأذونات المرجعية.",
                   reason="سجّل حالة خيار البلوك والخطوة التي ظهر فيها الاختلاف وأرفق دليلًا.",
                   auto=("توجد تغطية مرتبطة؛ راجع حدودها في المرجع." if ref else "يدوية فقط"),
                   suites=[], descriptionStatus="موصوفة")
        if key in by_id:
            current = by_id[key]
            if current["source"] != source:
                raise ValueError("Duplicate block ID " + key)
            row.update(status=current["status"], suites=current["suites"])
            current.update(row)
        else:
            cases.append(row)
            by_id[key] = row
