"""Merge Test branch and report cases by immutable ID without resetting manual execution."""
from itertools import product
from pathlib import Path
import json
import re

ROOT = Path(__file__).resolve().parents[1]
REFERENCE = ROOT / "docs/testing/report-tab-reference.json"
SUITE = "test-branch-policies-testng.xml"
ACTIVITIES = {"PUBLIC":"عام", "RESTAURANT":"مطاعم", "CONSTRUCTION":"مقاولات",
              "CONCRETE":"خرسانة", "CAR_SHOWROOM":"معرض سيارات"}
BRANCH = "CoverageTest.TestBranchPolicyReviewTest#"
SETTING = "الإعدادات والصلاحيات"
FIELDS = {
    "minSalesPricePolicy":"الحد الأدنى لسعر البيع",
    "negativeItemBalancePolicy":"السماح بالرصيد السالب",
    "enableCostCenters":"مراكز التكلفة",
    "enableLoyaltyPointsSystem":"نقاط الولاء",
    "allowBypassCreditLimit":"تجاوز الحد الائتماني",
    "isItemTransactionLineDuplicate":"تكرار الصنف في المستند",
    "enableStorageTransferAcceptance":"قبول التحويل المخزني",
    "enableBlockSystem":"نظام البلوك في نشاط الخرسانة",
}

def combinations():
    for a in ACTIVITIES:
        for p in product(("TRANSACTION","ITEMS"), ("NET_BASED","ITEM_BASED","PRICE_INCLUDED"),
                         ("PERIODIC","CONTINUOUS"), (False,True) if a=="RESTAURANT" else (False,),
                         (False, True), (False, True), ("PricesAverage","LastPrice")):
            yield (a, *p)

def row(number, title, data, steps, expected, method, *, screen="إعدادات الفرع",
        group=SETTING, activity="جميع الأنشطة", related="", checks="قراءة الإعدادات بعد إعادة فتح النموذج"):
    case_id = f"ERP-{number}"
    return dict(id=case_id, screen=screen, title=title, group=group, type="حالة وظيفية", priority="عالية",
                pre="سجّل الدخول إلى بيئة الاختبار بحساب مخوّل. ثبّت الفرع والسنة المالية وسجّل القيم المرجعية قبل البدء. استخدم فرع التجربة الجديد وحده عند التعديل.",
                data=data, steps="\n".join(f"{i}. {s}" for i,s in enumerate(steps,1)), expected=expected,
                cleanup="احتفظ بالفرع وبيانات التجربة. أعد الإعداد المؤقت إلى قيمته الأصلية بعد التحقق، ولا تعدّل أي فرع سابق.",
                reason="سجّل الفرع والنشاط والخطوة والقيمة الفعلية. عند غياب الصلاحية أو البيانات سجّل العائق ولا تحتسب الحالة ناجحة.",
                scope="بيئة الاختبار فقط", status="لم يُنفذ", auto=checks, reference=related or method,
                source=method+"["+case_id+"]", suites=[SUITE], descriptionStatus="موصوفة",
                section=group,activity=activity)

