"""Merge activity-report manual checks and restore reserved analytical report rows."""
import json
from pathlib import Path

ROOT = Path(__file__).resolve().parents[1]
OUT = ROOT / "outputs/erp-manual-20261102"
AUTOMATION = {
    "ERP-1801": "CoverageTest.ActivityReportCatalogueTest#currentActivityReportTabsAreRecordedWithoutPreview",
    "ERP-1802": "CoverageTest.ActivityReportCatalogueTest#concreteReportMenuLinksAreRecordedByActivity",
    "ERP-1803": "CoverageTest.ActivityReportCatalogueTest#directConcreteReportsOutsideConcreteAreRecorded",
    "ERP-1804": "CoverageTest.ActivityReportCatalogueTest#analyticalReportsRouteIsRecordedAfterOpen",
    "ERP-1805": "CoverageTest.ActivityReportCatalogueTest#loyaltyStatementTabIsRecordedWithoutPreview",
    "ERP-1806": "CoverageTest.ActivityReportCatalogueTest#tobaccoTaxTabIsRecordedWithAdditionalTaxSetting",
    "ERP-1807": "CoverageTest.ActivityReportCatalogueTest#analyticalConcreteReportsRecordTabsAndPreviewButtons",
    "ERP-1808": "CoverageTest.ActivityReportCatalogueTest#restaurantDiscountAndTableQrTabsAreRecordedOutsideRestaurant",
}
RESTORE = {
    "ERP-1442": "FinancialMovementsTest.AnalyticalCustomerReportSelectionTest#changingCustomerReplacesPreviouslySelectedCustomer",
    "ERP-1443": "FinancialMovementsTest.AnalyticalCustomerReportSelectionTest#selectedCustomerAndOwnedBranchReachAnalyticalReport",
    "ERP-1448": "GenralAccountantTest.AnalyticalAccountReportSelectionTest#changingAccountReplacesPreviouslySelectedAccount",
    "ERP-1449": "GenralAccountantTest.AnalyticalAccountReportSelectionTest#selectedAccountAndOwnedBranchReachAnalyticalReport",
    "ERP-1455": "Invoice.AnalyticalStockMovementReportContentTest#changingStoreExcludesPreviouslyVisibleSaleWithoutChangingBalances",
    "ERP-1456": "Invoice.AnalyticalStockMovementReportContentTest#stockMovementReportMatchesSavedSaleAndKnownRemainingBalance",
}
SCREENS = {
    "FinancialMovementsTest.AnalyticalCustomerReportSelectionTest": (
        "تقارير العملاء والموردين التحليلية",
        "الحركات المالية",
    ),
    "GenralAccountantTest.AnalyticalAccountReportSelectionTest": (
        "تقارير الحسابات التحليلية",
        "الحسابات العامة",
    ),
    "Invoice.AnalyticalStockMovementReportContentTest": (
        "تقارير الأصناف التحليلية",
        "المبيعات",
    ),
}


def descriptions():
    found = {}
    for name in ("master", "transactions", "remaining", "business", "supplement"):
        found.update(
            json.loads(
                (ROOT / f"src/main/resources/allure-case-descriptions-{name}.json").read_text(
                    encoding="utf-8"
                )
            )
        )
    return found


def numbered(steps):
    if isinstance(steps, list):
        return "\n".join(f"{i + 1}. {step}" for i, step in enumerate(steps))
    return steps


def suite_map():
    found = {}
    path = ROOT / "target/documentation-suite-inventory.json"
    if not path.exists():
        return found
    for suite in json.loads(path.read_text(encoding="utf-8")):
        file = suite["file"]
        if any(x in file for x in ("ci-testng", "/internal/", "/legacy/", "fixture-lifecycle", "refactor")):
            continue
        for key in suite.get("cases", []):
            found.setdefault(key, []).append(file.split("/")[-1])
    return found


