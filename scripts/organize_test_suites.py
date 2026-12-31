"""Build the screen catalogue from compiled TestNG inventory, retaining legacy entry points."""
import json
import re
import xml.etree.ElementTree as ET
from collections import defaultdict
from pathlib import Path

ROOT = Path(__file__).resolve().parents[1]
RES = ROOT / "src/test/resources"
OUT = RES / "suites"
source = json.loads((ROOT / "target/documentation-source-methods.json").read_text())
manual = json.loads((ROOT / "outputs/erp-manual-20261102/cases.json").read_text(encoding="utf8"))["cases"]
metadata = {c["source"].split("#")[0]: c for c in manual}
titles={c["source"]:c["title"] for c in manual}
for file in (ROOT/"src/main/resources").glob("allure-case-descriptions-*.json"):
    for key,value in json.loads(file.read_text(encoding="utf8")).items():
        if isinstance(value,dict) and value.get("title"):titles.setdefault(key,value["title"])
modules = {"Plugin_ERP": ("basic-data", "البيانات الأساسية"), "ProductsTest": ("products", "الأصناف"),
           "DealerModelTest": ("dealers", "المتعاملون"), "FinancialMovementsTest": ("finance", "الحركات المالية"),
           "Invoice": ("sales", "المبيعات"), "Purches": ("purchases", "المشتريات"),
           "StoreTest": ("inventory", "المخازن"), "GenralAccountantTest": ("accounting", "الحسابات العامة"),
           "SpecialSalesTest": ("point-of-sale", "نقاط البيع"), "CoverageTest": ("settings", "الإعدادات والصلاحيات"),
           "HumanResourcesTest": ("hr", "شؤون الموظفين"), "SuiteSupport": ("policies", "قواعد البيزنس")}
activities = {"Restaurant": "المطاعم", "Construction": "المقاولات", "Concrete": "الخرسانة", "CarShowroom": "معرض السيارات"}
excluded = {
    "DealerModelTest.CustomerAppLinkTest": "مراجعة مستقلة لربط تطبيق العملاء (8503) على بيئة الاختبار في customer-app-link-testng.xml؛ الميزة غير منشورة على الكلاود بعد.",
    "FinancialMovementsTest.CustomerAppStatementTest": "مراجعة مستقلة لربط تطبيق العملاء (8503) على بيئة الاختبار في customer-app-link-testng.xml؛ الميزة غير منشورة على الكلاود بعد.",
    "Invoice.SalesClosedPeriodTest": "مراجعة مستقلة لإغلاق الفترة على فرع اختبار مملوك في closed-period-8653-testng.xml.",
    "Purches.PurchaseClosedPeriodTest": "مراجعة مستقلة لإغلاق الفترة على فرع اختبار مملوك في closed-period-8653-testng.xml.",
    "FinancialMovementsTest.ReceiptClosedPeriodTest": "مراجعة مستقلة لإغلاق الفترة على فرع اختبار مملوك في closed-period-8653-testng.xml.",
    "GenralAccountantTest.VoucherClosedPeriodTest": "مراجعة مستقلة لإغلاق الفترة على فرع اختبار مملوك في closed-period-8653-testng.xml.",
    "StoreTest.AdditionClosedPeriodTest": "مراجعة مستقلة لإغلاق الفترة على فرع اختبار مملوك في closed-period-8653-testng.xml.",
    "StoreTest.StocktakingClosedPeriodTest": "مراجعة مستقلة لإغلاق الفترة على فرع اختبار مملوك في closed-period-8653-testng.xml.",
    "CoverageTest.TestBranchPolicyReviewTest": "مراجعة مستقلة على فروع اختبار مملوكة مع الاحتفاظ بالبيانات في test-branch-policies-testng.xml.",
    "ReportSmoke.SalesReportsSmokeTest": "smoke للقراءة فقط لتقارير الشاشة؛ له ريجريشن منفصل في reports-regression-testng.xml.",
    "ReportSmoke.PurchaseReportsSmokeTest": "smoke للقراءة فقط لتقارير الشاشة؛ له ريجريشن منفصل في reports-regression-testng.xml.",
    "ReportSmoke.ItemReportsSmokeTest": "smoke للقراءة فقط لتقارير الشاشة؛ له ريجريشن منفصل في reports-regression-testng.xml.",
    "ReportSmoke.CustomerReportsSmokeTest": "smoke للقراءة فقط لتقارير الشاشة؛ له ريجريشن منفصل في reports-regression-testng.xml.",
    "ReportSmoke.SupplierReportsSmokeTest": "smoke للقراءة فقط لتقارير الشاشة؛ له ريجريشن منفصل في reports-regression-testng.xml.",
    "ReportSmoke.AccountReportsSmokeTest": "smoke للقراءة فقط لتقارير الشاشة؛ له ريجريشن منفصل في reports-regression-testng.xml.",
    "CoverageTest.ConcreteMasterReviewTest": "مراجعة خرسانة داخلية بفرع مملوك وضريبة على الصافي. تُختار الطرق المحددة فقط في concrete-manual-review-testng.xml دون إعادة تشغيل الطرق الموروثة.",
    "Invoice.ConcreteOperationsReviewTest": "مراجعة خرسانة داخلية بفرع مملوك وضريبة على الصافي. تُختار الطرق المحددة فقط في concrete-manual-review-testng.xml دون إعادة تشغيل الطرق الموروثة.",
    "Invoice.ConcreteReservationReviewTest": "مراجعة خرسانة داخلية بفرع مملوك وضريبة على الصافي. تُختار الطرق المحددة فقط في concrete-manual-review-testng.xml دون إعادة تشغيل الطرق الموروثة.",
    "Invoice.ConcreteReturnReviewTest": "مراجعة خرسانة داخلية بفرع مملوك وضريبة على الصافي. تُختار الطرق المحددة فقط في concrete-manual-review-testng.xml دون إعادة تشغيل الطرق الموروثة.",
    "Invoice.ConcreteSalesReviewTest": "مراجعة خرسانة داخلية بفرع مملوك وضريبة على الصافي. تُختار الطرق المحددة فقط في concrete-manual-review-testng.xml دون إعادة تشغيل الطرق الموروثة.",
    "SpecialSalesTest.ConcreteReceiptReviewTest": "مراجعة خرسانة داخلية بفرع مملوك وضريبة على الصافي. تُختار الطرق المحددة فقط في concrete-manual-review-testng.xml دون إعادة تشغيل الطرق الموروثة.",
    "StoreTest.ConcreteWarehouseReviewTest": "مراجعة خرسانة داخلية بفرع مملوك وضريبة على الصافي. تُختار الطرق المحددة فقط في concrete-manual-review-testng.xml دون إعادة تشغيل الطرق الموروثة.",
    "Invoice.InvoiceTest": "مدخل توافق قديم؛ الحالات الأساسية موجودة في SalesInvoiceCoverageTest.",
    "Invoice.SalesInvoiceTestCases": "مدخل توافق قديم؛ الحالات الأساسية موجودة في SalesInvoiceCoverageTest.",
    "Purches.PurchesBillsTest": "مدخل توافق قديم؛ الحالات الأساسية موجودة في PurchaseInvoiceCoverageTest.",
    "Plugin_ERP.BranchProfiles.BranchSessionSelectionLiveTest": "أداة تحقق من جلسة الفرع، وليست حالة شاشة للتشغيل الشامل.",
    "CoverageTest.SelectedFixtureRecoveryTest": "تنظيف واسترجاع صريح لبيانات قديمة؛ يُشغل من أدوات الصيانة.",
    "Purches.PurchaseDiscoveryTest": "أداة استكشاف للشاشات؛ ليست اختبار قبول وظيفي.",
    "Purches.PurchaseInteractionTest": "مراجعة مشتريات داخلية حصرية؛ خارج الريجريشن حتى تأهيل التشغيل.",
    "Purches.PurchasePickerCoverageTest": "مراجعة مشتريات داخلية حصرية؛ خارج الريجريشن حتى تأهيل التشغيل.",
    "Purches.PurchasePaymentIsolationTest": "مراجعة مشتريات داخلية حصرية؛ خارج الريجريشن حتى تأهيل التشغيل.",
    "Purches.PurchaseAttachmentIsolationTest": "مراجعة مشتريات داخلية حصرية؛ خارج الريجريشن حتى تأهيل التشغيل.",
    "Purches.PurchaseCostEntryTest": "مراجعة مشتريات داخلية حصرية؛ خارج الريجريشن حتى تأهيل التشغيل.",
    "Purches.PurchaseReconciliationTest": "مراجعة مشتريات داخلية حصرية؛ خارج الريجريشن حتى تأهيل التشغيل.",
    "Purches.PurchaseReportCoverageTest": "مراجعة مشتريات داخلية حصرية؛ خارج الريجريشن حتى تأهيل التشغيل.",
    "Purches.PurchaseDashboardCoverageTest": "مراجعة مشتريات داخلية حصرية؛ خارج الريجريشن حتى تأهيل التشغيل.",
    "SpecialSalesTest.LoyaltyReportContentTest": "محجوب: عيب رجوع نقاط الولاء يمنع التنظيف الآمن؛ الدليل محفوظ ولا يُحوّل إلى نجاح.",
}
matrix = set()