def branch_cases():
    yield row(1811,"ثبات سياسة التكلفة بعد إعادة فتح الفرع","فرع بمتوسط الأسعار وآخر بآخر سعر، مع تسجيل السياسة المطلوبة لكل منهما.",
              ["افتح إعدادات الفرع وطابق اسمه مع فرع التجربة.","راجع سياسة التكلفة ثم أعد فتح النموذج من جلسة الفرع نفسه.","قارن الاختيارين بالقيمة المحددة عند الإنشاء."],
              "تظهر السياسة المختارة في الحقل الصحيح في القراءتين دون استبدالها بالقيمة الافتراضية.",BRANCH+"costPolicyIsVisibleAfterReload")
    yield row(1812,"استقلال تحديث رصيد الصنف في البيع والشراء","جرّب الحالات الأربع لتفعيل تحديث رصيد البيع والشراء أو إيقافه، بما فيها الحالتان المتعاكستان.",
              ["سجّل اختياري البيع والشراء عند تجهيز الفرع.","افتح الإعدادات وقارن كل اختيار على حدة.","حدّث الصفحة وأعد المقارنة قبل إجراء أي حركة."],
              "يطابق كل اختيار قيمته المستقلة قبل التحديث وبعده. تُراجع حركة المخزون في حالات المستندات المنفصلة.",BRANCH+"stockEffectFlagsMatchRequest")
    yield row(1813,"الضريبة الإضافية بحسب النشاط","مطعم مفعّل بنسبة ١٠٠٪ وفق تجهيز الاختبار، ومطعم غير مفعّل، وفرع من نشاط آخر.",
              ["طابق النشاط مع الفرع المحدد.","راجع حالة الضريبة الإضافية، ثم النسبة في حالة التفعيل.","أعد تحميل الإعدادات وقارنها بطلب الإنشاء."],
              "يُحفظ التفعيل والنسبة في المطعم المفعّل وحده. لا تُستنتج قيمة النسبة عند التعطيل.",BRANCH+"additionalTaxMatchesRequest")
    yield row(1814,"ثبات خيارات الفرع عند تحديث الصفحة","سجّل أسماء الخيارات وقيمها الفعلية، ومنها قوائم الأسعار التي يفعّلها تجهيز الفرع.",
              ["افتح بيانات الفرع ثم إعداداته.","دوّن حالات المفاتيح والسياسات المتاحة دون تغيير.","أعد فتح الفرع وقارن الخيارات واحدًا بواحد."],
              "تبقى هوية الفرع وقيم الخيارات ثابتة، وتظل قوائم الأسعار مفعّلة في فرع التجربة.",BRANCH+"savedOptionsSurviveReload")
    yield row(1815,"تطابق النشاط وقائمة الشاشات مع الفرع المحدد","فرع مستقل لكل نشاط، بنفس الصلاحيات والسنة المالية.",
              ["افتح القائمة الرئيسية وسجّل الشاشات وروابط التقارير المتاحة.","حدّث الجلسة وتحقق من اسم الفرع والنشاط.","قارن روابط القائمة قبل التحديث وبعده وسجّل الاختلافات بين الأنشطة."],
              "يظل الفرع والنشاط وقائمة المسارات الداخلية ثابتة بعد التحديث. لا يُستنتج منع الصلاحية من غياب رابط.",BRANCH+"navigationRetainsSelectedActivity",
              checks="ثبات قائمة الروابط داخل الفرع وتسجيلها للمقارنة بين الأنشطة")
    for i,(key,label) in enumerate(FIELDS.items(),1816):
        policy=key.endswith("Policy")
        yield row(i,"تغيير إعداد «"+label+"» واستعادته",
                  ("اختبر عدم التقييد والتحذير والمنع بالتتابع." if policy else "اختبر التفعيل ثم التعطيل.")+" دوّن القيمة الأصلية.",
                  ["تأكد من هوية الفرع الجديد ومن القيمة الأصلية.","غيّر هذا الإعداد وحده واحفظ ثم أعد فتح النموذج لكل قيمة.","طابق الإعداد وبقية السياسات مع القيم المطلوبة.","استعد القيمة الأصلية وتأكد من ثباتها بعد إعادة الفتح."],
                  "تظهر كل قيمة محفوظة في الفرع المقصود فقط وتعود القيمة الأصلية في النهاية. لا تتغير السياسات الأساسية الأخرى.",
                  BRANCH+"ownedSettingRoundTrip",activity="خرسانة" if key=="enableBlockSystem" else "جميع الأنشطة",
                  checks="حفظ عبر تجهيز الفرع المملوك، وقراءة النموذج واستعادة القيمة. سلوك المستندات مستقل.")
    yield row(1824,"حصر الفروع المتاحة ومطابقة تفاصيل كل فرع","كامل صفحات قائمة الفروع المصرّح بها للحساب نفسه في بيئة الاختبار.",
              ["سجّل إجمالي الفروع ثم اجمع معرفات الصفوف من كل الصفحات.","افتح تفاصيل كل فرع للقراءة وقارن المعرف والنشاط والضريبة والخصم والجرد والتكلفة.","راجع إجمالي المعرفات الفريدة وسجّل كل فرع تعذرت قراءته."],
              "لا يوجد فرع مكرر أو مفقود. تتطابق هوية كل فرع مع تفاصيله ولا يتغير الفرع النشط أو أي إعداد.",
              BRANCH+"accessibleBranchDetailsAreComplete",screen="الفروع",checks="اكتمال الصفحات وتطابق معرّفات التفاصيل ووجود السياسات")
    yield row(1825,"عزل نتيجة التقرير عند تغيير الفرع","فرعان مملوكان بهما حركتان مميزتان في الفترة نفسها وصلاحية عرض الفرعين.",
              ["اعرض تقرير المبيعات للفرع الأول فقط ثم سجّل رقم الحركة وقيمتها.","انتقل إلى الفرع الثاني وحده وكرر الاستعراض للفترة نفسها.","ارجع إلى الفرع الأول وراجع نطاق الفروع والإجمالي مجددًا."],
              "تعرض كل نتيجة الحركات الواقعة في نطاق الفرع المحدد فقط. لا ينتقل إجمالي الفرع السابق إلى الفرع الحالي.",
              "Manual.TestBranch#crossBranchSales",screen="تقارير المبيعات",group="المبيعات",checks="يدوية فقط")
    yield row(1826,"تجميع الفروع المسموح بها دون تكرار","فرعان معزولان لهما قيدان مرحّلان معلومَا المبلغ والحساب والعملة، ومستخدم مخوّل بعرضهما فقط.",
              ["استعرض كشف الأستاذ للحساب والفترة لكل فرع على حدة.","فعّل عرض جميع الفروع المتاحة للمستخدم مع ثبات الفترة.","طابق مجموع المدين والدائن وأرقام القيود، ثم ألغِ العرض المجمّع."],
              "يطابق مجموع المدين والدائن مجموع الفرعين كلٌّ على حدة، ولا يتكرر قيد أو يظهر قيد من خارج الصلاحية. يعود النطاق المحدد عند إلغاء التجميع.",
              "Manual.TestBranch#combinedLedger",screen="تقارير الحسابات",group="الحسابات العامة",checks="يدوية فقط")

    for item in json.loads((ROOT/"docs/testing/test-branch-fields.json").read_text(encoding="utf-8")):
        number=int(item["case"].split("-")[1])
        if number<1911:
            continue
        label=item["label"]
        case=row(number,"مطابقة إعداد «"+label+"» بعد إعادة الفتح",
                 "بيانات الفرع المحفوظة قبل الفحص، مع تسجيل قيمة «"+label+"» من مصدر القراءة المصرّح به.",
                 ["تأكد من اسم الفرع والنشاط وسجّل قيمة «"+label+"» المحفوظة.",
                  "افتح نموذج الفرع وحدد حالة الخيار إن كان ظاهرًا، ثم أعد تحميله دون حفظ.",
                  "قارن القيمة قبل التحديث وبعده بالأصل. سجّل عدم ظهور الحقل منفصلًا عن اختلاف القيمة."],
                 "تطابق القيمة المقروءة في المرتين السجل المحفوظ للفرع نفسه ولا يجري أي حفظ أو طباعة أو إرسال.",
                 BRANCH+"savedOptionsSurviveReload",checks="مطابقة بيانات النموذج بالسجل المحفوظ قبل التحديث وبعده. مراجعة العرض المرئي يدوية.")
        case["field"]=item["field"]
        yield case

