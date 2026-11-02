/* شرح الملف: يعرض ملفات تشغيل الواجهة مع وصف محتواها ويمنع اختيار ملفات داخلية أو خارج المشروع. */
package SuiteSupport;

import org.testng.xml.*;
import org.testng.xml.internal.Parser;

import java.nio.file.*;
import java.util.*;

final class XmlSuiteCatalog {
    static final String INVOICE_REVIEW = "invoice-tax-review-testng.xml";

    record Entry(String path, String description) {
        public String toString() {
            return path;
        }
    }

    private XmlSuiteCatalog() {}

    static List<Entry> load(Path project) {
        Path resources = project.toAbsolutePath().normalize().resolve("src/test/resources");
        try (var paths = Files.walk(resources)) {
            return paths.filter(Files::isRegularFile)
                    .filter(p -> p.toString().endsWith("testng.xml"))
                    .map(resources::relativize)
                    .map(p -> p.toString().replace('\\', '/'))
                    .filter(XmlSuiteCatalog::selectable)
                    .sorted()
                    .map(p -> new Entry(p, describe(resources.resolve(p), p)))
                    .toList();
        } catch (Exception failure) {
            throw new IllegalStateException("تعذر قراءة ملفات التشغيل", failure);
        }
    }

    private static boolean selectable(String path) {
        return !path.startsWith("hr-")
                && !path.contains("/internal/")
                && !path.contains("/legacy/")
                && !path.contains("interactive")
                && !path.equals("ci-testng.xml")
                && !path.contains("refactor")
                && !path.contains("fixture-lifecycle")
                && !path.contains("browser-isolation");
    }