def slug(value):
    return re.sub(r"(?<=[a-z0-9])(?=[A-Z])", "-", value).replace("_", "-").lower()

def scope(name):
    short = name.split(".")[-1]
    if short.startswith("Construction"): return ["Construction"]
    if short.startswith(("Concrete", "CastingTypes", "CementTypes", "MaxTemperatures")) or short == "ReservationProgressReportContentTest": return ["Concrete"]
    if short.startswith(("CarColors", "CarTypes", "TaxTypes", "CarShowroom")): return ["CarShowroom"]
    if short == "ActivityMasterLifecycleTest": return ["Concrete", "CarShowroom"]
    if short == "ActivitySpecificScreenAccessTest": return ["Construction", "Concrete", "CarShowroom"]
    if any(x in short for x in ("Restaurant", "KitchenOrders", "TableQr")) or short == "TablesCoverageTest": return ["Restaurant"]
    return []

def write_suite(path, label, classes, row_filters=None, level=None):
    suite = ET.Element("suite", name=label, parallel="none", configfailurepolicy="continue")
    if level: ET.SubElement(suite, "parameter", name="business.level", value=level)
    listeners = ET.SubElement(suite, "listeners")
    if not all(c.startswith("HumanResourcesTest.") for c in classes):
        ET.SubElement(listeners, "listener", {"class-name": "SuiteSupport.BusinessLevelSuitePolicy"})
    if row_filters:
        ET.SubElement(listeners, "listener", {"class-name": "SuiteSupport.ScreenDataRows"})
    test = ET.SubElement(suite, "test", {"name":label,"preserve-order":"true"})
    for cls, token in sorted((row_filters or {}).items()):
        ET.SubElement(test, "parameter", name="screen.rows." + cls, value=token)
    nodes = ET.SubElement(test, "classes")
    for cls, methods in sorted(classes.items()):
        node = ET.SubElement(nodes, "class", name=cls)
        picks = ET.SubElement(node, "methods")
        for method in sorted(set(methods)): ET.SubElement(picks, "include", name=method)
    ET.indent(suite, space="    ")
    path.parent.mkdir(parents=True, exist_ok=True)
    path.write_text('<?xml version="1.0" encoding="UTF-8"?>\n<!-- شرح الملف: '+label+'؛ جميع الحالات المتاحة حاليًا، حسب النشاط والإعدادات المختارة. -->\n<!DOCTYPE suite SYSTEM "https://testng.org/testng-1.0.dtd">\n'+ET.tostring(suite, encoding="unicode")+'\n',encoding="utf8")