def smoke_sources():
    sources={}
    for file in (ROOT/"src/test/java/ReportSmoke").glob("*ReportsSmokeTest.java"):
        text=file.read_text(encoding="utf-8")
        route=re.search(r'return "([^"]+)";',text)[1]
        for title,required,button in re.findall(r'(?:report|new Report)\("([^"]+)"(?:, "([^"]+)")?(?:, false)?\)(?:\.button\("([^"]+)"\))?',text):
            sources[(route,title)]=(file.stem,required,button)
    return sources

def report_cases():
    smoke=smoke_sources()
    for ref in json.loads(REFERENCE.read_text(encoding="utf-8"))["reports"]:
        route,title=ref["route"],ref["title"]
        number=int(ref["id"].split("-")[1])
        cls,required,button=smoke.get((route,title),("","",""))
        labels="، ".join(dict.fromkeys(ref["labels"][:5]))
        controls=" أو ".join(ref["buttons"]) or button or "الاستعراض المتاح"
        concrete=route=="concrete-reports"
        group=("الحسابات العامة" if "accounts" in route else "المتعاملون" if "customers" in route
               else "المخازن" if "items" in route else "المشتريات" if "purchase" in route else "المبيعات")
        target=BRANCH+"reportTabsAreSelectable"
        related=(f"ReportSmoke.{cls}#reportOpensAndReturnsData" if cls else
                 "CoverageTest.ConcreteReportRequestTest#nativePreviewUsesSelectedReportAndCurrentBranch" if concrete else
                 {1906:"Invoice.AnalyticalStockMovementReportContentTest#stockMovementReportMatchesSavedSaleAndKnownRemainingBalance",
                  1907:"FinancialMovementsTest.AnalyticalCustomerReportSelectionTest#selectedCustomerAndOwnedBranchReachAnalyticalReport",
                  1908:"GenralAccountantTest.AnalyticalAccountReportSelectionTest#selectedAccountAndOwnedBranchReachAnalyticalReport"}.get(number,""))
        fixture=ORACLES[number-1831]
        data="جهّز "+fixture+"، وسجّل القيم المرجعية من المصدر قبل فتح التقرير."
        choice=("اختر «"+required+"» من بيانات التجربة. " if required else "")
        steps=["افتح «"+ref.get("catalogue",ref["screen"])+"» واختر «"+title+"» وتأكد من الفرع والسنة.",
               choice+"حدّد نطاقًا يشمل العينة باستخدام المتاح من المرشحات التالية «"+labels+"».",
               "استخدم «"+controls+"». طابق العينة مع المصدر ثم غيّر أحد المرشحات لاستبعادها وأعد العرض.",
               "أعد النطاق الأول وتحقق من رجوع النتيجة دون تكرار. عند توافر التفصيلي والإجمالي طابق مجموع التفاصيل بالإجمالي."]
        expected="تطابق العينة الأصلية مصدرها داخل النطاق، وتختفي خارجه، ولا تختلط بيانات الفروع أو تتكرر. تُطابق القيم بدقة المستند المعروضة."
        if number in (1861,1867):
            steps[-1]="أعد اختيار العينة الأصلية وراجع الرمز والمعرّف المقابل دون طباعة فعلية."
            expected="يخص الرمز الصنف أو الطاولة المختارة وحدها ويتبدل مع الاختيار دون طباعة أو تعديل بيانات."
        case=row(number,"مراجعة نطاق ونتيجة «"+title+"»",data,steps,expected,target,group=group,
                 screen=ref.get("catalogue",ref["screen"]),activity="خرسانة" if concrete else "حسب ظهور التقرير وصلاحية المستخدم",
                 related=related,checks="فتح التبويب ومراجعة هوية الفرع. "+("فحص معاينة مستقل." if cls else "مرجع إضافي جزئي.")+" مطابقة القيم يدويًا.")
        case["cleanup"]="أغلق المعاينة دون تصدير أو إرسال أو طباعة. احتفظ ببيانات الفرع."
        case["filter"]=title
        if cls:
            case["suites"].append(cls.replace("ReportsSmokeTest","").lower()+"-testng.xml")
        yield case

