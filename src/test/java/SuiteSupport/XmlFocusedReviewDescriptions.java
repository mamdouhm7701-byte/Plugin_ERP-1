/* شرح الملف: وصف مبسط لملفات المراجعة المركزة، يوضح الشاشات والأرقام التي يراجعها كل ملف وحدود اختياره، ليظهر الشرح في شاشة اختيار التشغيل. */
package SuiteSupport;

final class XmlFocusedReviewDescriptions {
    private XmlFocusedReviewDescriptions() {}

    static String describe(String path) {
        return switch (path) {
            case "additional/internal/reviews/modules/accounting/journal-voucher-content-review-testng.xml" ->
                    "خمس حالات منفصلة لقيد يومية متزن: صف الاستعراض والبيانات المطبوعة وتفاصيل"
                            + " إعادة الفتح وتعديل125.50 إلى150.75 وحذف قيد مع بقاء قيد مقارنة40. يطابق"
                            + " الحسابات والملاحظات والقيم وينظف القيود قبل الحسابات.";
            case "additional/internal/reviews/modules/inventory/warehouse-code-filter-review-testng.xml" ->
                    "ست حالات لبحث أذون الاستلام والتحويل بالكود: تطابق السند المطلوب وبيانات صفه،"
                            + " خلو النتيجة للكود غير الموجود، ورجوع سندي التجربة بعد مسح البحث. تراجع"
                            + " ثبات المخزون وتنظف البيانات في نهاية المجموعة.";
            case "additional/internal/reviews/modules/sales/sales-planning-list-review-testng.xml" ->
                    "حالتان لعرض السعر وأمر البيع الآجل بكمية3 وسعر100. يطابق العميل والتاريخ"
                            + " والصافي حسب سياسة الفرع؛ المدفوع والباقي فارغان في عرض السعر، وأمر"
                            + " البيع يعرض المدفوع0 والباقي بقيمة المستند. يتحقق من ثبات المخزون ورصيد"
                            + " العميل ثم ينظف البيانات. لا يشمل أمر البيع النقدي.";
            case "additional/internal/reviews/modules/purchases/purchase-manual-coverage-testng.xml" ->
                    "مراجعات يدوية للمشتريات قابلة للأتمتة: نافذة الأصناف والسداد والمرفقات"
                            + " والمصروفات وتقارير وعزل لوحة الإحصائيات. كل حالة تجهز بياناتها"
                            + " المملوكة وتنظفها بعد المجموعة. الحالات غير المنفذة هنا تبقى يدوية.";
            case "additional/internal/reviews/modules/purchases/purchase-new-cases-1219-fix-testng.xml" ->
                    "إعادة ERP-1699 وERP-1709 وERP-1710 فقط بعد تصحيح اختيار صفحة الأصناف"
                            + " وفلاتر التقرير المسجّلة ومقارنة المشتريات بمرتجع المشتريات."
                            + " لا تعيد الحالات المصنفة عيب تطبيق، ولا الحالات القديمة.";
            case "additional/internal/reviews/modules/purchases/purchase-new-cases-1219-picker-testng.xml" ->
                    "إعادة ERP-1699 فقط بعد تصحيح ضغط زر إضافة الصنف الظاهر في صفحة النافذة"
                            + " التالية. لا تعيد فلاتر التقرير ولا الحالات المصنفة.";
            case "additional/internal/reviews/modules/purchases/purchase-new-cases-1219-rerun-testng.xml" ->
                    "إعادة الحالات الجديدة الفاشلة فقط من مراجعات المشتريات بعد تصحيح الأتمتة."
                            + " لا تشمل لوحة الإحصائيات التي نجحت، ولا الحالات القديمة.";
            case "additional/internal/reviews/modules/purchases/purchase-new-cases-1219-testng.xml" ->
                    "الحالات المضافة حديثًا فقط من مراجعات المشتريات: نافذة الأصناف والسداد"
                            + " والمرفقات ومصروفات التكلفة وفلاتر التقرير وعزل لوحة الإحصائيات."
                            + " لا يعيد الحالات القديمة، وكل حالة تجهز بياناتها المملوكة وتنظفها.";
            case "additional/internal/reviews/modules/purchases/purchase-document-list-review-testng.xml" ->
                    "ثلاث مراجعات لفاتورة المشتريات وأمر الشراء والمرتجع الآجل بصنف كمية3 وسعر100."
                            + " يطابق المورد والتاريخ والصافي300 والمدفوع0 والباقي300، ويتحقق من أثر"
                            + " المخزون ورصيد المورد حسب نوع المستند، ثم ينظف البيانات.";
            case "additional/internal/reviews/modules/finance/other-financial-list-review-testng.xml" ->
                    "ست مراجعات لإشعاري الخصم والتحويلات بين الخزنة والبنك وبين بنكين وبين العميل"
                            + " والمورد. يطابق الكود والتاريخ والقيمة والمتعامل أو المصدر والوجهة في"
                            + " الأعمدة الصحيحة، ويحافظ على فحوص المندوب والملاحظات المحفوظة ثم ينظف"
                            + " البيانات.";
            case "additional/internal/reviews/modules/inventory/stocktaking-draft-review-testng.xml" ->
                    "حالتان لمسودة الجرد:مطابقة الكود والتاريخ والمخزن وحالة جديد في الاستعراض،"
                            + " ومطابقة الكمية1.25 والملاحظات بعد إعادة فتحها. يتحقق من ثبات المخزون"
                            + " ويحذف المسودات دون إقفال المحضر أو إنشاء تسوية.";
            case "additional/internal/reviews/modules/inventory/warehouse-list-values-review-testng.xml" ->
                    "خمس مراجعات لاستعراض الإضافة والصرف والتصنيع والتحويل والتالف، بالكود والتاريخ"
                            + " والنوع والكمية والمخازن والتوقيت حسب أعمدة كل شاشة. يحتفظ بفشل ملاحظات"
                            + " التالف المعروف ولا يخفيه، وينظف بيانات التجربة.";
            case "additional/internal/reviews/modules/sales/sales-actions-review-testng.xml" ->
                    "ثلاث مراجعات للإجراءات:بيانات الفاتورة عند البحث بالكود، واختفاء النتيجة"
                            + " القديمة عند البحث بكود مختلف، ونسخ العميل والصنف والوحدة والكمية والسعر"
                            + " والمخزن والصافي دون حفظ نسخة جديدة أو تغيير الأصل والمخزون. ينظف بيانات"
                            + " التجربة.";
            case "additional/internal/reviews/modules/finance/typed-financial-list-review-testng.xml" ->
                    "ست مراجعات لاستعراض المصروفات والإيرادات بالنوع أو بالحساب المباشر. يطابق"
                            + " الكود والتاريخ والقيمة وطريقة الدفع واسم النوع أو الحساب، ويتأكد أن"
                            + " العمود غير المستخدم فارغ، وعلامة الضريبة وحسبة100+15=115، ثم ينظف"
                            + " بيانات التجربة.";
            case "additional/internal/reviews/modules/settings/users-list-review-testng.xml" ->
                    "خمس مراجعات لكود المستخدم واسمه واسم الدخول والنتيجة الخالية ومسح البحث. تطابق"
                            + " الكود والاسم والوظيفة والحالة لمستخدمين محدودين من بيانات التجربة،"
                            + " وتنظفهما بعد المجموعة دون تغيير مستخدم موجود.";
            case "additional/internal/reviews/modules/dealers/route-visit-data-review-testng.xml" ->
                    "ثلاث عشرة حالة لعنوان خط السير وتواريخه وبيانات زيارته وبحث العنوان والنتيجة"
                            + " الخالية ومسح البحث، وفلاتر العميل والمندوب والمنطقة والحالة وتعارضها."
                            + " يجهز خطين مستقلين بزيارتين لكل خط في يومين متتاليين للقراءة داخل"
                            + " المجموعة وينظفهما بعد نهايتها.";
            case "additional/internal/reviews/modules/dealers/route-report-content-review-testng.xml" ->
                    "حالتان لمحتوى تقرير خطوط السير بفلتر العنوان والمندوب. يطابق زيارتين بالعميل"
                            + " والمندوب والتاريخ والحالة وقيم البيع والتحصيل والمرتجع والطلبية"
                            + " الصفرية، ويستبعد خط المقارنة، ثم ينظف البيانات.";
            case "additional/internal/reviews/modules/finance/allocation-report-content-review-testng.xml" ->
                    "حالتان لمحتوى تقريري سندات القبض والصرف المخصصة: يطابق سند25 ورقمه وتاريخه"
                            + " وفاتورته وإجمالي تخصيص25، ويستبعد سند40 لمتعامل آخر ثم ينظف البيانات.";
            case "additional/internal/reviews/modules/sales/customer-monthly-sales-review-testng.xml" ->
                    "يطابق كود العميل واسمه ومندوبه، ومبيعات شهر الفاتورة بكمية3 وسعر100 وحسبة"
                            + " ضريبته، وصفر الأشهر الأخرى وإجمالي السنة، ويستبعد عميل المقارنة ثم ينظف"
                            + " البيانات.";
            case "additional/internal/reviews/modules/finance/allocated-invoice-report-review-testng.xml" ->
                    "حالتان لتقرير المبيعات والمشتريات المخصصة: يطابق الفاتورة والمتعامل والتاريخ"
                            + " وقيمتها بحساب مستقل، وتخصيص25 والمتبقي وإجمالي كل عمود، ويستبعد متعامل"
                            + " المقارنة ثم ينظف البيانات.";
            case "additional/internal/reviews/modules/sales/sales-tax-report-review-testng.xml" ->
                    "يراجع فاتورة مبيعات واحدة بكودها في تقرير الضرائب: العميل والتاريخ والنوع"
                            + " والكمية3 والقيمة300 والخصم صفر ومقادير الضريبة والصافي وإجمالياتها،"
                            + " ويستبعد فاتورة المقارنة. اتجاه الإشارة المحاسبية والرقم الضريبي"
                            + " والإقرار خارج هذه الحالة.";
            case "additional/internal/reviews/modules/sales/item-threshold-report-review-testng.xml" ->
                    "ثلاث حالات مستقلة لتقرير الأصناف والحد الأدنى والنقص: تطابق الاسم والباركود"
                            + " والفئة والوحدة، والرصيد1000 أو2000 والحد1500، وتتحقق من ظهور الصنف"
                            + " الناقص وحده بفرق500، وتستبعد مخزن المقارنة. تستخدم بيانات قراءة مشتركة"
                            + " وتنظفها بعد المجموعة.";
            case "additional/internal/reviews/modules/finance/transfer-balance-report-review-testng.xml" ->
                    "ثلاث حالات مستقلة لتحويل100 من خزنة إلى بنك: تقرير الخزنة برصيد ناقص100،"
                            + " والبنك برصيد100، وصف التحويل بكل أعمدته بما فيها المرجع والمندوب"
                            + " الفارغان. تطابق المدين والدائن والإجماليات وتستبعد تحويل40 لطرفين"
                            + " آخرين، وتستخدم بيانات قراءة مشتركة وتنظيفًا بعد المجموعة.";
            case "additional/internal/reviews/modules/accounting/main-ledger-report-review-testng.xml" ->
                    "حالتان لكشف الأستاذ بالرئيسي التفصيلي والإجمالي: فاتورة ثلاث وحدات مرحلة وأخرى"
                            + " وحدة واحدة لنفس الحساب غير مرحلة. يطابق الحساب الفرعي والمدين والدائن"
                            + " والرصيد وإجمالياته من المرحلة فقط. يلغي الترحيل ويرجع الربط وينظف"
                            + " البيانات بعد المجموعة.";
            case "additional/internal/reviews/modules/sales/sales-related-report-review-testng.xml" ->
                    "خمس حالات مستقلة لكشف العميل بالأصناف، ومبيعات الأصناف، ونوع الدفع تفصيلي"
                            + " وإجمالي، وأعمار الفواتير. تطابق الفاتورة والصنف والمندوب والتواريخ"
                            + " والكمية3 والسعر100 والضريبة والصافي والمتبقي والإجماليات، وتستبعد عميل"
                            + " المقارنة. بيانات قراءة مشتركة وتنظيف بعد المجموعة؛ عدد أيام التأخير"
                            + " خارج الحالة.";
            case "additional/internal/reviews/modules/sales/agent-stagnation-report-review-testng.xml" ->
                    "أربع حالات لصفوف المندوبين، وإجماليات البيع والتحصيل، وآخر فاتورة في ركود"
                            + " العملاء، وحالة فاتورة الهيئة غير مرحلة دون إرسال خارجي. تطابق المبالغ"
                            + " والهوية وتستخدم بيانات قراءة مشتركة. مدة الركود ورصيد العميل ونسخ"
                            + " التحصيل الأخرى خارج المجموعة.";
            case "additional/internal/reviews/modules/inventory/warehouse-report-content-review-testng.xml" ->
                    "أربع حالات مستقلة لإذن الاستلام والتالف تفصيلي وإجمالي: الكود والتاريخ والصنف"
                            + " والباركود والوحدة والمورد أو المخزن، والكمية3 والتكلفة80 والإجمالي240."
                            + " تراجع المورد ورقم الإذن في الإجمالي دون قبول الفراغ، وتستبعد المقارنة"
                            + " وأصناف نوع الحركة الآخر. بيانات قراءة مشتركة وتنظيف بعد المجموعة.";
            case "additional/internal/reviews/modules/inventory/exchange-transfer-report-review-testng.xml" ->
                    "ثلاث حالات مستقلة لجهة الصرف تفصيلي وإجمالي والتحويل المخزني: تطابق كود"
                            + " المستند والبيان والجهة والصنف والباركود والوحدة والتاريخ والكمية3"
                            + " والتكلفة80 والإجمالي240. فلاتر المخازن وعناوين المصدر والوجهة خارج"
                            + " المجموعة؛ تنظف بيانات التجربة بعد نهايتها.";
            case "additional/internal/reviews/modules/accounting/journal-report-content-review-testng.xml" ->
                    "يراجع تقرير قيد125.50 بكوده وحسابيه وأكوادها والتاريخ وملاحظات القيد وشرح كل"
                            + " سطر والمرجع الفارغ. يطابق المدين والدائن والإجماليات125.50 ويستبعد"
                            + " قيد40 بحسابين آخرين، ثم ينظف القيود قبل الحسابات. نوع الحركة المصدرية"
                            + " خارج الحالة.";
            case "additional/internal/reviews/modules/sales/planning-progress-report-review-testng.xml" ->
                    "أربع حالات مستقلة لتقدم عرض السعر وأمر البيع وفلاتر التاريخ: هوية المستند"
                            + " والصنف، والأصل3وقيمة300 والمباع صفر والمتبقي3وقيمة300 وإجماليات"
                            + " المجموعات، مع استبعاد مستند مقارنة. التحويل الجزئي والكلي خارج"
                            + " المجموعة؛ تنظيف المستندات قبل مراجعها.";
            case "additional/internal/reviews/modules/sales/credit-limit-report-review-testng.xml" ->
                    "حالتان لأرقام العملاء المتجاوزين للحد الائتماني وفلتر المندوب، مع عميل أقل من"
                            + " الحد وعميل مندوب آخر وتنظيف بيانات التجربة.";
            case "additional/internal/reviews/modules/sales/item-barcode-report-review-testng.xml" ->
                    "اختيار صنف واحد ومطابقة اسمه ووحدته وسعر١٠٠ في ملصق الباركود، مع استبعاد صنف"
                            + " آخر وتنظيف البيانات. قراءة الرمز بالماسح خارج الحالة.";
            case "additional/internal/reviews/modules/inventory/inventory-report-content-review-testng.xml" ->
                    "محضر مفتوح برصيد دفتري١٠٠٠ وفعلي١٫٢٥؛ مراجعة العجز٩٩٨٫٧٥ والفائض صفر وهوية"
                            + " المحضر والصنف، ثم حذف المسودة دون إقفال أو تغيير المخزون.";
            case "additional/internal/reviews/business/concrete/reservation-progress-report-review-testng.xml" ->
                    "ثلاث حالات لنشاط الخرسانة وضريبة الصافي: أصل الحجز٢وقيمة٢٠٠، والمنفذ والمتبقي"
                            + " قبل التسليم وبعد تسليم١ أو٢، مع كود الصنف وهوية الحجز وإجمالياته وأثر"
                            + " إذن التسليم على المخزون.";
            case "additional/internal/reviews/modules/point-of-sale/point-customer-report-review-testng.xml" ->
                    "ثلاث حالات لاسم عميل فاتورة نقاط البيع وجواله وكودها وتاريخها وملاحظاتها"
                            + " وأرقامها، وفلتر الجوال وتعارضه مع الكود، مع تنظيف الفاتورتين.";
            case "additional/internal/reviews/business/restaurant/restaurant-discount-reference-review-testng.xml" ->
                    "طلب مطعم معلق ثم سداد وإقفال بخصم١٠٪؛ مراجعة نوع الخصم المحفوظ"
                            + " والمبالغ١٠٠/١٠/٩٠/١٣٫٥/١٠٣٫٥. مطاعم وصافي دون إضافية فقط.";
            case "additional/internal/reviews/business/carshowroom/car-sales-report-review-testng.xml" ->
                    "بيع شاسيه مملوك ومراجعة اسمه ولونه وحالته وتاريخه وكود الفاتورة وسعر١٠٠"
                            + " وإجماليين١٠٠، مع تنظيف البيع قبل استلامه. معرض سيارات وضريبة الصافي"
                            + " فقط.";
            case "additional/internal/reviews/business/carshowroom/car-showroom-report-review-testng.xml" ->
                    "استلام شاسيه مملوك ومراجعة تقرير حركة مشتريات السيارات وتقرير أرصدة السيارات"
                            + " بهوية السيارة واستبعاد سيارة المقارنة. معرض سيارات وضريبة الصافي فقط.";
            case "additional/internal/reviews/business/restaurant/table-qr-report-review-testng.xml" ->
                    "اختيار طاولة مملوكة ومطابقة رقمها ورفض خطأ عرض عنصرQR، ثم حذفها. فك الرمز"
                            + " بالماسح خارج التأهيل الحالي.";
            case "additional/internal/reviews/modules/sales/item-stagnation-report-review-testng.xml" ->
                    "خمس مراجعات لركود الأصناف: آخر بيع بكمية٣ وقيمة٣٠٠ ويوم ركود، ثم فلتر العميل"
                            + " وتعارض المندوب ونهاية الفترة. نشاط عام وضريبة على الصافي، مع تنظيف"
                            + " بيانات التجربة.";
            case "additional/internal/reviews/modules/accounting/cost-center-report-review-testng.xml" ->
                    "أربع مراجعات لتوزيع فاتورة٣٠٠ على مركز تكلفة مملوك: تفصيلي وإجمالي حسب الحساب"
                            + " والمركز، مع استرجاع إعدادات الفرع والتنظيف. ظهور الحركة أولًا شرط"
                            + " لمطابقة أعمدتها.";
            case "additional/internal/reviews/business/restaurant/restaurant-discount-report-review-testng.xml" ->
                    "أربع حالات لتقرير خصومات المطاعم: فاتورة١٠٠ وخصم١٠ وضريبة١٣٫٥ وصافي١٠٣٫٥، مع"
                            + " فلاتر العميل ونوع الخصم ونهاية الفترة. يشترط ظهور البيع قبل فحص"
                            + " استبعاده.";
            case "additional/internal/reviews/business/restaurant/restaurant-additional-tax-report-review-testng.xml" ->
                    "فاتورة مطعم مقفولة بإضافية١٠٠٪ ومراجعة تقرير ضريبة التبغ بالكود في العرض"
                            + " التفصيلي والإجمالي، مع مبالغ الإضافية والضريبة والصافي المستقلة."
                            + " مطاعم مع تفعيل الإضافية فقط.";
            case "additional/internal/reviews/modules/sales/advance-consumption-report-review-testng.xml" ->
                    "أربع حالات لتقرير الدفعة المقدمة: أمر بيع نقدي مدفوع٣٤٥ دون استهلاك أو صرف"
                            + " مخزون، وفلاتر العميل وبداية ونهاية الفترة؛ إثبات ظهور الأمر شرط قبل"
                            + " الاستبعاد.";
            case "additional/internal/reviews/modules/products/unit-list-filter-review-testng.xml" ->
                    "أربع حالات مستقلة لشاشة الوحدات: مطابقة الاسم والكود لوحدتين، والبحث عن واحدة،"
                            + " والبحث بلا نتائج، ومسح البحث واستعادة السجلين؛ بيانات كل حالة مستقلة"
                            + " وتُنظف بعدها.";
            case "additional/internal/reviews/business/carshowroom/car-colors-depth-review-testng.xml" ->
                    "ثمان حالات مستقلة لشاشة ألوان السيارات: الإضافة، والملاحظات بعد إعادة الفتح،"
                            + " والتعديل، والاسم المطلوب، والإغلاق دون حفظ، وإلغاء الحذف وتأكيده مع"
                            + " بقاء سجل آخر؛ نشاط معرض سيارات.";
            case "additional/internal/reviews/business/concrete/concrete-masters-depth-review-testng.xml" ->
                    "ست عشرة حالة مستقلة لشاشتي نوع الصبة ونوع الأسمنت: الإضافة والتعديل"
                            + " والملاحظات والحقول المطلوبة والإلغاء والحذف؛ نشاط خرسانة، مع تنظيف"
                            + " سجلات التجربة غير المرتبطة بحركات.";
            case "additional/internal/reviews/business/concrete/concrete-master-list-review-testng.xml" ->
                    "اثنتا عشرة حالة منفصلة لمطابقة الاسم والكود، والبحث المحدد والبحث دون نتائج"
                            + " ومسح البحث في نوع الصبة ونوع الأسمنت؛ بيانات خاصة بكل حالة وتنظيف بعد"
                            + " التنفيذ.";
            case "additional/internal/reviews/business/carshowroom/car-color-list-review-testng.xml" ->
                    "ست حالات منفصلة لمطابقة كود ولون سجلين، والبحث عن لون واحد، والبحث دون نتائج،"
                            + " واستعادة القائمة بعد مسح البحث؛ نشاط معرض سيارات وتنظيف بيانات كل"
                            + " حالة.";
            case "additional/internal/reviews/business/concrete/concrete-extended-masters-review-testng.xml" ->
                    "اثنتان وثلاثون حالة مستقلة للسيارات والسائقين والمشاريع ودرجة الحرارة: الإضافة"
                            + " والتعديل والملاحظات والاسم المطلوب والإغلاق دون حفظ وإلغاء الحذف"
                            + " وتأكيده؛ دون ربط سجلات التجربة بحركات.";
            case "additional/internal/reviews/business/concrete/concrete-extended-master-lists-review-testng.xml" ->
                    "أربع وعشرون حالة مستقلة لاستعراض السيارات والسائقين والمشاريع ودرجة الحرارة:"
                            + " الاسم والكود ورقم السيارة وطبيعة السائق حيث تظهر، والبحث المحدد والبحث"
                            + " دون نتائج ومسح البحث؛ تنظيف بيانات كل حالة.";
            case "additional/internal/reviews/business/concrete/concrete-driver-nature-review-testng.xml" ->
                    "سبع حالات مستقلة للسائقين: مضخة وخلاطة ومساعد وعام ومشغل؛ حفظ الاسم والهوية"
                            + " والطبيعة، ثم إعادة فتح السائق ومطابقة الاختيار، ورفض الهوية الفارغة أو"
                            + " الحروف وتنظيف بياناته.";
            case "additional/internal/reviews/business/concrete/concrete-master-sort-review-testng.xml" ->
                    "اثنتا عشرة حالة لترتيب الكود تصاعديًا وتنازليًا في بيانات الخرسانة، مع مطابقة"
                            + " اسم وكود السجلين ورقم السيارة وطبيعة السائق حيث يظهران بعد الترتيب.";
            case "additional/internal/reviews/business/concrete/concrete-car-driver-details-review-testng.xml" ->
                    "خمس حالات مستقلة لإعادة فتح بيانات السيارة وتعديل رقمها وإلغاء تغييره، وتغيير"
                            + " طبيعة السائق وإلغاء التغيير؛ مطابقة هوية السجل وباقي بياناته وتنظيف"
                            + " السجلات الخاصة بالحالة.";
            default -> null;
        };
    }
}