entries = []
groups = {}
rules = {}
all_erp = {}
all_hr = {}
omitted = []
for item in source:
    name = item["class"]
    if (ROOT / "CostCalculationV2/java" / (name.replace(".", "/") + ".java")).is_file():
        omitted.append(dict(item, reason="Isolated Cost V2 workspace; integration pending qualification."))
        continue
    methods = sorted(set(item["methods"]))
    if name in excluded or name in matrix:
        omitted.append(dict(item, reason=excluded.get(name, "مراجعة السياسات الثلاث لها دورة تجهيز مستقلة في invoice-tax-review-testng.xml؛ مدرجة كمدخل متقدم.")))
        continue
    short = name.split(".")[-1]
    module, module_ar = modules.get(name.split(".")[0], ("settings", "الإعدادات والصلاحيات"))
    acts = scope(name)
    if short == "AccountPostingTest":
        module, module_ar = "accounting", "الحسابات العامة"
    if short in ("AccountGroupsCoverageTest", "AccountGroupListValuesTest", "AccountGroupFilterValuesTest"): module,module_ar="basic-data","البيانات الأساسية"
    if short in ("ChartOfAccountsCoverageTest", "AccountTableValuesTest", "AccountTreeValuesTest", "CostCentersCoverageTest"): module,module_ar="accounting","الحسابات العامة"
    if short.startswith("MediatorSystem"): module,module_ar="dealers","المتعاملون"
    if short == "AnalyticalCustomerReportSelectionTest": module,module_ar="dealers","المتعاملون"
    if short == "ZatcaSendDraftCoverageTest": module,module_ar="accounting","الحسابات العامة"
    if short in ("BulkInvoicePreviewContentTest", "BulkInvoiceRangeTest", "RestaurantBulkInvoicePreviewContentTest"): module,module_ar="accounting","الحسابات العامة"
    data = metadata.get(name, {})
    label = data.get("screen", short)
    if item["hr"]: label = short.removeprefix("Hr").removesuffix("Test")
    key_name = re.sub(r"(?:Coverage|FilterValues|ListValues|Details|EditDetails)?Test$", "", short)
    if key_name == "CarTypes": label = "أنواع السيارات"
    if key_name == "TaxTypes": label = "الضرائب"
    if key_name == "CompanySettingsReadback": label = "إعدادات الشركة"
    if key_name == "LoyaltySettingsReadback": label = "إعدادات نقاط الولاء"
    if key_name == "TransferAcceptance": label = "موافقات التحويلات المخزنية"
    if key_name == "MediatorSystem": label = "نظام الوسيط"
    if key_name == "ClosedVoucherPreview": label = "قيد إغلاق السنة المالية — المسودة"
    if key_name == "AnalyticalCustomerReportSelection": label = "كشف حساب العملاء التحليلي — الاختيار"
    if key_name == "AnalyticalAccountReportSelection": label = "كشف الأستاذ التحليلي — الاختيار"
    if key_name == "ZatcaSendDraft": label = "إرسال فواتير الهيئة — المسودة"
    if key_name == "SupportTicketDraft": label = "تذاكر الدعم — المسودة"
    if short == "SubscriptionDataReadbackTest": label = "بيانات الاشتراك — العرض والحصص"
    if short == "SnaPosConfigurationReadbackTest": label = "إعداد سناب بوز — قراءة الإعدادات"
    if short in ("BulkInvoicePreviewContentTest", "BulkInvoiceRangeTest"): key_name="BulkInvoicePreviewContent"; label = "تجميع الفواتير — معاينة الحساب"
    if short == "RestaurantBulkInvoicePreviewContentTest": label = "تجميع فواتير المطعم — معاينة الحساب"
    if short == "RestaurantDashboardContentTest": label = "إحصائيات المطعم — القيم والفترة"
    if short == "HomeDashboardContentTest": label = "الصفحة الرئيسية — البطاقات المالية"
    if short == "HrHomeNavigationTest": label = "الصفحة الرئيسية — شؤون الموظفين"
    if short == "SalesDashboardContentTest": label = "إحصائيات المبيعات"
    if short == "PurchaseDashboardContentTest": label = "إحصائيات المشتريات"
    if short == "BranchSettingsReadbackTest": label = "الفروع — الإعدادات"
    if short == "ConcreteBlockSystemTest": label = "تفعيل نظام بلوك"
    if short == "ConcreteReservationDeliveryTest":
        key_name, label = "ConcreteReservationDelivery", "حجوزات الخرسانة ومتابعة التسليم — 8630"
    if short == "VehicleDirectoryTest":
        module, module_ar = "inventory", "المخازن"
        key_name, label = "VehicleOrders", "السيارات والسائقون وأذون الصرف والاستلام — 8637"
    if short == "AnalyticalStockMovementReportContentTest":
        label = "تقارير الأصناف التحليلية"
        module, module_ar = "inventory", "المخازن"
    if short.startswith("ConcreteCar") and not short.startswith("ConcreteDriver"): key_name="ConcreteCars"
    if short.startswith("ConcreteDriver"): key_name="ConcreteDrivers"
    if short in ("AccountGroupsCoverageTest", "AccountGroupListValuesTest", "AccountGroupFilterValuesTest"): key_name="AccountGroups"
    if short in ("ChartOfAccountsCoverageTest", "AccountTableValuesTest", "AccountTreeValuesTest"): key_name="ChartOfAccounts"
    if short in ("UsersCoverageTest", "UsersListValuesTest"): key_name="Users"
    if short in ("CarColorsCoverageTest", "CarColorsListValuesTest", "CarColorsBusinessTest"): key_name="CarColors"
    if short in ("SalesInvoiceCoverageTest","SalesInvoiceTaxReviewTest"):key_name="SalesInvoice";label="فاتورة المبيعات"
    if short in ("SalesListCoverageTest","InvoiceListTestCases"):key_name="SalesList";label="استعراض المبيعات"
    if short in ("PurchaseListCoverageTest", "PurchaseListFilterValuesTest"):
        key_name = "PurchaseList"
        label = "استعراض المشتريات"
    if short == "RestaurantProfitReportTest":
        label = "تقرير أرباح المطاعم والضريبة الإضافية"
    if short == "RestaurantAdditionalTaxReportContentTest":
        label = "تقرير ضريبة التبغ"
    if short == "CarShowroomReportContentTest":
        label = "تقارير مشتريات وأرصدة السيارات"
    if short in ("PurchaseInvoiceCoverageTest","PurchaseInvoiceTaxReviewTest"):key_name="PurchaseInvoice";label="فاتورة المشتريات"
    if short in ("PointOfSaleTest","PosInvoiceTaxReviewTest","PosDraftTest"):key_name="PointOfSale";label="فاتورة نقاط البيع"
    if short in ("RestaurantInvoiceTest","RestaurantInvoiceTaxReviewTest"):key_name="RestaurantInvoice";label="فاتورة المطعم"
    if short=="purchOrderTest":key_name="PurchaseOrder";label="أمر الشراء"
    if short=="ReturnOrderTest":key_name="PurchaseReturn";label="مرتجع المشتريات"
    if key_name=="ConcreteCars":label="سيارات الخرسانة"
    if key_name=="ConcreteDrivers":label="سائقو الخرسانة"
    if key_name=="CarColors":label="ألوان السيارات"
    if short=="ActivityMasterLifecycleTest":label="دورة البيانات الخاصة بالنشاط"
    if short=="ActivitySpecificScreenAccessTest":label="الشاشات الخاصة بالنشاط"
    if short.startswith("DealerDebt"):key_name="DealerDebt";label="أعمار ديون العملاء والموردين"
    if short.startswith("DealerStatement"):key_name="DealerStatement";label="كشف حساب العملاء والموردين"
    if short=="ProductListTest":label="قوائم الأسعار"
    if item["hr"]:
        label=data.get("title",short)
        if short.startswith("HrEmployee"):key_name="Employees";label="الموظفون وتبويبات بياناتهم"
    if short.startswith("ConstructionContract"): key_name="Contracts";label="العقود وتحويلها إلى فواتير"
    folder = "hr/screens" if item["hr"] else "business/"+acts[0].lower() if len(acts)==1 else "business/shared" if acts or module=="policies" else "modules/"+module
    if short == "ReservationProgressReportContentTest":
        # Retain the published sales-screen path while keeping the Concrete applicability rule.
        folder = "modules/sales"
    elif len(acts)==1:module_ar="بيزنس "+activities[acts[0]]
    elif folder=="business/shared":module_ar="قواعد البيزنس المشتركة"
    key=folder+"/"+slug(key_name)+"-testng.xml"
    group=groups.setdefault(key,dict(path="suites/"+key,label=label,module=module_ar,kind="شاشة",activities=acts,classes={}))
    group["classes"][name]=methods
    rule={"activities":acts}
    if short in ("SalesDashboardContentTest", "PurchaseDashboardContentTest", "BranchSettingsReadbackTest"): rule["profile"] = True
    code=(ROOT/"src/test/java"/(name.replace(".","/")+".java")).read_text(encoding="utf-8-sig")
    if re.search(r"BranchProfiles\.selected\(\)\s*\.orElseThrow",code) or "TaxReviewTest" in short:
        rule["profile"]=True
    if short in ("SalesNetBasedDraftTest", "PurchaseNetBasedDraftTest"):
        rule.update(taxes=["NetBased"], discounts=["Transaction"])
    if short == "ConcreteReservationDeliveryTest":
        rule.update(profile=True, taxes=["NetBased"])
    if short in ("RestaurantDiscountReferenceTest","RestaurantDiscountReportContentTest","TableQrReportContentTest"):
        rule.update(taxes=["NetBased"],additional=False)
    if short in ("ConcreteOperationalReportTest","ConcreteReservationReportTest","ReservationProgressReportContentTest","ItemStagnationReportContentTest","CostCenterReportContentTest","AdvanceConsumptionReportContentTest","ConstructionContractGuaranteeDiscountTest"):
        rule["taxes"]=["NetBased"]
    if "AdditionalTax" in short or short == "RestaurantProfitReportTest": rule["additional"]=True
    if short=="RestaurantItemBasedAdditionalTaxTest": rule["taxes"]=["ItemBased"]
    if short=="RestaurantAdditionalTaxSmokeTest": rule["taxes"]=["NetBased","PriceIncluded"]
    if short=="RestaurantAdditionalTaxReportContentTest": rule["taxes"]=["NetBased","PriceIncluded"]
    if short=="CarShowroomReportContentTest": rule["taxes"]=["NetBased"]
    if short in ("SelectedBranchSalesPolicyTest","SelectedRestaurantPolicyTest","BusinessProfileVerificationTest","ActivityMasterLifecycleTest","ActivitySpecificScreenAccessTest"): rule["profile"]=True
    if short in ("AccountPostingTest", "StocktakingAccountingTest"):
        rule.update(activities=["Public"], profile=True)
    rules[name]=rule
    (all_hr if item["hr"] else all_erp)[name]=methods

