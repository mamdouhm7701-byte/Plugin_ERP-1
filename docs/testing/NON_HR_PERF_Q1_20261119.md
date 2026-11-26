# نتيجة بدء التأهيل الحي NON-HR-PERF-Q1 — 2026-11-19

## الحالة النهائية

`STOPPED_FUNCTIONAL_FAILURE_CLEANED` — نُفذ تشغيل واحد من 37، وتأكد تنظيفه بالكامل. توقفت الخطة عند أول خط أساس بسبب فشل وظيفي في متطلبات بيانات فلاتر المشتريات، طبقًا لشرط نجاح المرحلة قبل الانتقال للتالية. لم يبدأ جانب `B` أو أي من التشغيلات الـ36 الباقية. لم يحدث فشل تنظيف، ولا توجد مقارنة أداء صالحة.

الخطة المعتمدة هي [المراحل الثلاث المسجلة](NON_HR_PERFORMANCE_20261118.md). وافق المستخدم صراحة على 37 تشغيلًا على `Cloud / Demo` بسقف 3 متصفحات، ثم طلب تعطيل حماية الموارد لهذه الخطة. طُبق الاستثناء على هذه التشغيلات فقط؛ بقيت حماية سعة المخازن والملكية والمصدر والفرع والتنظيف، وبقي الافتراضي العام لحماية الموارد كما هو.

## النسخة والنطاق الفعلي

- الفرع `TestCodeex` وHEAD هو `0efb364b6d0927b4d4c6ebee0e613b143a0f5576`، مع التعديلات المحلية الموجودة. جُمّدت وتطابقت 3165 بصمة مصدر وbytecode طوال التشغيل. لم يتقدم خط التحليل التاريخي العام.
- التشغيل الوحيد `01-PURCHASE-A`، نشاط `PUBLIC`، إعدادات `TRANSACTION / NET_BASED / PERIODIC`، والضريبة الإضافية غير مفعلة.
- `fixture.master.browse.scope=case`, `fixture.purchase.filters.scope=case`, `suite.activityMasters.parallel=false`؛ المبيعات `measured`، وزوج المشتريات القديم وPagination كلاهما `case`، والمخازن بنمط `worker`.
- `LocalHeadless` و`Chrome`، سقف الجدولة 3، `resourceProtection=false` بطلب المستخدم. لا بريد أو فيديو، ولا HR أو Regression أو CI أو commit أو push.
- سقف الجدولة ليس قياسًا للاستخدام المتزامن طوال الوقت: حالات الضبط في كلاسين مستقلين، ثم كلاس الفلاتر تحت قفله الحصري، ثم التحقق النهائي من السياسات. لم تُحرر أقفال إضافية لتحقيق توازٍ مصطنع.

قبل التشغيل جُمّع المصدر الحالي ونجح 49 اختبارًا محليًا مركزًا، تشمل حواجز المشاركة وعزل المشتريات وتغييرات حالة المتصفح الموجودة. جُهزت 37 خطة اختيار محليًا، في 25 مخططًا فريدًا، مع تطابق methods بين `A/B` وعدم دخول HR أو Regression. صُحح اسم مجلد مؤقت غير صالح لـWindows في adapter التخطيط قبل بدء أي تشغيل ERP؛ المحاولة المحلية الأولى محفوظة ولم تدخل قياس الوقت.

## النتائج الفعلية

**13 invocation: خمسة ناجحة، ثمانية فاشلة، صفر متخطية، وصفر أخطاء configuration أو observer.**

الناجح:

- `Purches.PurchaseInvoiceCoverageTest.savesOwnedItemFromPicker`.
- `Purches.PurchaseInvoiceCoverageTest.cashDocumentUsesOwnedPayment`.
- `Invoice.SalesListCoverageTest.ownCustomerFilterReturnsOnlyOwnDocuments`.
- `Invoice.SalesListCoverageTest.previewOpensTheSelectedOwnedInvoice`.
- `SuiteSupport.BusinessProfileVerificationTest.selectedBranchRetainsRequestedPolicies`، وهو تحقق السياسات الإلزامي المنفصل عن حالات المقارنة الاثنتي عشرة.

الفاشل:

- أربع قيم DataProvider في `Purches.PurchaseListFilterValuesTest.paymentStatusShowsOnlyMatchingOwnedRows`.
- أربع قيم DataProvider في `Purches.PurchaseListFilterValuesTest.documentTypeShowsOnlyMatchingOwnedRows`.

الأدلة تؤكد استمرار عزل حالتي المشتريات الضابطتين وعدم دخولهما نطاق مشاركة الفلاتر، ونجاح تحقق الحفظ والمخزون/الرصيد الموجود في مساريهما. كذلك نجحت حالة المبيعات المقاسة وحالة المعاينة خارج المشاركة. هذا إثبات لهذه الحالات المحددة فقط، ولا يعادل تأهيل كل المشتريات أو المشروع.

## تشخيص الفشل من الأدلة المحفوظة

الفشل عند `PurchaseListFilterValuesTest.java:171`:

