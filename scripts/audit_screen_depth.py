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
    "#/cars-types": {"remove": set(), "add": {"CoverageTest.CarTypesCoverageTest", "CoverageTest.CarTypesListValuesTest"}},
    "#/taxs": {"remove": set(), "add": {"CoverageTest.TaxTypesCoverageTest", "CoverageTest.TaxTypesListValuesTest"}},
    "#/cars": {"remove": set(), "add": {"CoverageTest.ConcreteCarsCoverageTest", "CoverageTest.ConcreteCarsListValuesTest"}},
    "#/drivers": {"remove": set(), "add": {"CoverageTest.ConcreteDriversCoverageTest", "CoverageTest.ConcreteDriversListValuesTest", "CoverageTest.ConcreteDriverNatureTest"}},
    "#/projects": {"remove": set(), "add": {"CoverageTest.ConcreteProjectsCoverageTest", "CoverageTest.ConcreteProjectsListValuesTest"}},
    "#/maxTemperature": {"remove": set(), "add": {"CoverageTest.MaxTemperaturesCoverageTest", "CoverageTest.MaxTemperaturesListValuesTest"}},
    "#/car-colors": {"remove": set(), "add": {"CoverageTest.CarColorsCoverageTest", "CoverageTest.CarColorsListValuesTest"}},
    "#/castingTypes": {"remove": set(), "add": {"CoverageTest.CastingTypesCoverageTest", "CoverageTest.CastingTypesListValuesTest"}},
    "#/cementTypes": {"remove": set(), "add": {"CoverageTest.CementTypesCoverageTest", "CoverageTest.CementTypesListValuesTest"}},
    "#/units": {"remove": set(), "add": {"ProductsTest.UnitListFilterValuesTest"}},
    "#/agentItinerary": {"remove": set(), "add": {"DealerModelTest.RouteVisitListValuesTest", "DealerModelTest.RouteReportContentTest"}},
    "#/users": {"remove": set(), "add": {"CoverageTest.UsersListValuesTest"}},
    "#/vouchers": {"remove": set(), "add": {"GenralAccountantTest.VoucherContentTest"}},
    **{route: {"remove": set(), "add": {"Invoice.SalesPlanningListValuesTest"}} for route in ("#/quotation/new","#/sales-order/new")},
    **{route: {"remove": set(), "add": {"StoreTest.StoreCodeFilterValuesTest"}} for route in ("#/orders","#/storage-transfer")},

    **{route: {"remove": set(), "add": {"FinancialMovementsTest.OtherFinancialListValuesTest"}}
       for route in ("#/customer-discount", "#/supplier-discount", "#/transfers-and-settlements")},
    **{route: {"remove": set(), "add": {"Purches.PurchaseDocumentListValuesTest"}}
       for route in ("#/purch-invoice/new", "#/purchOrder/new", "#/return-purch/new")},
    "#/inventory": {"remove": set(), "add": {"StoreTest.StocktakingDraftListValuesTest"}},
    "#/actions": {"remove": set(), "add": {"Invoice.ActionsSearchCoverageTest"}},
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
    "#/sales-reports": {"remove": set(), "add": {"Invoice.SalesReportContentTest", "Invoice.SalesRelatedReportContentTest", "Invoice.PlanningProgressReportContentTest", "Invoice.ReservationProgressReportContentTest", "SpecialSalesTest.RestaurantDiscountReportContentTest", "Invoice.AdvanceConsumptionReportContentTest"}},
    "#/purchase-reports": {"remove": set(), "add": {"Purches.PurchaseReportContentTest"}},
    "#/items-reports": {"remove": set(), "add": {"Invoice.StockReportContentTest", "Invoice.StockMovementReportContentTest", "Invoice.ItemThresholdReportContentTest", "Invoice.ItemBarcodeReportContentTest", "StoreTest.InventoryReportContentTest", "StoreTest.WarehouseReportContentTest", "StoreTest.ExchangeTransferReportContentTest", "Invoice.ItemStagnationReportContentTest"}},
    **{route: {"remove": set(), "add": {"FinancialMovementsTest.FinancialReportContentTest"}}
       for route in ("#/accounts-reports", "#/customers-and-suppliers")},
    "#/customers-and-suppliers": {"remove": set(), "add": {"FinancialMovementsTest.FinancialReportContentTest", "FinancialMovementsTest.DealerStatementReportContentTest", "FinancialMovementsTest.DealerStatementAgentFilterTest", "FinancialMovementsTest.DealerStatementDateFilterTest", "FinancialMovementsTest.DealerStatementGroupingFilterTest", "FinancialMovementsTest.DealerDebtReportContentTest", "FinancialMovementsTest.DealerDebtAgeBoundaryTest", "FinancialMovementsTest.DealerDebtPartialPaymentTest", "FinancialMovementsTest.DealerDebtMultipleInvoicePaymentTest", "FinancialMovementsTest.DealerDebtGroupFilterTest", "FinancialMovementsTest.AllocationReportContentTest", "Invoice.CreditLimitReportContentTest", "Invoice.CustomerMonthlySalesContentTest", "DealerModelTest.RouteReportContentTest", "Invoice.SalesRelatedReportContentTest"}},
    "#/accounts-reports": {"remove": set(), "add": {"FinancialMovementsTest.FinancialReportContentTest", "Invoice.AccountingReportContentTest", "Invoice.FinancialStatementReportContentTest", "Invoice.SalesTaxReportContentTest", "Invoice.MainLedgerReportContentTest", "GenralAccountantTest.VoucherReportContentTest", "Invoice.CostCenterReportContentTest"}},
    "#/Items": {"remove": {"ProductsTest.ProductListTest"}, "add": set()},
    "#/contracts/new": {"remove": set(), "add": {
        "Invoice.ConstructionContractConversionTest",
        "Invoice.ConstructionContractLifecycleTest",
    }},
}


