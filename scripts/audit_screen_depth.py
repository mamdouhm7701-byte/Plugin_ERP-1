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
    **{route: {"remove": set(), "add": {"FinancialMovementsTest.FinancialTypedListValuesTest"}}
       for route in ("#/expense-transactions", "#/income-transactions")},
    **{route: {"remove": set(), "add": {"CoverageTest.AccountTreeValuesTest", "CoverageTest.AccountTableValuesTest"}}
       for route in ("#/chart-of-account", "#/cost-center")},
    **{route: {"remove": set(), "add": {"Plugin_ERP.Tests.LoginTest.BasicDataTest.BasicMasterListValuesTest"}}
       for route in ("#/areas", "#/safes", "#/warehouses", "#/exchange-destinations")},
    "#/agent-itineraries-status": {"remove": set(), "add": {"Plugin_ERP.Tests.LoginTest.BasicDataTest.BasicMasterListValuesTest", "Plugin_ERP.Tests.LoginTest.BasicDataTest.RouteStatusListValuesTest"}},
    "#/accountGroups": {"remove": set(), "add": {"CoverageTest.AccountGroupListValuesTest", "CoverageTest.AccountGroupFilterValuesTest"}},
    "#/discount-types": {"remove": set(), "add": {"Plugin_ERP.Tests.LoginTest.BasicDataTest.DiscountTypeListValuesTest"}},
    **{route: {"remove": set(), "add": {"Plugin_ERP.Tests.LoginTest.BasicDataTest.BasicMasterListValuesTest"}}
       for route in ("#/payment-methods", "#/expense-type", "#/income-type")},
    **{route: {"remove": set(), "add": {"DealerModelTest.DealerListValuesTest"}}
       for route in ("#/customers", "#/suppliers", "#/agents", "#/dealersClassification", "#/mainDealer")},
    "#/banks": {"remove": set(), "add": {"Plugin_ERP.Tests.LoginTest.BasicDataTest.BasicMasterListValuesTest", "Plugin_ERP.Tests.LoginTest.BasicDataTest.BankListFilterValuesTest"}},
    "#/sales-reports": {"remove": set(), "add": {"Invoice.SalesReportContentTest"}},
    "#/purchase-reports": {"remove": set(), "add": {"Purches.PurchaseReportContentTest"}},
    "#/items-reports": {"remove": set(), "add": {"Invoice.StockReportContentTest", "Invoice.StockMovementReportContentTest"}},
    **{route: {"remove": set(), "add": {"FinancialMovementsTest.FinancialReportContentTest"}}
       for route in ("#/accounts-reports", "#/customers-and-suppliers")},
    "#/customers-and-suppliers": {"remove": set(), "add": {"FinancialMovementsTest.FinancialReportContentTest", "FinancialMovementsTest.DealerStatementReportContentTest", "FinancialMovementsTest.DealerStatementAgentFilterTest", "FinancialMovementsTest.DealerStatementDateFilterTest", "FinancialMovementsTest.DealerStatementGroupingFilterTest", "FinancialMovementsTest.DealerDebtReportContentTest", "FinancialMovementsTest.DealerDebtAgeBoundaryTest", "FinancialMovementsTest.DealerDebtPartialPaymentTest", "FinancialMovementsTest.DealerDebtMultipleInvoicePaymentTest", "FinancialMovementsTest.DealerDebtGroupFilterTest"}},
    "#/accounts-reports": {"remove": set(), "add": {"FinancialMovementsTest.FinancialReportContentTest", "Invoice.AccountingReportContentTest", "Invoice.FinancialStatementReportContentTest"}},
    "#/Items": {"remove": {"ProductsTest.ProductListTest"}, "add": set()},
    "#/contracts/new": {"remove": set(), "add": {
        "Invoice.ConstructionContractConversionTest",
        "Invoice.ConstructionContractLifecycleTest",
    }},
}