# Shared list families are restricted to the requested screen; module/all and regression
# contain each class once and retain every data-provider row.
basic="Plugin_ERP.Tests.LoginTest.BasicDataTest."
shared={basic+"BasicMasterListValuesTest",basic+"BasicMasterFilterValuesTest"}
for key in list(groups):
    if any(c in shared for c in groups[key]["classes"]):
        for cls in shared: groups[key]["classes"].pop(cls,None)
        if not groups[key]["classes"]: del groups[key]
basic_screens={"Bank":("BANK","البنوك"),"Payment":("PAYMENT","وسائل الدفع"),"Expenses":("EXPENSE","المصروفات"),"Revenues":("INCOME","الإيرادات"),"Area":("AREA","المناطق"),"Cash":("SAFE","الخزن"),"Store":("STORE","المخازن الأساسية"),"DisEnt":("DESTINATION","جهات الصرف"),"RoutLine":("STATUS","حالة خط السير")}
for primary,(token,label) in basic_screens.items():
    key="modules/basic-data/"+slug(primary)+"-testng.xml"
    g=groups.setdefault(key,dict(path="suites/"+key,label=label,module="البيانات الأساسية",kind="شاشة",activities=[],classes={}))
    g["label"]=label;g["rows"]={}
    for cls in shared:
        if cls.endswith("FilterValuesTest"):
            if token=="BANK":continue
            g["classes"][cls]=[m for m in all_erp[cls] if (m=="bothOwnedRowsShowCorrectValuesInListsWithoutSearch")== (token in ("STORE","DESTINATION"))]
        else:g["classes"][cls]=all_erp[cls]
        g["rows"][cls]=token
    for suffix in ({"Bank":["BankListFilterValuesTest"],"RoutLine":["RouteStatusListValuesTest"]}.get(primary,[])):
        cls=basic+suffix;g["classes"][cls]=all_erp[cls]
        for other in list(groups):
            if other!=key and cls in groups[other]["classes"]:
                del groups[other]["classes"][cls]
                if not groups[other]["classes"]:del groups[other]