# These qualify only named recipes; no route is promoted to complete coverage.
NATIVE_PARTIAL_QUALIFICATIONS = {
    "#/drivers": ("concrete-driver-natures-qualified-native-2026-11-03.json", "خمس طبائع مستقلة نجحت من الشاشة مع مطابقة الهوية والطبيعة وإعادة فتح الاختيار؛ دورة البيانات مؤهلة في concrete-extended-master-date-reader-first-round-native-2026-11-03.json، وإلغاء التعديل في concrete-master-corrections-cancel-qualified-native-2026-11-03.json؛ بيانات القائمة مطابقة لكن البحث ما زال يفشل وقيد المراجعة"),
    **{route: ("concrete-masters-depth-qualified-native-2026-11-03.json", "سبع حالات دورة بيانات ناجحة لكل شاشة؛ وأربع حالات اسم وكود السجلين والبحث والبحث غير المطابق ومسحه ناجحة في concrete-master-list-values-qualified-native-2026-11-03.json؛ الارتباطات والترتيب والصفحات خارج الدليل") for route in ("#/castingTypes", "#/cementTypes")},
    "#/car-colors": ("car-colors-depth-qualified-native-2026-11-03.json", "سبع حالات مستقلة ناجحة: إضافة وقراءة، ملاحظات بعد إعادة الفتح، تعديل نفس السجل، الحقل المطلوب، الإغلاق دون حفظ، إلغاء الحذف، حذف سجل مع بقاء المقارنة؛ أربع حالات اللون والكود والبحث ومسحه ناجحة في car-color-list-values-qualified-native-2026-11-03.json؛ الترتيب والصفحات والارتباطات خارج الدليل"),
    "#/units": ("unit-list-depth-qualified-native-2026-11-03.json", "أربع حالات مستقلة نجحت: اسم وكود وحدتين، البحث عن واحدة، عدم وجود نتائج، ومسح البحث لاستعادة السجلين؛ التحويلات والارتباطات والفلاتر الأخرى غير مشمولة بهذا الدليل"),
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
    **{route: ("authorized-closed-audit-nine-native-2026-11-02.json", "نجحت3حالات للتسوية الناتجة عن محضر مملوك بكمية1.25 وأثرها، ومنع إنشاء وحذف مستقلين، وعدم تكرار الأثر عند إعادة الفتح؛الفرع والتاريخ والمراجع محتفظ بها بموافقة المستخدم؛باقي البيزنس مفتوحة") for route in ("#/shortage-adjustment","#/overflow-adjustment")},
    "#/safe-transaction": ("authorized-closed-audit-nine-native-2026-11-02.json", "نجحت3حالات:استلام1000 ومنع التكرار ومراجعة الإغلاق والطباعة بمبالغ مستقلة؛الفرع والتاريخ والمراجع محتفظ بها بموافقة المستخدم؛باقي الحركات والفلاتر مفتوحة"),

    "#/vouchers": ("journal-print-user-search-qualified-native-2026-11-02.json", "نجحت5 حالات مستقلة:الكود والتاريخ والقيمة125.50 والملاحظات والمرجع في الاستعراض، إعادة فتح الحسابين وملاحظاتهما، تعديل نفس القيد إلى150.75، وحذف قيد مع بقاء قيد مقارنة40؛كل القيود والحسابات والفروع نُظفت؛نجحت مطابقة رقم القيد والتاريخ والحسابين وأكوادهم وملاحظات البنود والمدين والدائن125.50 وإجمالي الطباعة؛باقي الترحيل والفلاتر قيد الاستكمال"),

    **{route: ("sales-planning-purchase-list-native-2026-11-02.json", "نجحت مطابقة استعراض عرض السعر وأمر البيع الآجل:النوع والتاريخ والعميل والصافي والحالة وخانات السداد المناسبة، مع ثبات المخزون ورصيد العميل؛باقي التحويل والسداد والفلاتر منفصلة")
       for route in ("#/quotation/new", "#/sales-order/new")},
    "#/users": ("journal-print-user-search-qualified-native-2026-11-02.json", "نجحت5 حالات للنموذج سابقًا و3 حالات جديدة للكود والبحث غير الموجود ومسح البحث، مع مطابقة الكود والاسم واسم الدخول والوظيفة والحالة؛فشل البحث بالاسم واسم الدخولUSERS-SEARCH-001/002 بسبب ربط الحقول، وحُفظ الفشل؛كل مستخدمي التجربة والفرع حُذفوا"),
    "#/agentItinerary": ("route-two-visit-values-qualified-native-2026-11-02.json", "نجحت بيانات الخط وزيارتين بالكود والعميل والمندوب والحالة والتاريخ، وبحث العنوان وفلاتر المراجع؛دليل تعارض الفلاتر منفصل في route-conflicting-filters-qualified-native-2026-11-02.json ودليل التقرير في route-report-content-qualified-native-2026-11-02.json؛باقي دورة الجدولة والحركات المرتبطة غير مكتملة؛البيانات والفروع نُظفت"),
    "#/point-of-sale": ("warehouse-filters-pos-credit-native-2026-11-02.json", "نجح إدخال الصنف بالباركود؛البيع الآجل حفظ العميل المسجل ونوعCredit والصافي115 دون دفعات وخصم المخزون إلى999، لكن المديونية بقيت0 وسجلPOS-CREDIT-001؛باقي السياسات والعمليات مفتوحة؛نُظفت البيانات والفرع"),

    **{route: ("financial-transfer-discount-corrections-native-2026-11-02.json", "نجحت6 حالات لإشعاري الخصم وطرفي التحويل؛الكود والتاريخ والقيمة والمتعامل أو المصدر والوجهة صحيحة؛فحوص المندوب والملاحظات والروابط المحفوظة باقية؛أُصلح توقع عمود ملاحظات غير موجود وقارئ الأعمدة المتكررة؛باقي الحالات والفلاتر مفتوحة")
       for route in ("#/customer-discount", "#/supplier-discount", "#/transfers-and-settlements")},
    **{route: ("financial-transfer-discount-corrections-native-2026-11-02.json", "نجحت3 حالات لحفظ فاتورة المشتريات والأمر والمرتجع الآجل، مع المخزون ورصيد المورد والمورد والكود والتاريخ والصافي300 والمدفوع0 والباقي300؛مطابقة النوع والسداد والحالة نجحت أيضًا في الجولة الموسعة؛باقي السياسات والفلاتر مفتوحة")
       for route in ("#/purch-invoice/new", "#/purchOrder/new", "#/return-purch/new")},
    "#/inventory": ("stocktaking-draft-reader-and-zatca-native-2026-11-02.json", "نجحت حالة صف المسودة بالكود والتاريخ والمخزن وحالة جديد، وحالة إعادة فتحها بالكمية1.25 والملاحظات مع ثبات المخزون؛نجح الحفظ القديم أيضًا؛كل المسودات والفروع نُظفت؛الإقفال والتسويات والفلاتر الأخرى منفصلة"),
    "#/posConfigurations": ("stocktaking-draft-reader-and-zatca-native-2026-11-02.json", "نجح عرض حالة الربط الحالية وضوابطها دون تسجيل جهاز أو إرسال فواتير؛لا يثبت التكامل الخارجي أو كل حالات الإعداد"),
    **{route: ("warehouse-list-values-five-native-2026-11-02.json", "مطابقة كود وتاريخ ونوع وكمية السند ونوع المتعامل واسمه حيث يظهر؛ التصنيع بلا متعامل؛ المصدر والوجهة وحالة حركة جديدة للتحويل؛ المخزن والتوقيت للتالف مع بقاء فشل ملاحظاته المعروف STORE-LIST-001؛ باقي الفلاتر والبيزنس مفتوحة")
       for route in ("#/addition-order/new", "#/exchange-order/new", "#/orders", "#/manufacturing-order/new", "#/storage-transfer", "#/damage-adjustment")},
    "#/actions": ("sales-actions-search-copy-native-2026-11-02.json", "3 حالات نجحت:كود الفاتورة ونوعها وتاريخها وسدادها، اختفاء النتيجة القديمة عند البحث المختلف، ونسخة غير محفوظة بعميل وصنف ووحدة ومخزن وكمية وسعر وصافي صحيح دون تغيير الأصل والمخزون؛ باقي عمليات وأنواع الإجراءات مفتوحة"),
    **{route: ("typed-financial-list-tax-six-native-2026-11-02.json", "مطابقة الكود والتاريخ والقيمة وطريقة الدفع واسم النوع أو الحساب، وفراغ العمود غير المستخدم؛6 حالات نجحت:4 للنوع والحساب وحالتا علامة ضريبة المصروف صح و× مع100+15=115؛ الحالة والترحيل وباقي البيزنس مفتوحة، ولم يظهر بحث في استعراض المصروفات المرصود")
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
