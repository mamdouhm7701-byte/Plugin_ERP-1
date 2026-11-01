# شرح الملف: يحصر الشاشات والكلاسات الناقصة ويفصل فحص الوصول عن دليل البيزنس؛ لا يعتبر عدد الاختبارات إثباتًا للتغطية.
import csv
import json
from pathlib import Path

ROOT = Path(__file__).resolve().parents[1]
SOURCE = ROOT / "docs/testing/SCREEN_COVERAGE_2026_10_27.csv"
ACTIVITY = ROOT / "docs/testing/ACTIVITY_SCREEN_COVERAGE.csv"
OUT = ROOT / "docs/testing/SCREEN_DEPTH_AUDIT.csv"
# Verified against each class's current screen/kind, not inferred from its name.
CLASS_ROUTE_CORRECTIONS = {
    **{route: {"remove": set(), "add": {"DealerModelTest.DealerListValuesTest"}}
       for route in ("#/customers", "#/suppliers", "#/agents", "#/dealersClassification", "#/mainDealer")},
    "#/sales-reports": {"remove": set(), "add": {"Invoice.SalesReportContentTest"}},
    "#/Items": {"remove": {"ProductsTest.ProductListTest"}, "add": set()},
    "#/contracts/new": {"remove": set(), "add": {
        "Invoice.ConstructionContractConversionTest",
        "Invoice.ConstructionContractLifecycleTest",
    }},
}


def audit():
    with SOURCE.open(encoding="utf-8-sig", newline="") as stream:
        screens = {row["route"]: row for row in csv.DictReader(stream)}
    with ACTIVITY.open(encoding="utf-8-sig", newline="") as stream:
        activity_rows = list(csv.DictReader(stream))
    for row in activity_rows:
        screens.setdefault(row["route"], {"screen": row["screen"], "route": row["route"], "classes": "", "coverage": "inventory-only"})
    current = {}
    inventory_root = ROOT / "docs/testing/evidence/current-activity-inventory-2026-10-31"
    for file in inventory_root.glob("*.json"):
        if file.name == "summary.json":
            continue
        inventory = json.loads(file.read_text(encoding="utf-8"))
        activity = inventory["branch"]["activityType"]
        for link in inventory["evidence"]["navigationLinks"]:
            route = "#/" + link["route"].removeprefix("#").strip("/")
            screens.setdefault(route, {"screen": link["label"], "route": route, "classes": "", "coverage": "inventory-only"})
            current.setdefault(route, set()).add(activity)
    qualified_lists = {}
    for name in ("receipt-list-values-2026-10-31.json", "payment-list-values-2026-10-31.json", "sales-list-rendered-values-2026-10-31.json", "purchase-list-rendered-values-2026-10-31.json"):
        evidence = json.loads((ROOT / "docs/testing/evidence/business" / name).read_text(encoding="utf-8"))
        if evidence["status"] == "PASSED" and evidence["cleanupVerified"] is True:
            qualified_lists.setdefault(evidence["route"], set()).add(evidence["activity"])
    rows = []
    for route, original in screens.items():
        related = [row for row in activity_rows if row["route"] == route]
        names = set(original.get("classes", "").split(";"))
        for row in related:
            names.update(row.get("existing_test_classes", "").split(";"))
        correction = CLASS_ROUTE_CORRECTIONS.get(route, {"remove": set(), "add": set()})
        misassigned = sorted(names & correction["remove"])
        names.difference_update(correction["remove"])
        names.update(correction["add"])
        names = sorted(name.strip() for name in names if name.strip())
        existing = [name for name in names if (ROOT / "src/test/java" / (name.replace(".", "/") + ".java")).is_file()]
        missing = sorted(set(names) - set(existing))
        access = [name for name in existing if any(word in name for word in ("ScreenAccess", "ReportNavigation", "ReportRequest"))]
        implemented = sorted(set(existing) - set(access))
        live = sorted({row["activity"] for row in related if row.get("activity_business_validation") == "PARTIAL"})
        live = sorted(set(live) | qualified_lists.get(route, set()))
        excluded = "خارج النطاق" in original.get("coverage", "") or route.endswith("-dashboard")
        status = "خارج النطاق السابق" if excluded else "دليل حي جزئي" if live else "كود يحتاج مراجعة عمق وتنفيذ" if implemented else "فتح أو طلب تقرير فقط" if access else "لا يوجد كلاس مثبت في الحصر"
        if route == "#/logs":
            status = "ميزة محذوفة بتأكيد صاحب المشروع"
        report = "report" in route
        required = "صفوف وإجماليات وفلاتر مقابل بيانات معلومة؛ فتح الطباعة وحده لا يكفي" if report else "إضافة وقراءة وتعديل وحذف أو إثبات منعها حسب البيزنس؛ مراجعة بيانات الاستعراض والأثر المالي والمخزني حيث ينطبق"
        rows.append({"screen": original["screen"], "route": route, "status": status,
                     "rendered_list_qualified_activities": "; ".join(sorted(qualified_lists.get(route, set()))),
                     "observed_in_current_activity_menus": "; ".join(sorted(current.get(route, set()))),
                     "classes_found": "; ".join(existing), "stale_class_references": "; ".join(missing),
                     "misassigned_class_references": "; ".join(misassigned),
                     "access_only_classes": "; ".join(access), "partial_live_activities": "; ".join(live),
                     "required_review": required,
                     "list_assertions": "المندوب؛ طريقة الدفع؛ العميل أو المورد؛ القيمة؛ الملاحظات بعد الإضافة والتعديل" if route in ("#/collection-transactions", "#/payment-transactions") else "تحديد أعمدة الشاشة ومطابقتها بالقيم المدخلة، لا بقيم API المتوقعة من نفس التطبيق",
                     "qualification": "الحصر الساكن لا يثبت النجاح الحي أو اكتمال البيزنس"})
    return sorted(rows, key=lambda row: row["route"])


if __name__ == "__main__":
    rows = audit()
    with OUT.open("w", encoding="utf-8-sig", newline="") as stream:
        writer = csv.DictWriter(stream, fieldnames=list(rows[0]))
        writer.writeheader()
        writer.writerows(rows)
    print(json.dumps({"screens": len(rows), "states": {state: sum(row["status"] == state for row in rows) for state in sorted({row["status"] for row in rows})}}, ensure_ascii=False))