    private static String describe(Path file, String path) {
        if (path.equals("typed-financial-list-review-testng.xml"))
            return "ست مراجعات لاستعراض المصروفات والإيرادات بالنوع أو بالحساب المباشر. يطابق الكود"
                       + " والتاريخ والقيمة وطريقة الدفع واسم النوع أو الحساب، ويتأكد أن العمود غير"
                       + " المستخدم فارغ، وعلامة الضريبة وحسبة100+15=115، ثم ينظف بيانات التجربة.";
        if (path.equals("dealer-debt-group-filter-review-testng.xml"))
            return "ثماني حالات لفلاتر المندوب والمنطقة في أعمار ديون العميل والمورد."
                    + " الاختيار المطابق يعرض صافي الفاتورة وفئة العمر والإجماليات؛"
                    + " والمختلف يستبعد الدين مع بقاء عناوين التقرير. ينظف بيانات التجربة.";
        if (path.equals("dealer-debt-multiple-invoice-review-testng.xml"))
            return "حالتان لتوزيع سند75 على فاتورتين لنفس العميل أو المورد:25 للأولى و50 للثانية."
                    + " يراجع هويتي الفاتورتين وقيمة كل تخصيص، ثم الدين المتبقي وفئات العمر"
                    + " والإجماليات؛ على الضريبة على الصافي115+230−75=270. ينظف بيانات التجربة.";
        if (path.equals("dealer-debt-full-payment-review-testng.xml"))
            return "حالتان لتخصيص كامل صافي الفاتورة للعميل والمورد، ثم مراجعة أعمار الديون"
                    + " والتأكد أن اسم المتعامل ومبالغ الدين اختفوا مع بقاء العناوين والإجمالي."
                    + " يراجع السند والمندوب والتخصيص المحفوظ، وينظف بيانات التجربة بعد النهاية.";
        if (path.equals("dealer-debt-partial-payment-review-testng.xml"))
            return "حالتان لأعمار الديون بعد سداد جزئي للعميل والمورد. ينشئ فاتورة آجلة"
                    + " أساسها100، ويخصص لها سند25 من الواجهة، ثم يطابق المتبقي وفئات العمر"
                    + " والإجماليات؛ على الضريبة على الصافي115−25=90. ينظف السند قبل الفاتورة"
                    + " وبقية بيانات التجربة. لا يشمل السداد الكامل أو عدة فواتير.";
        if (path.equals("dealer-debt-age-boundary-review-testng.xml"))
            return "اثنتان وثلاثون مراجعة لأعمار ديون العميل والمورد عند الأيام المحيطة بحدود"
                    + "30 و45 و60 و90 و120 يوم. فاتورة آجلة ثابتة بتاريخ10 يناير لكل نوع،"
                    + " وتغيير تاريخ التقرير فقط داخل السنة. يطابق الرصيد والفئة والإجماليات"
                    + " وباقي الفئات بصفر، وينظف البيانات بعد المجموعة. السداد الجزئي منفصل.";
        if (path.equals("dealer-debt-review-testng.xml"))
            return "حالتان لأعمار ديون العميل والمورد بفاتورة آجلة حديثة أساسها100 دون دفعات،"
                    + " وفاتورة مقارنة لمتعامل آخر. يطابق الرصيد الحالي وفئة1–30 يوم والإجماليات"
                    + " ويستبعد المتعامل الآخر؛ بقية الفئات صفر. لا يشمل بعد حدود الفئات القديمة"
                    + " أو السداد الجزئي. ينظف بيانات التجربة فقط بعد المجموعة.";
        if (path.equals("dealer-statement-grouping-review-testng.xml"))
            return "ست عشرة مراجعة تجمع العميل أو المورد مع فلتر المنطقة أو المتعامل الرئيسي،"
                    + " في التفصيلي والإجمالي. الاختيار المطابق يعرض سند 100.25 واسم المنطقة"
                    + " والأرقام الصحيحة، والمختلف يستبعده مع استبعاد سند المقارنة 40."
                    + " بيانات ثابتة للقراءة داخل المجموعة وتنظيف بعد نهايتها.";
        if (path.equals("dealer-statement-date-review-testng.xml"))
            return "اثنتا عشرة مراجعة لحدود تاريخ كشف العميل والمورد، تفصيليًا وإجماليًا."
                    + " نفس يوم السند يعرض الحركة، واليوم السابق لا يتأثر بها، واليوم اللاحق"
                    + " يحمل مبلغها في الرصيد السابق دون تكرار الحركة. يطابق الأرقام والإجماليات"
                    + " بحسبة مستقلة، ويجهز سندًا ثابتًا لكل نوع وينظف البيانات بعد المجموعة.";
        if (path.equals("dealer-statement-filter-review-testng.xml"))
            return "ثماني مراجعات تجمع فلتر العميل أو المورد مع المندوب في التفصيلي والإجمالي."
                    + " المتعامل مربوط بمندوب معلوم؛ اختياره يعرض سند 100.25 وأرقامه، واختيار"
                    + " مندوب آخر يستبعده. يجهز بيانات ثابتة لهذه المجموعة مرة واحدة لكل نوع"
                    + " وينظفها بعد النهاية، دون تكرار الحالات المالية العامة.";
        if (path.equals("dealer-statement-review-testng.xml"))
            return "أربع مراجعات لكشف حساب العميل والمورد، تفصيليًا وإجماليًا. يحفظ سندًا"
                    + " بقيمة 100.25 وسند مقارنة بقيمة 40 لمتعامل آخر، ثم يطابق كود السند"
                    + " وتاريخه وملاحظاته والمدين والدائن والرصيد والإجماليات، ويتأكد من"
                    + " استبعاد المتعامل الآخر. ينظف بيانات التجربة فقط بعد المجموعة.";
        if (path.equals("financial-statement-review-testng.xml"))
            return "أربع حالات لقائمة الدخل وتجميع حساب الإيراد والميزانية الطولية والعرضية."
                    + " يطابق الأسماء والأكواد والإيراد والتكلفة والضريبة والإجماليات بحسبة مستقلة"
                    + " حسب سياسة الضريبة والجرد. يجهز فاتورة ثابتة واحدة لقراءة هذه المجموعة،"
                    + " ثم يلغي ترحيلها وينظف بياناتها. فحص عيب تجميع الإيراد يبقى فعالًا.";
        if (path.equals("basic-master-filter-review-testng.xml"))
            return "بحث الاسم والنتيجة الخالية ومسح البحث في طرق الدفع والمصروفات والإيرادات"
                    + " والمناطق والخزن وحالات خط السير، مع مطابقة الكود والاسم والحساب حيث يظهر."
                    + " يراجع أيضًا صفين في المخازن وجهات الصرف دون افتراض خانة بحث غير موجودة،"
                    + " وثلاث مراجعات مستقلة لبحث البنوك؛ لا يكرر الإضافة والتعديل والحذف.";
        if (path.equals("account-table-review-testng.xml"))
            return "عشر حالات مستقلة لجدول دليل الحسابات ومراكز التكلفة: الكود والاسم والنوع"
                    + " والمستوى والرصيد صفر، والطبيعة والتأثير حيث يظهران. يراجع بحث الاسم"
                    + " والكود والبحث غير الموجود ومسح البحث وعودة صفوف الصفحة الأصلية؛ لا يكرر"
                    + " مراجعات الشجرة أو الحفظ.";
        if (path.equals("account-tree-review-testng.xml"))
            return "دليل الحسابات ومراكز التكلفة: عشر مراجعات مستقلة للكود والاسم العربي والإنجليزي"
                    + " والأرصدة السابقة والحالية، والبحث بالاسم والكود والبحث غير الموجود ومسح"
                    + " البحث. يستخدم سجلين جديدين دون حركات لكل شاشة، وينظف بيانات التجربة بعد"
                    + " المجموعة.";
        if (path.equals("account-group-review-testng.xml"))
            return "مراجعة مجموعات الحسابات: الإضافة والتعديل، إلغاء الحذف وتأكيده، الحقول المطلوبة"
                    + " والملاحظات، ومطابقة الاسم والكود في الاستعراض والبحث بهما، والبحث بلا نتائج"
                    + " ومسح البحث. يستخدم مجموعات تجريبية مستقلة وينظفها بعد التشغيل.";
        if (path.equals("accounting-report-content-testng.xml"))
            return "ثلاث حالات مستقلة لكشف الأستاذ التفصيلي والإجمالي وصف الحساب في ميزان المراجعة:"
                    + " فاتورتان لنفس العميل والحساب، يتم ترحيل واحدة فقط. يطابق المدين والدائن"
                    + " والرصيد والإجماليات، ويستبعد غير المرحلة، ثم يلغي الترحيل وينظف القيد"
                    + " والبيانات. بقية التقارير المحاسبية منفصلة.";
        if (path.equals("stock-report-content-testng.xml"))
            return "ثماني حالات مستقلة لرصيد المخزن والتقييم بسعر البيع والتكلفة وإجمالي الأرصدة"
                    + " وأسعار الأصناف. رصيد1000 وسعر بيع100 وتكلفة80: تراجع قيمة البيع100000"
                    + " والتكلفة80000 وتستبعد صنف مخزن المقارنة. وحالتان لحركة بيع3 وقيمتها300"
                    + " ورصيدها المتبقي997 في الإجمالي والتفصيلي. بقية الحركات والفلاتر منفصلة؛"
                    + " التأهيل الحي في أدلة التغطية.";
        if (path.equals("financial-report-content-testng.xml"))
            return "ست حالات مستقلة لتقارير القبض والصرف والمصروفات والإيرادات التفصيلية"
                    + " والإجمالية. تطابق سندًا بقيمة 100.25 وتاريخه وملاحظاته ودفعه وإجمالي"
                    + " التقرير، وتستبعد سند مقارنة بقيمة 40. يختار حالات التقارير فقط دون إعادة"
                    + " الحالات الموروثة. التأهيل الحي في أدلة التغطية.";
        if (path.equals("purchase-report-content-testng.xml"))
            return "خمس حالات مستقلة لتقارير المشتريات التفصيلي والإجمالي وطرق الدفع ومشتريات"
                    + " الأصناف والموردين. تحفظ فاتورة آجلة بكمية 3 وسعر 100 لمورد غير ضريبي،"
                    + " وتراجع الصافي 300 والضريبة صفر والأسماء والإجماليات واستبعاد مورد"
                    + " المقارنة. التأهيل الحي مسجل في أدلة التغطية.";
        if (path.equals("sales-report-content-testng.xml"))
            return "ست حالات مستقلة لتقارير المبيعات التفصيلي والاستحقاق وطرق الدفع وأرباح الفواتير"
                    + " والأصناف والعملاء. تنشئ فاتورة بكمية 1 وسعر 100 وتكلفة 80، وتطابق الصفوف"
                    + " والأرقام والإجماليات وتستبعد عميل المقارنة. لا تشمل إجمالي المبيعات أو"
                    + " التقارير الأخرى بعد؛ أضيفت بعد فحص تخطيطها، وتأهيل الحالات حيًا مسجل في"
                    + " أدلة التغطية.";
        if (path.equals("list-data-depth-testng.xml"))
            return "مراجعة فلاتر استعراض البيع والشراء ومطابقة المتعامل والتاريخ والصافي والمدفوع"
                    + " والباقي في الصفوف الظاهرة، ثم كود وبيانات سندات المخازن وإضافة وتعديل"
                    + " القبض والصرف. يراجع أيضًا بيانات الأصناف والمتعاملين والبنوك وطرق الدفع"
                    + " وأنواع المصروفات والإيرادات وحالة نوع الخصم وتأثيره على الفواتير"
                    + " المعلقة. يستخدم بيانات تجريبية وينظفها؛ لا يشمل محتوى التقارير أو تغيير"
                    + " سياسة الضريبة.";
        if (path.equals("construction-contract-review-testng.xml"))
            return "للمقاولات: حفظ العقد وتحويله جزئيًا وكليًا، والبنود الإضافية، وحذف العقد غير"
                    + " المرتبط وتعديل المرتبط دون تغيير الفاتورة السابقة أو الأرصدة.";
        if (path.equals("list-data-review-testng.xml"))
            return "مطابقة بيانات صف الفاتورة في استعراض المبيعات والمشتريات، ثم إضافة وتعديل سند"
                    + " قبض وصرف ومراجعة المتعامل والمندوب وطريقة الدفع والقيمة والملاحظات. لا"
                    + " يعد فتح القائمة وحده نجاحًا.";
        if (path.equals("financial-list-review-testng.xml"))
            return "إضافة وتعديل سند قبض وسند صرف، ثم مطابقة العميل أو المورد والمندوب وطريقة الدفع"
                    + " والقيمة والملاحظات في الاستعراض. ينظف بياناته بعد الانتهاء.";
        if (path.equals(INVOICE_REVIEW))
            return "مراجعة فواتير المبيعات ونقاط البيع والمطعم والمشتريات: إضافة وتعديل وحذف وطباعة"
                    + " ومقارنة الضريبة والصافي. المبيعات العادية: التحقق من منع التعديل والحذف"
                    + " بعد الحفظ وفق السلوك الحالي. يعمل تلقائيًا على السياسات الثلاث، بفرع"
                    + " مطاعم جديد لكل سياسة. يراجع الإعفاء تحت ضريبة الأصناف. الإضافية حسب"
                    + " اختيارك. التشغيل متتابع لحماية إعدادات الفرع.";
        try {
            var suites = new Parser(file.toString()).parseToList();
            var names = new ArrayList<String>();
            var classes = new ArrayList<String>();
            collect(suites, names, classes);
            String purpose =
                    switch (path) {
                        case "smoke-testng.xml" -> "فحص سريع لأهم خطوات التشغيل.";
                        case "sanity-testng.xml" -> "مراجعة أساسية أوسع للتأكد من سلامة الوظائف.";
                        case "e2e-testng.xml" -> "رحلات عمل مترابطة من البداية للنهاية.";
                        case "regression-testng.xml" ->
                                "مراجعة موسعة للموديولات؛ قد تستغرق عدة ساعات.";
                        case "sales-testng.xml" ->
                                "فواتير المبيعات والقوائم والمرتجعات والحركات المرتبطة بها.";
                        case "purchases-testng.xml" -> "فواتير وأوامر ومرتجعات المشتريات.";
                        case "special-sales-testng.xml" ->
                                "المطاعم ونقاط البيع والحالات الخاصة بهما.";
                        case "store-testng.xml" -> "المخازن وحركات المخزون.";
                        case "products-testng.xml" -> "بيانات الأصناف ووحداتها وأسعارها.";
                        case "basic-data-testng.xml" ->
                                "البيانات الأساسية مثل المناطق والمندوبين والخزن.";
                        case "dealer-model-testng.xml" ->
                                "بيانات العملاء والموردين وتصنيفاتهم وإضافة السجلات وتعديلها"
                                        + " وحذفها.";
                        case "financial-movements-testng.xml" ->
                                "القبض والصرف والتحويلات المالية والتحقق من الأرصدة.";
                        case "general-accounting-testng.xml" ->
                                "شاشات الحسابات العامة وشجرة الحسابات ومراكز التكلفة.";
                        case "login-testng.xml" ->
                                "تسجيل الدخول والرسائل المعروضة للبيانات الصحيحة والخاطئة.";
                        case "report-navigation-testng.xml" ->
                                "فتح شاشات التقارير والتأكد من جاهزيتها؛ لا يثبت صحة كل حساباتها.";
                        case "coverage-expansion-testng.xml" ->
                                "حالات إضافية لتوسيع تغطية الشاشات؛ راجع قائمة الحالات التالية"
                                        + " لمعرفة نطاقها.";
                        case "coverage-observations-testng.xml" ->
                                "مراجعة الملاحظات المسجلة أثناء استكمال تغطية الشاشات.";
                        case "coverage-recovery-testng.xml" ->
                                "استرجاع وتنظيف بيانات الاختبارات المملوكة المتبقية؛ قد يحذف بيانات"
                                        + " تجارب سابقة تخص الإطار.";
                        case "coverage-verification-testng.xml" ->
                                "مراجعة حالات التغطية التي تحتاج تحققًا مستقلًا.";
                        default -> standaloneDescription(path, names);
                    };
            return purpose
                    + "\nالكلاسات الموجودة: "
                    + String.join("، ", classes)
                    + "\n"
                    + "يستخدم سياسة الضريبة والنشاط المختارين فقط. بعض الملفات تتطلب نشاطًا أو"
                    + " إعدادات محددة؛ راجع أسماء الحالات أدناه وملف XML. لا يغيّر السياسات الثلاث"
                    + " تلقائيًا.";
        } catch (Exception failure) {
            throw new IllegalStateException("تعذر وصف ملف التشغيل: " + path, failure);
        }
    }