def move_shared(cls, destinations):
    for key in list(groups):
        groups[key]["classes"].pop(cls,None)
        if not groups[key]["classes"]:del groups[key]
    for prefix,token,methods in destinations:
        key=next(k for k,g in groups.items() if prefix in g["classes"])
        groups[key]["classes"][cls]=methods
        if token is not None:groups[key].setdefault("rows",{})[cls]=token

dealer="DealerModelTest.DealerListValuesTest"
move_shared(dealer,[("DealerModelTest."+p,t,all_erp[dealer]) for p,t in [("CustomersTest","CUSTOMERS"),("SupplierTest","SUPPLIERS"),("AgentTest","AGENTS"),("CustomerClassificationTest","CUSTOMERCLASS"),("MainDealerTest","MAINDEALERS")]])
typed="FinancialMovementsTest.FinancialTypedListValuesTest"
move_shared(typed,[("FinancialMovementsTest.ExpenseMovementTest","false",all_erp[typed]),("FinancialMovementsTest.OtherRevenueMovementTest","true",all_erp[typed])])
other="FinancialMovementsTest.OtherFinancialListValuesTest"
move_shared(other,[("FinancialMovementsTest.CustomerDiscountNoticeTest","false",["discountListShowsItsOwnDealerDateAndValue"]),("FinancialMovementsTest.SupplierDiscountNoticeTest","true",["discountListShowsItsOwnDealerDateAndValue"]),("FinancialMovementsTest.TransfersAndSettlementsTest",None,[m for m in all_erp[other] if m!="discountListShowsItsOwnDealerDateAndValue"])])
planning="Invoice.SalesPlanningListValuesTest"
move_shared(planning,[("Invoice.QuotationTest","QUOTATION",[m for m in all_erp[planning] if not m.startswith("order")]),("Invoice.SalesOrderTest","ORDER",[m for m in all_erp[planning] if not m.startswith("quotation")])])
warehouse="StoreTest.StoreCodeFilterValuesTest"
warehouse_code_methods = all_erp[warehouse]
warehouse_generic = [m for m in warehouse_code_methods if "Exchange" not in m and "Manufacturing" not in m]
move_shared(warehouse, [
    ("StoreTest.AdditionOrderTest", "ADDITION", warehouse_generic),
    ("StoreTest.TransBetweenStoreTest", "TRANSFER", warehouse_generic),
    ("StoreTest.ExchangeOrderTest", None, [m for m in warehouse_code_methods if "Exchange" in m]),
    ("StoreTest.ManufacturingTest", None, [m for m in warehouse_code_methods if "Manufacturing" in m]),
])
purchase="Purches.PurchaseDocumentListValuesTest"
move_shared(purchase,[("Purches.PurchaseInvoiceCoverageTest","INVOICE",all_erp[purchase]),("Purches.purchOrderTest","ORDER",all_erp[purchase]),("Purches.ReturnOrderTest","RETURN",all_erp[purchase])])


# One public suite per screen. Supporting scenario families join the screen selection.
screen_merges = {
    "business/restaurant/restaurant-minimum-additional-tax-testng.xml": "business/restaurant/restaurant-invoice-testng.xml",
    "business/restaurant/restaurant-additional-tax-smoke-testng.xml": "business/restaurant/restaurant-invoice-testng.xml",
    "business/restaurant/restaurant-item-based-additional-tax-testng.xml": "business/restaurant/restaurant-invoice-testng.xml",
    "modules/accounting/voucher-content-testng.xml": "modules/accounting/vouchers-testng.xml",
    "modules/dealers/route-visit-testng.xml": "modules/dealers/rout-line-testng.xml",
    "modules/inventory/stocktaking-draft-testng.xml": "modules/inventory/stocktaking-testng.xml",
    "modules/inventory/warehouse-end-to-end-testng.xml": "modules/inventory/trans-between-store-testng.xml",
    "modules/products/unit-list-testng.xml": "modules/products/unit-testng.xml",
    "modules/sales/actions-search-testng.xml": "modules/sales/actions-testng.xml",
}