ORACLES = """فاتورة بيع معلومة الخصم والضريبة وأخرى خارج الفترة
فاتورتين لهما تاريخا استحقاق مختلفان مع ثبات تاريخ البيع
فاتورتين تقعان على جانبي حد شريحة عمر الدين مع سداد جزئي
فاتورتين بطريقتي سداد مختلفتين ومبلغ معلوم لكل طريقة
بيعًا وتحصيلًا لمندوبين مختلفين
طلبَي مطعم بخصمين مختلفين وإيصالًا بلا خصم
صنفين مختلفي الكمية في فاتورة واحدة ومرتجعًا معلومًا
فاتورة ذات تكلفة بيع معلومة وصافي محدد
صنفين بتكلفة وكمية مختلفتين من مستندات التكلفة
عميلين لكل منهما مبيعات بتكلفة معلومة
عرضين حُوّل أحدهما إلى فاتورة مرتبطة
أمر بيع منفذًا جزئيًا وآخر غير منفذ
مندوبين مرتبطين بفرعين محددين
بيع صنف له عمولة موثقة لمندوب محدد
مندوبين وعمولات مفصلة قابلة للجمع
دفعة مقدمة مستهلكة جزئيًا برصيد معروف
حجزًا منفذًا جزئيًا وآخر لم يبدأ
بيعًا نقديًا وآخر آجلًا
سيارتين برقمَي شاسيه مختلفين وفاتورة لكل منهما
فاتورتين بحالتي إرسال مسجلتين دون إعادة إرسالهما
فاتورتي شراء مختلفتي المورد والصافي
فاتورتي شراء بطريقتي دفع مختلفتين
شراء صنف ومرتجعًا جزئيًا له بوحدة محددة
موردين وفواتير بمبالغ معلومة
صنفين لهما سعر وكمية معلومان في المخزن
أرصدة أقل من الحد الأدنى ومساوية له وأعلى منه
صنفين على جانبي الحد الأدنى المحدد
رصيدًا افتتاحيًا وحركة إضافة وحركة صرف
صنفًا له حركتا دخول وخروج مسجلتان زمنيًا
تحويلًا برقم محدد بين مخزنين
صنفين برمزَي باركود مختلفين
رصيد افتتاح وإضافة وصرف وصنفًا صفري الرصيد
رصيد صنف معلوم الكمية والتكلفة في تاريخ التقييم
إذني استلام بكميتين مختلفتين
صنفًا واحدًا له رصيدان في مخزنين
إذني صرف لجهتين مختلفتين
طاولتين مختلفتي الرقم في مطعم
محضر جرد به عجز لصنف وفائض لآخر
تسوية توالف معلومة الكمية والمخزن
صنفًا بلا حركة وآخر له حركة حديثة
صنفين من فئتين مختلفتين
رصيد عميل وفاتورة وسند قبض مرتبطًا بها
رصيد مورد وفاتورة وسند صرف مرتبطًا بها
عميلين برصيدين وتاريخي استحقاق مختلفين
موردين بدين حديث وآخر متأخر
عميلًا تجاوز حده وآخر دون الحد
سندَي قبض لعميلين مختلفين
سندَي صرف لموردين مختلفين
سند قبض مخصصًا جزئيًا لفاتورة
سند صرف مخصصًا جزئيًا لفاتورة شراء
فاتورة مبيعات مخصصًا لها سند قبض جزئي
فاتورة مشتريات مخصصًا لها سند صرف جزئي
عميلًا له حركتا اكتساب واستبدال نقاط
عميلًا أضيف من نقطة البيع وآخر من شاشة العملاء
عميلًا بلا حركة وآخر له فاتورة حديثة
فاتورة عميل متعددة الأصناف وسندًا له
خطّي سير ومندوبًا معلوم الارتباط
مبيعات لعميل في آخر يوم من شهر وأول يوم من التالي
فاتورتين معلومتَي الوعاء والضريبة ومرتجعًا
حسابًا برصيد افتتاح وقيد مدين وقيد دائن
حسابًا رئيسيًا وحركتين لحسابين فرعيين
خزينتين وسندًا بمبلغ مختلف لكل منهما
حسابين بنكيين وحركتي إيداع مختلفتين
قيدًا متوازنًا مرحّلًا وأرصدة افتتاح معلومة
توزيع قيد على مركزين بنسب معلومة
حركتي إيراد من نوعين مختلفين
مصروفين بنوعين ومبلغين مختلفين
تحويلًا وتسوية برقمين مستقلين
حركات إيراد ومصروف مرحلة بصافي معلوم
أرصدة أصول والتزامات وحقوق ملكية متوازنة
قيدين مرحّلين برقمين مختلفين
إذنَي تسليم لسيارتين مختلفتين
إذنَي تسليم لسائقين مختلفين
مشروعين لعميل واحد بحركات معلومة
حجزين بكميتين مختلفتين ومشروعين محددين
صنفًا له بيع ورصيد متبقٍ معلومان في مخزن محدد
عميلين أحدهما فقط يملك حركة في النطاق
حسابين بقيدين مستقلين داخل الفترة""".splitlines()