    private static String standaloneDescription(String path, List<String> names) {
        String name = Path.of(path).getFileName().toString();
        return switch (name) {
            case "restaurant-testng.xml" ->
                    "فاتورة المطعم: أصناف وكميات وتعليق ودفع وتعديل الطلب المعلق وحذف وطباعة.";
            case "point-of-sale-testng.xml" ->
                    "نقاط البيع: حفظ نقدي وآجل وتعديل الكمية وحذف وطباعة ومراجعة المخزون.";
            case "smoke-restaurant-additional-testng.xml" ->
                    "فحص سريع لحساب ضريبة المطعم الإضافية؛ يحتاج تفعيلها في إعدادات الفرع.";
            case "smoke-restaurant-item-tax-testng.xml" ->
                    "إضافية المطعم مع سياسة ضريبة الأصناف والإعفاء؛ يحتاج إعدادات المطعم المطابقة.";
            case "purchase-smoke-testng.xml" ->
                    "حفظ مشتريات أساسية والتحقق من بياناتها وأثرها على المخزون.";
            case "purchase-calendar-smoke-testng.xml" ->
                    "اختيار تواريخ مستندات المشتريات من التقويم.";
            case "products-finance-interactions-smoke-testng.xml" ->
                    "تفاعل حقول الأصناف والحركات المالية والتحقق من الإدخال.";
            case "module-lifecycle-smoke-testng.xml" ->
                    "دورة مبسطة لإنشاء سجلات وتعديلها وحذف بيانات الاختبار.";
            case "form-interactions-smoke-testng.xml" ->
                    "حقول النماذج والقوائم واختيار القيم والتحقق من استجابتها.";
            case "construction-contract-testng.xml" ->
                    "العقود: إنشاء وتعديل بنود وتحويل كلي أو جزئي إلى فاتورة ومراجعة المتبقي.";
            case "concrete-stock-testng.xml" ->
                    "الخرسانة: حجز وتسليم وفواتير ومراجعة خصم المخزون عند إذن التسليم.";
            case "concrete-reservation-testng.xml" ->
                    "حجز الخرسانة ومراجعة ظهوره في عمليات التسليم والتقارير.";
            case "car-showroom-business-testng.xml" ->
                    "معرض السيارات: بيع شاسيه محدد ومراجعة الفاتورة والبيانات المرتبطة.";
            case "branch-profile-sales-contract-testng.xml" ->
                    "مقارنة حساب فاتورة البيع بسياسة الضريبة والخصم المختارين للفرع.";
            case "branch-policy-drafts-testng.xml" ->
                    "حساب مسودات حسب سياسة الفرع؛ المسودة لا تحفظ فاتورة فعلية.";
            case "activity-screen-access-testng.xml" ->
                    "التأكد من إمكانية فتح شاشات النشاط المختار؛ لا يغطي دورة عمل كل شاشة.";
            case "activity-master-lifecycle-testng.xml" ->
                    "إضافة وتعديل وحذف البيانات الأساسية الخاصة بالنشاط.";
            case "activity-business-screens-testng.xml" ->
                    "حالات أعمال الشاشات الخاصة بالنشاط، وفق الحالات المذكورة في الملف.";
            case "allure-journey-smoke-testng.xml" ->
                    "تجربة رحلة مختصرة ومراجعة ظهور خطواتها وأدلتها في التقرير.";
            case "acceptance-testng.xml" -> "حالات قبول مختارة لمراجعة سلوك الشاشات والحسابات.";
            case "parallel-three-screens-testng.xml", "parallel-three-pilot-testng.xml" ->
                    "تجربة توزيع شاشات مستقلة؛ من شاشة XML الجديدة تنفذ بالتتابع لحماية الإعدادات.";
            case "report-navigation-parallel-testng.xml" ->
                    "فتح شاشات التقارير؛ من شاشة XML الجديدة تنفذ بالتتابع.";
            default -> "مجموعة: " + String.join("، ", names);
        };
    }