# These qualify only named recipes; no route is promoted to complete coverage.
NATIVE_PARTIAL_QUALIFICATIONS = {
    "#/chart-of-account": ("account-notes-native-2026-11-02.json", "ست حالات دورة بيانات ناجحة؛ الملاحظات ACC-MASTER-002. تفاصيل سجلين والكود والأسماء وأربعة أرصدة صفرية وبحث تمييز الاسم والكود ومسحه مؤهلة في account-tree-values-native-2026-11-02.json؛ خمس مراجعات مستقلة للجدول وأعمدته وفلاتره مؤهلة في account-table-values-native-2026-11-02.json؛ الأرصدة غير الصفرية وباقي البيزنس مفتوحة"),
    "#/cost-center": ("cost-center-notes-native-2026-11-02.json", "ست حالات دورة بيانات ناجحة؛ الملاحظات ACC-MASTER-001. تفاصيل سجلين والكود والأسماء وأربعة أرصدة صفرية وبحث تمييز الاسم والكود ومسحه مؤهلة في account-tree-values-native-2026-11-02.json؛ خمس مراجعات مستقلة للجدول وأعمدته وفلاتره مؤهلة في account-table-values-native-2026-11-02.json؛ الأرصدة غير الصفرية وباقي البيزنس مفتوحة"),
    "#/accountGroups": ("account-group-filters-native-2026-11-02.json", "مطابقة الاسم والكود ودورة البيانات ذات7 حالات مؤهلة حيًا؛ نجحت فلاتر الاسم والكود والبحث غير الموجود ومسح البحث. لا يعني ذلك اكتمال كل احتمالات الشاشة"),
    **{route: ("basic-nine-posting-first-round-2026-11-02.json", "مطابقة الاسم والكود ورقم الحساب حيث يعرض؛ حالات الاستعراض التسع نجحت، وباقي الفلاتر والبيزنس منفصلة")
       for route in ("#/areas", "#/safes", "#/warehouses", "#/exchange-destinations")},
    "#/agent-itineraries-status": ("route-kind-account-master-native-2026-11-02.json", "مطابقة الاسم والكود ونوع المستند فاتورة وتحصيل في حالتين مستقلتين؛ باقي الفلاتر والبيزنس منفصلة"),
    "#/post-vouchers": ("basic-nine-posting-first-round-2026-11-02.json", "ترحيل كود فاتورة واحد دون المقارنة ثم إلغاءه وتنظيف قيده الملغى؛ اختبار الترحيل القديم نجح بعد تجهيز الربط المحاسبي المملوك"),
    "#/discount-types": ("discount-fixtures-list-native-2026-11-01.json", "أربع حالات استعراض تطابق الاسم والكود والتفعيل وتأثير الفواتير المعلقة؛ صلاحيات وتطبيق الخصم المالي وباقي البيزنس منفصلة"),
    **{route: ("basic-master-item-stock-native-2026-11-01.json", "مطابقة الاسم والكود ورقم الحساب حيث يظهر؛ طريقة الدفع كود واسم فقط مع تحقق الربط المحفوظ؛ بقية الفلاتر والبيزنس مفتوحة", "نشاط عام/على الأصناف فقط")
       for route in ("#/payment-methods", "#/expense-type", "#/income-type")},
    "#/banks": ("bank-filter-values-native-2026-11-01.json", "مطابقة الكود والاسم ورقم الحساب؛ بحث الاسم والنتيجة الخالية ومسح البحث ناجحة؛ بقية البيزنس مفتوحة"),
    "#/sales-reports": ("sales-report-product-native-2026-11-01.json", "ست حالات محتوى بيع وأرباح فقط؛ إجمالي المبيعات وباقي الفلاتر والتركيبات مفتوحة"),
    "#/purchase-reports": ("purchase-dealer-native-2026-11-01.json", "أربع حالات محتوى ناجحة؛ مشتريات الأصناف تفشل بالعيب PURCH-REPORT-001"),
    "#/items-reports": ("stock-eight-content-native-2026-11-01.json", "ست حالات رصيد وتقييم وأسعار وحالتا حركة بيع ناجحة؛ بقية أنواع الحركات والفلاتر مفتوحة"),
    "#/accounts-reports": ("financial-content-replay-2026-11-01.json", "تفصيلي وإجمالي المصروفات والإيرادات فقط؛ التقارير المحاسبية المرحلة لم تؤهل هنا"),
    "#/customers-and-suppliers": ("financial-content-replay-2026-11-01.json", "محتوى سند الصرف ناجح؛ فلتر عميل سند القبض يفشل FIN-REPORT-001؛ باقي التقارير مفتوحة"),
    **{route: ("financial-dealer-followup-2026-11-01.json", "استعراض الاسم والكود؛ جوال العميل والمورد ورقم ضريبة العميل وحده الائتماني حيث ينطبق؛ باقي الفلاتر والبيزنس مفتوحة")
       for route in ("#/customers", "#/suppliers", "#/agents", "#/dealersClassification", "#/mainDealer")},
    "#/Items": ("sales-report-product-native-2026-11-01.json", "استعراض اسم الصنف وباركوده وسعره وفئته ورصيده فقط؛ باقي الفلاتر والبيزنس مفتوحة"),
}