`DecimalAmountAssertions.amount(saved.get("paid"), paid)`

القيمة التي وصلت إلى فحص `paid` كانت `null`، والرسالة `Required amount is missing`. سبقها نجاح فحوص المورد ونوع المستند وصافي 100 في نفس helper. وقع الفشل أثناء `seed`، قبل تنفيذ فلاتر الشاشة والتحقق من نتائجها.

كل invocation توقف عند أول فاتورة غير مدفوعة من مجموعة التجهيز، ولذلك لم تكتمل مجموعات المستندات الثلاثة المخططة. دليل الهوية رصد ثمانية مستندات مشتريات لهذه الحالات، لا المستندات الـ24 المستهدفة في خط الأساس المكتمل.

المثبت هو ناتج `Map.get("paid")`؛ لم يُحسم من trace وحده إن كان الحقل غائبًا أو صريحًا بقيمة null، ولا سبب الـDTO/backend. لم تُشغّل طلبات تشخيص حي إضافية، ولم تُبدل القيمة إلى صفر، ولم تتغير assertions أو وصف المستندات. ظهر الفشل في `A` قبل تشغيل `B`؛ لا يثبت ذلك عيبًا في المشاركة الجديدة ولا يثبت صحة عقد API الحالي.

الخطوة المطلوبة قبل إعادة المقارنة هي تشخيص عقد قراءة مبلغ المدفوع، خصوصًا أول مستند بقيمة مدفوعة صفر، ثم إصلاح القراءة وفق دليل موثق مع الحفاظ على التحقق المالي. لا يُعتمد تعويض `null` بصفر دون إثبات دلالة الحقل. أي مقارنة جديدة تحتاج بداية صالحة بنفس النسخة المجمدة في جانبيها، مع إبقاء الجولة الفاشلة خارج العينات.

## تأكيد التنظيف

- `qualification-completion.json`: ‏`cleaned=true`, `pendingJournals=[]`, `branchStatus=DELETED`.
- سجل الفرع `business-39222e1495e4ca37` ودليل `branch-cleanup.json` كلاهما `DELETED`.
- `worker-stores.json`: ‏pool واحد لعامل مخازن واحد؛ أنشأ مخزنين وأزال المخزنين، و`cleaned=true`. الـborrower الوحيد `PurchaseInvoiceCoverageTest` أُطلق، دون unresolved borrowers أو refusals؛ مرشحو إعادة الاستخدام صفر في هذه العينة.
- سجل قياسات التنظيف يحتوي 93 عملية إزالة ناجحة وصفر عمليات فاشلة. مؤشر pool يخص مشاركة المخازن، وليس عدد المتصفحات النشطة.
- لا استرداد ERP منفصل، ولا حذف جورنال أو تنظيف واسع، ولا إغلاق لبرامج المستخدم. اكتمل التنظيف الطبيعي قبل توقف المتحكم، ولم يبدأ تشغيل ثانٍ.

## الأزمنة التشخيصية فقط

- العملية الكاملة: **789.934 ثانية**.
- من قبول الإعدادات إلى انتهاء التنظيف: **768.408 ثانية**.
- التجهيز حتى الجدولة: **18.320 ثانية**.
- التنفيذ، بما فيه تجهيز وتنظيف الكلاسات: **568.601 ثانية**.
- التنظيف النهائي: **181.487 ثانية**.

هذه حدود wall-clock موثقة، وليست مجموع أزمنة طلبات متداخلة. الفرق عن زمن العملية يشمل العمل خارج الحد المقبول وبدء/إنهاء العملية وجمع الأدلة. الجولة فشلت مبكرًا ولم تُكمل التجهيز المقصود؛ **لا تُستخدم كعينة أداء، ولا فرق A/B أو Median أو نسبة تحسن**. تعطيل حماية الموارد وحمل الجهاز حدود إضافية على تفسير الزمن.

## الأدلة والحدود

الدليل المحلي: `target/non-hr-perf-q1-20261119-01/`.

- `final-verification.json`, `state.json`, `authorization.json`, `runs.json`.
- `runs/01-PURCHASE-A/failure-summary.json`, `qualification-completion.json`, `verification.json`, `diagnostic-timings.json`.
- `runs/01-PURCHASE-A/allure-results`, `testng`, `run.log`, `fixture-identities.json`, `per-method-fixtures.json`, `effective-settings.json`, `performance-completed.json`.
- الأدلة الأصلية للفرع: `target/validation/business-3d514472-1064-4879-94d5-abf3aae9ceee/`.
- `preserved-evidence-manifest.json` يسجل بصمات 264 ملف دليل، بما فيها سجل الفرع وحالته النهائية. لم تُمحَ الأدلة الأصلية أو أدلة المقارنات السابقة.

الحالة الحالية **غير مؤهلة للانتقال لباقي المراحل**. لا استنتاج سرعة، ولا توسيع افتراضي جديد، ولا تغيير مصدر أو سلوك مشتريات لإخفاء الإخفاق. HR وRegression وCI خارج التنفيذ، وHEAD والتعديلات غير المتعلقة بالمهمة محفوظة.