    private static void collect(List<XmlSuite> suites, List<String> names, List<String> classes) {
        for (var suite : suites) {
            names.add(suite.getName());
            for (var test : suite.getTests())
                for (var type : test.getXmlClasses())
                    classes.add(
                            type.getName()
                                    + (type.getIncludedMethods().isEmpty()
                                            ? ""
                                            : " "
                                                    + type.getIncludedMethods().stream()
                                                            .map(XmlInclude::getName)
                                                            .toList()));
            collect(suite.getChildSuites(), names, classes);
        }
    }

    static List<XmlSuite> plan(Path project, String selected, int workers, Path output)
            throws Exception {
        if (workers < 1 || workers > 6) throw new IllegalArgumentException("Choose 1–6 browsers");
        var entry =
                load(project).stream()
                        .filter(e -> e.path().equals(selected))
                        .findFirst()
                        .orElseThrow(
                                () ->
                                        new IllegalArgumentException(
                                                "ملف التشغيل غير موجود في القائمة"));
        Path file =
                project.toAbsolutePath()
                        .normalize()
                        .resolve("src/test/resources")
                        .resolve(entry.path());
        var suites = new Parser(file.toString()).parseToList();
        // Preserve parameters, method filters, suite listeners and ordering. XML runs are
        // sequential initially.
        sequential(suites);
        boolean parallelReview =
                selected.equals(INVOICE_REVIEW)
                        && workers > 1
                        && parallelReviewEnabled()
                        && suites.stream().allMatch(XmlSuiteCatalog::canPartition);
        if (parallelReview)
            suites = BusinessSuiteScheduling.partition(suites, Math.min(2, workers));
        Files.createDirectories(output);
        Files.writeString(
                output.resolve("xml-selection.json"),
                new org.json.JSONObject(
                                Map.of(
                                        "xml",
                                        entry.path(),
                                        "description",
                                        entry.description(),
                                        "requestedBrowsers",
                                        workers,
                                        "selectedBrowsers",
                                        parallelReview ? Math.min(2, workers) : 1,
                                        "reason",
                                        parallelReview
                                                ? "Sales and purchase review classes may run"
                                                      + " together; POS and restaurant remain"
                                                      + " exclusive; tax policies remain sequential"
                                                : "XML review preserves ordering and shared"
                                                        + " settings"))
                        .toString(2));
        return suites;
    }

    static boolean parallelReviewEnabled() {
        return Boolean.parseBoolean(System.getProperty("xml.review.parallel", "true"));
    }

    private static boolean canPartition(XmlSuite suite) {
        return suite.getChildSuites().isEmpty()
                && suite.getParameters().isEmpty()
                && suite.getListeners().stream()
                        .allMatch(name -> name.equals(BranchIsolationListener.class.getName()))
                && suite.getTests().stream()
                        .allMatch(
                                test ->
                                        test.getIncludedGroups().isEmpty()
                                                && test.getExcludedGroups().isEmpty()
                                                && test.getLocalParameters().isEmpty());
    }

    private static void sequential(List<XmlSuite> suites) {
        for (var suite : suites) {
            suite.setParallel(XmlSuite.ParallelMode.NONE);
            suite.setThreadCount(1);
            suite.setDataProviderThreadCount(1);
            for (var test : suite.getTests()) {
                test.setParallel(XmlSuite.ParallelMode.NONE);
                test.setThreadCount(1);
            }
            sequential(suite.getChildSuites());
        }
    }
}