def merge_test_review(cases, ids):
    links=json.loads((ROOT/"docs/testing/manual-review-links.json").read_text(encoding="utf-8"))
    for case in cases:
        key=case["id"]
        if key in links and (case["auto"]=="يدوية فقط" or case["source"].startswith("Manual.Purchases#")):
            ref=links[key]
            case["reference"]=ref["method"]
            case["suites"]=list(dict.fromkeys([*case["suites"],ref["suite"]]))
            case["auto"]="مرجع آلي مرتبط بالحالة. يلزم التحقق من تطابق النتائج قبل اعتماد التغطية."
            if key=="ERP-1692":
                case["auto"]="تغطية جزئية للمستند غير المرحّل فقط."
    rows=[*branch_cases(),*report_cases()]
    existing={case["id"]:case for case in cases}
    reserved={v:k for k,v in ids.items()}
    for case in rows:
        key,number=case["source"],case["id"]
        if reserved.get(number,key)!=key or ids.get(key,number)!=number:
            raise ValueError("Conflicting manual case "+number)
        ids[key]=number
        if number in existing:
            if existing[number]["source"]!=key:
                raise ValueError("Unexpected source "+number)
            continue
        if case["auto"]=="يدوية فقط":
            case["suites"]=[]
        cases.append(case)