screen_merges.update({
    "modules/basic-data/taype-of-discount-testng.xml": "modules/basic-data/discount-type-testng.xml",
    "modules/sales/sales-final-rounding-testng.xml": "modules/sales/sales-invoice-testng.xml",
    "modules/sales/sales-net-based-draft-testng.xml": "modules/sales/sales-invoice-testng.xml",
    "modules/sales/selected-branch-sales-policy-testng.xml": "modules/sales/sales-invoice-testng.xml",
    "modules/sales/linked-sales-return-testng.xml": "modules/sales/sales-return-testng.xml",
    "modules/purchases/purchase-net-based-draft-testng.xml": "modules/purchases/purchase-invoice-testng.xml",
    "modules/purchases/purchase-smoke-testng.xml": "modules/purchases/purchase-invoice-testng.xml",
    "modules/purchases/purchase-linked-testng.xml": "modules/purchases/purchase-return-testng.xml",
    "business/restaurant/restaurant-additional-tax-boundary-testng.xml": "business/restaurant/restaurant-invoice-testng.xml",
    "business/restaurant/restaurant-discount-reference-testng.xml": "business/restaurant/restaurant-invoice-testng.xml",
    "business/restaurant/selected-restaurant-policy-testng.xml": "business/restaurant/restaurant-invoice-testng.xml",
    "modules/sales/stocktaking-accounting-testng.xml": "modules/inventory/stocktaking-testng.xml",
    "hr/screens/hr-dashboard-financial-testng.xml": "hr/screens/hr-dashboard-testng.xml",
    "hr/screens/hr-master-export-testng.xml": "hr/screens/hr-master-lifecycle-testng.xml",
    "hr/screens/hr-master-fields-testng.xml": "hr/screens/hr-master-lifecycle-testng.xml",
    "hr/screens/hr-master-table-testng.xml": "hr/screens/hr-master-lifecycle-testng.xml",
    "hr/screens/hr-movement-export-testng.xml": "hr/screens/hr-movement-documents-testng.xml",
    "hr/screens/hr-movement-printing-testng.xml": "hr/screens/hr-movement-documents-testng.xml",
    "hr/screens/hr-movement-required-fields-testng.xml": "hr/screens/hr-movement-documents-testng.xml",
    "hr/screens/hr-movement-search-testng.xml": "hr/screens/hr-movement-documents-testng.xml",
    "hr/screens/hr-calculated-movement-protection-testng.xml": "hr/screens/hr-movement-documents-testng.xml",
    "hr/screens/hr-payroll-hire-date-testng.xml": "hr/screens/hr-payroll-cases-testng.xml",
    "hr/screens/hr-payroll-output-testng.xml": "hr/screens/hr-payroll-cases-testng.xml",
    "hr/screens/hr-report-parameter-filters-testng.xml": "hr/screens/hr-reports-testng.xml",
    "hr/screens/hr-movement-reports-testng.xml": "hr/screens/hr-reports-testng.xml",
    "hr/screens/hr-annual-salary-report-testng.xml": "hr/screens/hr-reports-testng.xml",
})
for previous, current in screen_merges.items():
    if previous not in groups:
        continue
    source_group = groups.pop(previous)
    target_group = groups[current]
    for cls, methods in source_group["classes"].items():
        target_group["classes"].setdefault(cls, []).extend(methods)
        target_group["classes"][cls] = sorted(set(target_group["classes"][cls]))
    for cls, token in source_group.get("rows", {}).items():
        existing = target_group.setdefault("rows", {}).get(cls, token)
        if existing != token:
            raise ValueError("Conflicting data-row scope for " + cls)
        target_group["rows"][cls] = token


module_only = {}
for key in list(groups):
    # Multi-screen journeys and infrastructure contracts belong to the module selection.
    if "-end-to-end-" in key or key.endswith((
        "/business-profile-verification-testng.xml", "/activity-specific-screen-access-testng.xml",
        "/activity-master-lifecycle-testng.xml", "/restaurant-screen-access-testng.xml",
        "/financial-fixture-testng.xml", "/dealer-test-data-testng.xml")):
        group = groups.pop(key)
        folder = key.rsplit("/", 1)[0]
        module_only.setdefault(folder, {"module": group["module"], "classes": {}})
        for cls, methods in group["classes"].items():
            module_only[folder]["classes"].setdefault(cls, set()).update(methods)

