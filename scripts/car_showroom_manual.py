"""Merge CarShowroom manual checks by stable ID without rebuilding unrelated cases."""
import json
from pathlib import Path

ROOT = Path(__file__).resolve().parents[1]
RESERVED = {
    f"ERP-{n}"
    for n in list(range(1366, 1386)) + [1405] + list(range(1419, 1433)) + list(range(1460, 1464))
}
SCREENS = {
    "CoverageTest.CarShowroomCatalogueTest": "معرض السيارات",
    "CoverageTest.CarShowroomDocumentColumnsTest": "مستندات المعرض",
    "CoverageTest.CarTypesCoverageTest": "انواع السيارات",
    "CoverageTest.CarTypesListValuesTest": "انواع السيارات",
    "CoverageTest.TaxTypesCoverageTest": "الضرائب",
    "CoverageTest.TaxTypesListValuesTest": "الضرائب",
    "CoverageTest.PermissionsCoverageTest": "الوان السيارات",
    "Invoice.CarShowroomSalesTest": "فاتورة مبيعات",
    "Invoice.CarShowroomReportContentTest": "تقارير السيارات",
    "CoverageTest.CarColorsBusinessTest": "الوان السيارات",
    "CoverageTest.CarColorsCoverageTest": "الوان السيارات",
    "CoverageTest.CarColorsListValuesTest": "الوان السيارات",
}
GROUPS = {
    "Invoice": "المبيعات",
    "CoverageTest": "الإعدادات والصلاحيات",
}
AUTOMATION = {
    "ERP-1793": "CoverageTest.CarShowroomDocumentColumnsTest#purchaseOrderShowsUnitWithoutChassisColumns",
    "ERP-1794": "CoverageTest.CarShowroomDocumentColumnsTest#carsMasterFormOpensWithoutSaving",
    "ERP-1795": "CoverageTest.CarShowroomCatalogueTest#showroomMenuRecordsCarsMasterLink",
    "ERP-1796": "CoverageTest.CarShowroomCatalogueTest#purchaseAndBalanceCarReportsAreRecordedWithoutPreview",
    "ERP-1797": "CoverageTest.CarShowroomDocumentColumnsTest#pointOfSaleShowsBarcodeAndNameWithoutChassis",
    "ERP-1800": "CoverageTest.CarShowroomDocumentColumnsTest#warehouseVouchersShowUnitWithoutChassisColumns",
}


def descriptions():
    found = {}
    for name in ("master", "transactions", "remaining", "business", "supplement"):
        found.update(json.loads((ROOT / f"src/main/resources/allure-case-descriptions-{name}.json").read_text(encoding="utf-8")))
    return found


def numbered(steps):
    if isinstance(steps, list):
        return "\n".join(f"{i + 1}. {step}" for i, step in enumerate(steps))
    return steps


def restore_row(case_id, source, narrative):
    cls = source.split("#")[0]
    steps = numbered(narrative.get("steps", []))
    return dict(
        id=case_id,
        screen=SCREENS.get(cls, "معرض السيارات"),
        title=narrative.get("title") or source,
        group=GROUPS.get(cls.split(".")[0], "الإعدادات والصلاحيات"),
        type="حالة وظيفية",
        priority="غير محددة",
        pre=narrative.get("preconditions") or "فرع معرض سيارات.",
        data=narrative.get("data") or "راجع وصف الحالة قبل التنفيذ.",
        steps=steps or "وصف الخطوات غير مكتمل؛ لا تنفذ الحالة اعتمادًا على اسمها فقط.",
        expected=narrative.get("expected") or "تحتاج النتيجة المتوقعة إلى استكمال قبل التنفيذ.",
        cleanup="نظّف بيانات التجربة المملوكة فقط، المستندات قبل مراجعها.",
        reason="سجّل رقم الخطوة والقيمة المتوقعة والفعلية وصورة الدليل.",
        scope="فحص معرض السيارات",
        status="لم يُنفذ",
        auto="مرتبطة بالأتمتة؛ راجع دليل الجولة المحددة. لا تعني نجاحًا آليًا أو تنفيذًا يدويًا.",
        source=source,
        reference=source,
        suites=[],
        descriptionStatus="موصوفة",
        activity="معارض السيارات",
        section=GROUPS.get(cls.split(".")[0], "الإعدادات والصلاحيات"),
    )