def restore_row(case_id, source, narrative, suites):
    cls = source.split("#")[0]
    screen, group = SCREENS[cls]
    steps = numbered(narrative.get("steps", []))
    return dict(
        id=case_id,
        screen=screen,
        title=narrative.get("title") or source,
        group=group,
        type="حالة وظيفية",
        priority="غير محددة",
        pre=narrative.get("preconditions") or "فرع تجربة مصرّح به وصلاحية فتح التقرير.",
        data=narrative.get("data") or "راجع وصف الحالة قبل التنفيذ.",
        steps=steps or "وصف الخطوات غير مكتمل؛ لا تنفذ الحالة اعتمادًا على اسمها فقط.",
        expected=narrative.get("expected") or "تحتاج النتيجة المتوقعة إلى استكمال قبل التنفيذ.",
        cleanup="نظّف بيانات التجربة المملوكة فقط، المستندات قبل مراجعها. احتفظ بالسجلات المقفولة في فرع المراجعة المخصص ولا تحذفها.",
        reason="سجّل رقم الخطوة والقيمة المتوقعة والفعلية وصورة الدليل. صنّف السبب بعد المراجعة: عيب تطبيق، عيب اختبار، مشكلة بيئة، أو حالة لم تنفذ.",
        scope="الحالات الحالية — تغطية مستمرة",
        status="لم يُنفذ",
        auto="مرتبطة بالأتمتة؛ راجع دليل الجولة المحددة. لا تعني نجاحًا آليًا أو تنفيذًا يدويًا.",
        source=source,
        reference=source,
        suites=suites.get(source, []),
        descriptionStatus="موصوفة",
        section=group,
        activity="غير محدد",
    )


def merge_activity_reports(cases, ids):
    texts = descriptions()
    suites = suite_map()
    by_id = {c["id"]: c for c in cases}
    owners = {v: k for k, v in ids.items()}
    for case_id, source in RESTORE.items():
        if owners.get(case_id, source) != source or ids.get(source, case_id) != case_id:
            raise ValueError("Reserved analytical report case " + case_id)
        ids[source] = case_id
        if case_id in by_id:
            if by_id[case_id]["source"] != source:
                raise ValueError("Duplicate analytical report case " + case_id)
            continue
        narrative = texts.get(source)
        if not narrative:
            raise ValueError("Missing analytical report description " + source)
        row = restore_row(case_id, source, narrative, suites)
        cases.append(row)
        by_id[case_id] = row

    for entry in json.loads((ROOT / "docs/sales/activity-reports-manual.json").read_text(encoding="utf-8")):
        key = entry["id"]
        source = "Manual.ActivityReports#" + key
        if owners.get(key, source) != source or ids.get(source, key) != key:
            raise ValueError("Reserved case ID " + key)
        ids[source] = key
        row = dict(
            entry,
            type="حالة وظيفية",
            priority="غير محددة",
            status="لم يُنفذ",
            scope="فحص تقارير الأنشطة 2026-12-24",
            steps="\n".join(f"{i + 1}. {step}." for i, step in enumerate(entry["steps"])),
            reason="سجّل الخطوة والنتيجة الفعلية وأرفق دليل الاختلاف.",
            auto=AUTOMATION[key],
            source=source,
            reference=entry["ar"],
            suites=["activity-report-catalogue-testng.xml", "regression-testng.xml"],
            descriptionStatus="موصوفة",
        )
        if key in by_id:
            if by_id[key]["source"] != source:
                raise ValueError("Duplicate manual case " + key)
            by_id[key].update(row)
        else:
            cases.append(row)
            by_id[key] = row
    if len({c["id"] for c in cases}) != len(cases):
        raise ValueError("Duplicate case IDs")


def apply_current_catalog():
    payload = json.loads((OUT / "cases.json").read_text(encoding="utf-8"))
    ids = json.loads((OUT / "case-ids.json").read_text(encoding="utf-8"))
    before = {c["id"] for c in payload["cases"]}
    merge_activity_reports(payload["cases"], ids)
    brief = payload.get("coverageBrief") or {}
    if brief.get("modules"):
        counts = {}
        for case in payload["cases"]:
            counts[case["group"]] = counts.get(case["group"], 0) + 1
        for module in brief["modules"]:
            if module["group"] in counts:
                module["count"] = counts[module["group"]]
    payload["generatedDate"] = "2026-12-24"
    (OUT / "case-ids.json").write_text(json.dumps(ids, ensure_ascii=False, indent=2) + "\n", encoding="utf-8")
    (OUT / "cases.json").write_text(json.dumps(payload, ensure_ascii=False, indent=2) + "\n", encoding="utf-8")
    added = [c["id"] for c in payload["cases"] if c["id"] not in before]
    print(json.dumps({"cases": len(payload["cases"]), "added": added}, ensure_ascii=False))


if __name__ == "__main__":
    apply_current_catalog()