screen_labels = {
    "business/carshowroom/car-showroom-sales-testng.xml": "فاتورة مبيعات السيارات",
    "business/concrete/concrete-operational-report-testng.xml": "تقارير حركة سيارات وسائقي ومشاريع الخرسانة",
    "business/concrete/concrete-report-request-testng.xml": "معاينة تقارير الخرسانة والفرع المحدد",
    "business/concrete/concrete-reservation-report-testng.xml": "تقرير حجوزات الخرسانة",
    "business/concrete/concrete-projects-testng.xml": "مشاريع الخرسانة",
    "business/concrete/max-temperatures-testng.xml": "أقصى درجة حرارة",
    "business/restaurant/restaurant-additional-tax-order-testng.xml": "طلبات المطعم — الضريبة الإضافية والمخزون",
    "business/restaurant/restaurant-additional-tax-return-testng.xml": "مرتجع المطعم — استرداد الضريبة الإضافية",
    "modules/basic-data/discount-type-testng.xml": "أنواع الخصومات",
    "modules/basic-data/treasury-handover-testng.xml": "استلام الخزينة",
    "modules/finance/customer-discount-notice-testng.xml": "إشعار خصم عميل",
    "modules/finance/supplier-discount-notice-testng.xml": "إشعار خصم مورد",
    "modules/sales/actions-testng.xml": "إجراءات فواتير المبيعات",
    "modules/sales/posting-testng.xml": "قيد وترحيل فواتير المبيعات",
    "modules/sales/under-review-testng.xml": "فاتورة مبيعات تحت الإجراء",
    "modules/settings/zatca-configuration-testng.xml": "إعدادات الربط مع هيئة الزكاة والضريبة والجمارك",

    "hr/screens/hr-dashboard-testng.xml": "لوحة معلومات شؤون الموظفين",
    "hr/screens/hr-master-lifecycle-testng.xml": "تعريفات شؤون الموظفين",
    "hr/screens/hr-movement-documents-testng.xml": "حركات الموظفين",
    "hr/screens/hr-payroll-cases-testng.xml": "الرواتب",
    "hr/screens/hr-reports-testng.xml": "تقارير شؤون الموظفين",
    "hr/screens/hr-advance-payment-testng.xml": "سلف الموظفين",
    "hr/screens/hr-adjustment-lifecycle-testng.xml": "الاستحقاقات والاستقطاعات",
    "hr/screens/hr-salary-item-lifecycle-testng.xml": "بنود الرواتب",
    "hr/screens/hr-vacation-request-testng.xml": "طلبات الإجازات",
    "business/restaurant/table-qr-report-content-testng.xml": "تقرير QR الطاولات",
    "business/restaurant/restaurant-discount-report-content-testng.xml": "تقرير خصومات المطاعم",
    "modules/point-of-sale/point-customer-report-content-testng.xml": "تقرير عملاء نقاط البيع",
    "modules/sales/accounting-report-content-testng.xml": "تقرير حسابات الفواتير",
    "modules/sales/cost-center-report-content-testng.xml": "تقرير مراكز التكلفة",
    "modules/sales/financial-statement-report-content-testng.xml": "القوائم المالية",
    "modules/sales/advance-consumption-report-content-testng.xml": "تقرير استهلاك الدفعات المقدمة",
    "modules/sales/item-stagnation-report-content-testng.xml": "تقرير الأصناف الراكدة",
    "modules/sales/stock-movement-report-content-testng.xml": "تقرير حركة المخزون",
    "modules/sales/stock-report-content-testng.xml": "تقرير رصيد المخزون",
    "modules/settings/report-navigation-testng.xml": "دليل التقارير",
}
for key, label in screen_labels.items():
    if key in groups:
        groups[key]["label"] = label

posting = groups.get("modules/accounting/account-posting-testng.xml")
if posting:
    posting["label"] = "الترحيل إلى الحسابات وإلغاء الترحيل"
    posting["activities"] = ["Public"]
    posting["classes"]["Invoice.StocktakingAccountingTest"] = all_erp["Invoice.StocktakingAccountingTest"]

vehicle_group = groups.get("modules/inventory/vehicle-orders-testng.xml")
if vehicle_group:
    for cls, methods in {
        "StoreTest.ExchangeOrderTest": ["vehicleIssueRetainsCarAndReducesStock", "issueReportMatchesSelectedVehicle"],
        "StoreTest.AdditionOrderTest": ["vehicleReceiptRetainsCarAndIncreasesStock", "receiptReportMatchesSelectedVehicle"],
    }.items():
        if not set(methods).issubset(all_erp[cls]):
            raise ValueError("Incomplete story 8637 selection in " + cls)
        vehicle_group["classes"][cls] = methods

aggregates=defaultdict(dict)
for key,g in sorted(groups.items()):
    if not g["classes"]:continue
    write_suite(OUT/key,g["label"],g["classes"],g.get("rows"))
    methods=[c+"#"+m for c,ms in sorted(g["classes"].items()) for m in sorted(ms)]
    examples=list(dict.fromkeys(titles[m] for m in methods if m in titles))[:8]
    entries.append({k:v for k,v in g.items() if k not in ("classes","rows")}|dict(count=len(methods),methods=methods,examples=examples))
    for cls,picks in g["classes"].items():
        aggregates[key.rsplit("/",1)[0]].setdefault(cls,set()).update(picks)
for folder, extra in module_only.items():
    classes = aggregates.setdefault(folder, {})
    for cls, methods in extra["classes"].items():
        classes.setdefault(cls, set()).update(methods)
    if not any(k.startswith(folder + "/") for k in groups):
        groups[folder + "/__module_metadata"] = dict(module=extra["module"], activities=[], classes={})
for folder,classes in sorted(aggregates.items()):
    module_label = next(g["module"] for k,g in groups.items() if k.startswith(folder+"/"))
    if folder.startswith("business/"):
        module_label = module_label.removeprefix("بيزنس ").replace("قواعد البيزنس المشتركة", "قواعد الأنشطة المشتركة")
    label = module_label + " — جميع الاختبارات"
    write_suite(OUT/folder/"all-testng.xml",label,classes)
    candidates=[g["activities"] for k,g in groups.items() if k.startswith(folder+"/")]
    acts=sorted(set(a for values in candidates for a in values)) if all(candidates) else []
    entries.append(dict(path="suites/"+folder+"/all-testng.xml",label=label,module=next(g["module"] for k,g in groups.items() if k.startswith(folder+"/")),kind="موديول كامل",activities=acts,count=sum(map(len,classes.values())),methods=[c+"#"+m for c,ms in sorted(classes.items()) for m in sorted(ms)]))

# The comprehensive entry includes every enabled functional family, once. Activity and
# policy applicability is evaluated before execution by the existing business listener.
write_suite(RES/"regression-testng.xml","Regression - All ERP functional cases",all_erp,level="Regression")
for level in ("smoke","sanity","e2e","regression"):
    path=OUT/"levels"/(level+"-testng.xml");path.parent.mkdir(parents=True,exist_ok=True)
    path.write_text('<?xml version="1.0" encoding="UTF-8"?>\n<!DOCTYPE suite SYSTEM "https://testng.org/testng-1.0.dtd">\n<suite name="'+level+'" parallel="none"><suite-files><suite-file path="../../'+level+'-testng.xml"/></suite-files></suite>\n')
    inventory=json.loads((ROOT/"target/documentation-suite-inventory.json").read_text())
    picks=sorted(c+"#"+m for c,ms in all_erp.items() for m in ms) if level=="regression" else sorted(set(next(s["cases"] for s in inventory if s["file"]=="src/test/resources/"+level+"-testng.xml")))
    entries.insert(0,dict(path="suites/levels/"+level+"-testng.xml",label={"smoke":"Smoke — فحص سريع","sanity":"Sanity — فحص مركّز","e2e":"E2E — دورة عمل كاملة","regression":"Regression — اختبارات شاملة"}[level],module="ملفات التشغيل الرئيسية",kind="مستوى تشغيل",activities=[],count=len(picks),methods=picks))