def merge_carshowroom(cases, ids):
    texts = descriptions()
    by_id = {c["id"]: c for c in cases}
    owners = {v: k for k, v in ids.items()}
    for case in cases:
        cls = case.get("source", "").split("#")[0]
        if cls.startswith(
            (
                "CoverageTest.CarShowroom",
                "CoverageTest.CarColors",
                "CoverageTest.CarTypes",
                "CoverageTest.TaxTypes",
                "Invoice.CarShowroom",
            )
        ) or case.get("source") == "CoverageTest.PermissionsCoverageTest#restrictedUserCannotOpenCarColorsOrReadApi":
            case["activity"] = "معارض السيارات"
            case.setdefault("section", case.get("group"))

    for case_id in sorted(RESERVED, key=lambda value: int(value.split("-")[1])):
        source = owners.get(case_id)
        if not source:
            raise ValueError("Missing reserved showroom ID " + case_id)
        if case_id in by_id:
            if by_id[case_id]["source"] != source:
                raise ValueError("Duplicate showroom case " + case_id)
            by_id[case_id]["activity"] = "معارض السيارات"
            continue
        narrative = texts.get(source)
        if not narrative:
            raise ValueError("Missing showroom description " + source)
        row = restore_row(case_id, source, narrative)
        cases.append(row)
        by_id[case_id] = row

    extras = [
        (
            "ERP-1798",
            "Invoice.CarShowroomReportContentTest#ownedChassisPurchaseReportMatchesSerialColorDateInvoiceAndPrice",
        ),
        (
            "ERP-1799",
            "Invoice.CarShowroomReportContentTest#ownedUnsoldChassisBalanceReportMatchesSerialColorAndNewStatus",
        ),
    ]
    for case_id, source in extras:
        if owners.get(case_id, source) != source or ids.get(source, case_id) != case_id:
            raise ValueError("Reserved report case " + case_id)
        ids[source] = case_id
        if case_id in by_id:
            if by_id[case_id]["source"] != source:
                raise ValueError("Duplicate report case " + case_id)
            continue
        narrative = texts[source]
        row = restore_row(case_id, source, narrative)
        cases.append(row)
        by_id[case_id] = row

    for entry in json.loads((ROOT / "docs/sales/car-showroom-manual.json").read_text(encoding="utf-8")):
        key = entry["id"]
        source = "Manual.CarShowroom#" + key
        if owners.get(key, source) != source or ids.get(source, key) != key:
            raise ValueError("Reserved case ID " + key)
        ids[source] = key
        row = dict(
            entry,
            group=entry["section"],
            activity="معارض السيارات",
            scope="فحص معرض السيارات 2026-12-24",
            type="حالة وظيفية",
            priority="غير محددة",
            status="لم يُنفذ",
            pre="فرع اختبار بنشاط معرض السيارات وصلاحية فتح الشاشة.",
            steps="\n".join(
                [f"١. افتح شاشة «{entry['screen']}»."]
                + [f"{i + 2}. {step}." for i, step in enumerate(entry["steps"])]
            ),
            cleanup="أغلق النموذج دون حفظ. لا تحفظ مستندًا ولا تعدّل إعدادات الفرع.",
            reason="سجّل الخطوة والنتيجة الفعلية وأرفق دليل الاختلاف.",
            auto=AUTOMATION.get(
                key,
                "يدوية فقط",
            ),
            source=source,
            reference=entry["cs"],
            suites=[],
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