# Later native evidence deepens existing partial routes; it never promotes a route to complete.
NATIVE_PARTIAL_QUALIFICATIONS.update({
    **{route: ("typed-financial-list-values-native-2026-11-02.json", "مطابقة الكود والتاريخ والقيمة وطريقة الدفع واسم النوع أو الحساب، وفراغ العمود غير المستخدم؛ حالتا النوع والحساب نجحتا لكل شاشة؛ علامة الضريبة والترحيل وباقي البيزنس والفلاتر مفتوحة")
       for route in ("#/expense-transactions", "#/income-transactions")},
    **{route: ("basic-master-six-search-two-list-native-2026-11-02.json", "بحث الاسم والنتيجة الخالية ومسح البحث ناجحة؛ تطابق الكود والاسم ورقم الحساب أو نوع المستند حيث يظهر؛ باقي البيزنس والفلاتر مفتوحة")
       for route in ("#/payment-methods", "#/expense-type", "#/income-type", "#/areas", "#/safes", "#/agent-itineraries-status")},
    **{route: ("basic-master-six-search-two-list-native-2026-11-02.json", "مطابقة صفين بالكود والاسم ورقم الحساب حيث يظهر؛ النسخة الحالية لا تعرض خانة بحث، فلا تفترض حالات بحث غير موجودة؛ باقي البيزنس مفتوحة")
       for route in ("#/warehouses", "#/exchange-destinations")},
    **{route: ("sales-report-product-native-2026-11-01.json", "مطابقة كود واسم سجل التجربة في نفس صف الاستعراض نجحت؛ دليل التنفيذ محفوظ سابقًا وتم ربطه بالمسار الصحيح الآن؛ باقي البيزنس والفلاتر مفتوحة")
       for route in ("#/units", "#/items-category", "#/price-list")},
    "#/accounts-reports": ("accounting-reports-qualified-recipes-2026-11-02.json", "كشف الأستاذ التفصيلي والإجمالي للمستند المرحل مع استبعاد غير المرحل لنفس الحساب مؤهلان؛ ميزان المراجعة وصفه وإجمالياته مؤهل دوري345 ومستمر585؛ باقي التقارير والفلاتر مفتوحة"),
})
for route in ("#/payment-methods", "#/expense-type", "#/income-type", "#/areas", "#/safes", "#/agent-itineraries-status", "#/warehouses", "#/exchange-destinations"):
    CLASS_ROUTE_CORRECTIONS[route]["add"].add("Plugin_ERP.Tests.LoginTest.BasicDataTest.BasicMasterFilterValuesTest")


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
        names = {name.strip() for name in names if name.strip()}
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
        native = NATIVE_PARTIAL_QUALIFICATIONS.get(route)
        if native and (ROOT / "docs/testing/evidence" / native[0]).is_file():
            live = sorted(set(live) | {"Public"})
            qualification = native[1] + "; دليل: evidence/" + native[0] + "; " + (native[2] if len(native) > 2 else "نشاط عام/على الصافي فقط")
        else:
            qualification = "الحصر الساكن لا يثبت النجاح الحي أو اكتمال البيزنس"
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
                     "qualification": qualification})
    return sorted(rows, key=lambda row: row["route"])


if __name__ == "__main__":
    rows = audit()
    with OUT.open("w", encoding="utf-8-sig", newline="") as stream:
        writer = csv.DictWriter(stream, fieldnames=list(rows[0]))
        writer.writeheader()
        writer.writerows(rows)
    print(json.dumps({"screens": len(rows), "states": {state: sum(row["status"] == state for row in rows) for state in sorted({row["status"] for row in rows})}}, ensure_ascii=False))