catalog=dict(version=1,entries=entries,rules=rules,excluded=omitted,erpMethods=sum(map(len,all_erp.values())),hrMethods=sum(map(len,all_hr.values())),sourceMethods=sum(len(c["methods"]) for c in source),legacyCompatibility="Former root review paths resolve through path-aliases.json; review XML lives under its module. Advanced mode exposes review tools.")
pagination_case = "Invoice.InvoiceListTestCases#PreviousIsDisabledOnFirstInvoicePage"
catalog["intentionalNotExecuted"] = [
    dict(method=pagination_case, status="NOT_EXECUTED",
         reason="مستبعد بقرار صاحب المشروع لتكلفة Pagination",
         restore="-Dtests.pagination.enabled=true")
]
for entry in entries:
    omitted_count = entry.get("methods", []).count(pagination_case)
    if omitted_count:
        entry["intentionalNotExecutedCount"] = omitted_count
        entry["defaultRunnableMethodCount"] = entry["count"] - omitted_count
# Read-only report checks stay out of the functional regression, yet Studio lists them.
report_modules = [("sales", "Sales", "المبيعات"), ("purchase", "Purchase", "المشتريات"), ("item", "Item", "الأصناف"),
                  ("customer", "Customer", "العملاء"), ("supplier", "Supplier", "الموردين"), ("account", "Account", "الحسابات")]
report_case = "ReportSmoke.{}ReportsSmokeTest#reportOpensAndReturnsData".format
report_entries = [("reports-regression-testng.xml", "تقارير ريجريشن — كل التقارير", "موديول كامل",
                   [report_case(cls) for _, cls, _ in report_modules])]
report_entries += [("suites/report-smoke/" + key + "-testng.xml", "تقارير سموك — " + arabic, "شاشة", [report_case(cls)])
                   for key, cls, arabic in report_modules]
for path, label, kind, methods in report_entries:
    entries.append(dict(path=path, label=label, module="التقارير", kind=kind, activities=[],
                        count=len(methods), methods=methods, examples=[]))
# The customer app exists on the Test environment only, so Studio lists it outside the regression.
app_cases = [
                    "DealerModelTest.CustomerAppLinkTest#CAL_01_tabDefaultsForNewCustomerAccount",
                    "DealerModelTest.CustomerAppLinkTest#CAL_02_savedSettingsSurviveReload",
                    "DealerModelTest.CustomerAppLinkTest#CAL_03_duplicateUserNameIsRejected",
                    "DealerModelTest.CustomerAppLinkTest#CAL_04_passwordRequiresUserName",
                    "DealerModelTest.CustomerAppLinkTest#CAL_05_temporaryPasswordOnlyOpensPasswordChange",
                    "DealerModelTest.CustomerAppLinkTest#CAL_06_customerOrderReachesTheCompany",
                    "DealerModelTest.CustomerAppLinkTest#CAL_07_disableRevokesSessionsAndLogin",
                    "DealerModelTest.CustomerAppLinkTest#CAL_08_resetReplacesPasswordAndSession",
                    "DealerModelTest.CustomerAppLinkTest#CAL_09_customerWithAppSettingsCanBeDeleted",
                    "DealerModelTest.CustomerAppLinkTest#CAL_10_whatsAppMessageCarriesTheSignInDetails",
                    "DealerModelTest.CustomerAppLinkTest#CAL_11_customerPriceListComesBeforeTheAgentList",
                    "DealerModelTest.CustomerAppLinkTest#CAL_12_orderGoesToTheAgentStore",
                    "FinancialMovementsTest.CustomerAppStatementTest#CAL_13_statementShowsOwnInvoiceAndReceipt",
]
entries.append(dict(path="suites/modules/dealers/customer-app-link-testng.xml",
                    label="ربط العميل بتطبيق العملاء — 8503", module="المتعاملون", kind="شاشة", activities=[],
                    count=len(app_cases), methods=app_cases,
                    examples=["العملاء — تبويب الربط مع تطبيق العملاء والسماح بالدخول", "تطبيق العملاء — الدخول وطلب أمر البيع وكشف الحساب", "تعمل على بيئة الاختبار فقط"]))
alias_file = OUT / "path-aliases.json"
aliases = json.loads(alias_file.read_text(encoding="utf8")) if alias_file.exists() else {}
aliases.update({"suites/" + old: "suites/" + new for old, new in screen_merges.items()})
alias_file.write_text(json.dumps(aliases, indent=2) + "\n", encoding="utf8")
(OUT/"catalog.json").write_text(json.dumps(catalog,ensure_ascii=False,indent=2)+"\n",encoding="utf8")
managed={e["path"] for e in entries}
for stale in OUT.rglob("*-testng.xml"):
    if stale.relative_to(RES).as_posix() not in managed and "/reviews/" not in stale.as_posix() and "جميع الحالات المتاحة حاليًا" in stale.read_text(encoding="utf8"):
        stale.unlink()
(ROOT/"target/suite-reorganization-validation.json").write_text(json.dumps(dict(erp=catalog["erpMethods"],hr=catalog["hrMethods"],source=catalog["sourceMethods"],excluded=sum(len(c["methods"]) for c in omitted),screens=len(groups),entries=len(entries)),indent=2)+"\n")
print(json.dumps(dict(erp=catalog["erpMethods"],hr=catalog["hrMethods"],entries=len(entries))))
