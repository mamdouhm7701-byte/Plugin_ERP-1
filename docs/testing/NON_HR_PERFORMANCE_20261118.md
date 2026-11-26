# تحسين أداء التنفيذ خارج HR — 2026-11-18

## النطاق وخط الأساس

المشروع المفتوح `Plugin_ERP`، الفرع `TestCodeex`، وHEAD هو `0efb364b6d0927b4d4c6ebee0e613b143a0f5576`. خط التحليل التاريخي `a033c5c843bbc8f592fe04cf4bc7ef3768cc9b1a` لم يتقدم. محفوظة بصمات الحالة المحلية قبل العمل في `target/non-hr-performance-20261118/initial-hashes.json`؛ تشمل تعديلات سابقة لا تخص المبادرة. لا يشمل الإذن تشغيلًا حيًا أو HR أو Regression أو CI أو commit أو push.

## المسح وموجات التنفيذ

المسح الهيكلي يشمل مصادر الاختبارات والتجهيز والمستمعين ومخططات XML ونقاط الدخول المحلية. المراجعة الدلالية تركز على العائلات المتأثرة والجهات المستدعية؛ ليست شهادة بأن كل سطر في المشروع قابل للمشاركة.

1. **بيانات الاستعراض الأساسية:** توسيع `BasicDataFixtures` بمكوّن صغير لزوج ثابت داخل الكلاس في `ActivityNamedMasterListScenario` وورثته السبعة. الأسماء والأكواد والحقول الإضافية تتراجع قبل وبعد كل حالة؛ الإنشاء والتسجيل والاسترجاع والحذف تظل لدى المالك الحالي. `fixture.master.browse.scope=case` يرجع للعزل السابق. لا تشمل المشاركة CRUD أو المستخدمين أو الحسابات أو المخازن أو طرق الدفع.
2. **استعراض المشتريات:** مشاركة اختيارية لمجموعتي فلتر السداد ونوع المستند في `PurchaseListFilterValuesTest`، كل مجموعة بمورد مستقل وثلاثة مستندات ثابتة، عبر `PurchaseSeedInvoices` الموجود. `fixture.purchase.filters.scope=class` للتأهيل و`case` افتراضيًا. فحص العضوية الدقيقة وعدم الترحيل وثبات القيم قبل وبعد UI؛ باقي المشتريات تظل كما هي. `fixture.dataset.scope=case` يلغي المشاركة الجديدة أيضًا.
3. **التزامن وذيل التنظيف:** السماح الاختياري بتوازي كلاسات قوائم النشاط السبعة فقط عبر `suite.activityMasters.parallel=true`، مع الرجوع إلى القفل الحصري بالقيمة `false`. التحقق محليًا من ثبات اختيار الحالات وترتيب خطوات E2E وعدم توسع القائمة إلى كلاسات مالية. تقليل عدد السجلات يقلل عمليات الحذف، دون حذف أي انتظار إثبات ملكية أو قراءة تأكيد أو فحص `WorkerStoreHealth` أو كتابة `WorkerStoreJournal`.

تُحفظ الإعدادات الفعلية في دليل التشغيل ويُرفع إصدار عقد المشاركة؛ إعادة تشغيل قديمة أو مختلفة الإعدادات تُرفض بدل إعادة تفسيرها.

## نتائج المراجعة التي تمنع تحسينات غير آمنة

- **Sales:** الافتراضي المقاس للسبع حالات في `SalesListCoverageTest` محفوظ. باقي حالات الحفظ والتعديل والترحيل تحتفظ بعزلها.
- **Purches:** زوج الاستعراض الحالي لا يتغير. بيانات فلتر السداد ونوع المستند قابلة للمشاركة داخل مجموعتها فقط. اختبارات الحفظ والفروق المالية تظل UI وببيانات مستقلة.
- **Inventory:** `StoreTestData` يشارك الوحدات والفئات والمخازن الثابتة بالفعل؛ المسودات وحركات المخزون والأصناف ذات الأرصدة تظل مستقلة. المخزن الثاني شاهد عدم تأثير في `SalesScenarioTest` و`PurchaseScenarioTest`، فلا يُحذف.
- **Accounts/Vouchers:** فحص توازن وحفظ القيد ودفاتر الحسابات يتطلب UI والعزل المالي. نموذج API لقيد كامل غير موثّق في مصدر التطبيق المتاح؛ لا يُخمن. مشاركة الحساب الرئيسي الحالية لا تساوي مشاركة الحساب الفرعي.
- **POS/SpecialSales:** المراجع الثابتة مجهزة عبر API بالفعل؛ إعدادات الفرع والطاولات والفواتير المحلية/المعلقة تمنع تحرير القفل بشكل عام.
- **Master Data/Products/Dealers:** الوحدات والفئات وبيانات الأسعار الثابتة لها إعادة استخدام قائمة؛ حالات التفرد والعدادات والتعديل والحذف لا تدخل مشاركة جديدة. قوائم النشاط السبعة فقط مؤهلة هنا.
- **E2E:** `SalesEndToEndTest` و`SalesSettlementEndToEndTest` و`PurchaseEndToEndTest` و`PurchaseSettlementEndToEndTest` و`SupplyChainEndToEndTest` و`WarehouseEndToEndTest` و`ManufacturingSalesEndToEndTest` تعتمد على تسلسل إجراءات UI نفسه. متطلباتها المرجعية تستخدم API بالفعل. استبدال مستند الرحلة سيزيل تغطية؛ لا يُنفذ.
- **Cleanup:** لا تغيير في قواعد الملكية أو الفرع أو المصدر أو ترتيب الاعتماد أو أدلة الفشل والاسترجاع. لا تنظيف خارجي في هذه المرحلة.

## نقاط الدخول

`NativeInteractiveSuiteListener` و`ParallelSuitePlanner` يخدمان Smoke/Sanity/E2E؛ `XmlSuiteCatalog` يخدم الشاشات الفردية؛ `BusinessRunSuites` و`BusinessSuiteScheduling` يضيفان عقود النشاط؛ `DesktopRunProcess` و`StudioSmokeRun` يشغلان نفس الاختيارات من Studio. `GitHubBusinessRun` يُراجع ساكنًا فقط ولا يُشغّل. لا تعديل لتعريفات Regression أو HR ولا استخدام `Qualification` قبل فحص اختياراته.

## التحقق المحلي المخطط

اختبارات فعلية عبر API stubs للمشاركة والعزل والتلوث وتغير الفرع والتنظيف وفشل الحذف، واختبارات اختيار/جدولة Smoke/Sanity/E2E وXML دون إنشاء WebDriver حي، ثم `mvn test-compile` واختبارات Java المحددة وJS وTypeScript وبناء Studio. الأرقام الزمنية لا تُستنتج من هذه الاختبارات؛ التأهيل الحي ينتظر موافقة منفصلة بعد اكتمال التنفيذ.

## التنفيذ المكتمل والافتراضات المتبقية

المسح الهيكلي النهائي سجّل 1091 ملف Java و304 ملفات XML بعد استبعاد مسارات وأسماء HR وRegression. العدد يشمل مكونات مشتركة ومخططات مجمعة، ولا يعني أن كل XML صالح للتشغيل منفردًا أو خالٍ من الإحالات المستبعدة. توجد 76 إشارة آلية محتملة لتجهيز يتضمن حفظًا؛ هذه إشارات مراجعة وليست 76 تحويلًا آمنًا إلى API. التفاصيل والبصمات في `target/non-hr-performance-20261118/scope-inventory.json`.

المقارنة مع المانيفست التاريخي أظهرت 247 ملفًا قائمًا مختلف البصمة و870 مسارًا غير موجود في ذلك المانيفست خارج الأسماء المستبعدة؛ تشمل نقل الملفات والتغييرات المتراكمة قبل المهمة. لذلك لم يُفترض تطابق الفرع مع خط التحليل القديم. المقارنة المحفوظة `baseline-comparison.json` تفصل فرق HEAD عن فرق الحالة المحلية عند البداية. لا تنسب هذه الأرقام إلى تعديلات المبادرة الحالية.

### الموجة الأولى: قوائم البيانات الأساسية

- `TestSupport.ReadOnlyMasterFixtures` يملك ذاكرة داخل مالك `BasicDataFixtures` فقط، ويرفض عبور thread آخر أو endpoint غير مراجع. الإنشاء والجورنال والحذف والتحقق من الفرع تظل للمكوّن الأصلي.
- `CoverageTest.ActivityNamedMasterListScenario` يستخدم الزوج الثابت، ويحافظ على جميع اختبارات الاسم والكود والبحث الفارغ والمسح والترتيب والحقول الإضافية. يتأكد من ثبات الهوية والكود وحقول التجهيز قبل إعادة الاستخدام وبعد كل حالة، بما فيها حالة فشل UI. يحتفظ بقائمة السجلات الفريدة لفحص الترتيب دون تكرار نفس الزوج.
- الكلاسات المستفيدة: `CarColorsListValuesTest`, `CastingTypesListValuesTest`, `CementTypesListValuesTest`, `MaxTemperaturesListValuesTest`, `ConcreteCarsListValuesTest`, `ConcreteDriversListValuesTest`, `ConcreteProjectsListValuesTest`، كلها تحت `CoverageTest`.
- الافتراضي `fixture.master.browse.scope=class` لهذه الاستدعاءات الصريحة فقط؛ القيمة `case` أو المفتاح العام `fixture.dataset.scope=case` يرجعان للعزل السابق. الحسابات والمخازن والبنوك وطرق الدفع غير مقبولة في هذا المكوّن.
- حساب عدد السجلات عند تشغيل الحالات الست كاملة: 12 ← 2 لكل كلاس، أي 84 ← 14 للكلاسات السبعة. الاختبارات المحلية أثبتت إنشاء وحذف سجلين مملوكين لكل endpoint، وعدم حذف سجل أجنبي. الانخفاض الحسابي 70 إنشاءً و70 حذفًا؛ ليس توفيرًا زمنيًا مقاسًا.

### الموجة الثانية: فلاتر المشتريات وتقليل التجهيز

- `Purches.PurchaseFilterFixtures` يتيح المشاركة للمجموعتين `payment-status` و`document-type` فقط. لكل مجموعة مورد مستقل وثلاثة مستندات؛ لا تتسرب المشاركة للحالات الأخرى.
- `PurchaseListFilterValuesTest.paymentStatusShowsOnlyMatchingOwnedRows` و`documentTypeShowsOnlyMatchingOwnedRows` يحتفظان بأربع قيم DataProvider لكل منهما، وبنفس تحقق UI من العدد والكود والمورد والتاريخ والنوع والمبالغ.
- `ReadOnlyInvoiceSnapshot` الموجود يفحص القيم، مع فحص إضافي لعدم الإكمال والعضوية الدقيقة للمورد. فشل UI يظل الخطأ الأساسي؛ فشل التحقق اللاحق يُضاف إليه ولا يخفيه. الاستثناء يعيد نطاق fixture إلى الحالة الأصلية.
- المفتاح `fixture.purchase.filters.scope=class` اختياري؛ الافتراضي `case`. المفتاح العام `fixture.dataset.scope=case` يلغي المشاركة حتى مع اختيار `class` محليًا. زوج المشتريات القديم ومفتاح `fixture.purchase.browse.scope` لم يتغيرا.
- `PurchaseSeedInvoices` يستدعي `PurchaseTestData.seededItem`؛ يستخدم وصف الصنف بمخزن واحد **داخل نطاق الفلاتر المشترك فقط**. `PurchaseFixtureDefinitions.stockedItem` يعيد استخدام نفس وصف الصنف والأرصدة، ويُبقي المخزنين في المسارات السابقة. لا تغيير في رصيد الافتتاح 1000 أو أسعار 100/80 أو الصلاحيات أو حقول المستند.
- نتيجة العقد المحلي: 8 invocations تستخدم 6 مستندات بدل 24 عند تفعيل المشاركة، بموردين منفصلين ومخزن واحد بدل اثنين داخل هذا الكلاس. الرجوع إلى `case` يعيد مستندات مستقلة ومخزنين. التنظيف يحذف كل مستند مملوك مرة واحدة، مع بقاء ترتيب الاعتماد.
- لم توجد في الرحلات السبعة المذكورة خطوة UI يمكن استبدالها بمساعد API كامل ومثبت دون إزالة تغطية اختبارية. المراجع فيها تستخدم API بالفعل. لم يُنشأ payload مالي أو مخزني من التخمين، ولم يتغير ترتيب E2E.

### الموجة الثالثة: التزامن والإعدادات والأدلة

- `BranchIsolationListener` يقبل الكلاسات السبعة لقوائم النشاط تحت `suite.activityMasters.parallel=true` فقط؛ الافتراضي `false` يحافظ على القفل السابق. لا تحرير عام لأقفال POS أو المالية أو إعدادات الفرع.
- `FixtureSharingSettings.VERSION=4` يسجل `masterBrowse`, `purchaseFilters`, `activityMastersParallel` مع الإعدادات الموجودة. سياسة المبيعات `measured` للسبع حالات السابقة محفوظة.
- `StudioRunOptions`, `DesktopRunProcess`, `StudioFailedReplay`, `StudioRunHistory` يحفظون المفاتيح `masterBrowseScope`, `purchaseFilterScope`, `parallelActivityMasters` ويمررونها للعملية المحلية، ويعيدونها من السجل. إعادة المشاكل ترفض إصدارًا قديمًا أو اختلاف الإعدادات؛ الأدلة القديمة لا تُكتب من جديد.
- `studioModel.ts` و`main.tsx` يحفظان الإعدادات المحلية عند الاسترجاع، ويستبعدانها من طلب GitHub. `StudioGitHubRun` يرفض تمرير هذه الخيارات المحلية إلى dispatch بدل تجاهلها. لم يتغير أي workflow ولم يُرسل أي طلب CI. لم تُضف عناصر واجهة جديدة.
- `BasicDataFixturesApiStub` و`PurchaseFixtureApiStub` يدعمان كود السجل وترشيح المورد بما يطابق العقد المراجع. `scripts/fixture_transport.test.cjs` حصل على `window` محلي لكل استدعاء لمحاكاة مخزن قياسات التوقيت الموجود مسبقًا، دون أي تغيير في API التطبيق أو إضعاف assertions.

## التحقق المنفذ فعليًا — محلي فقط

- `mvn --offline ... test-compile`: ناجح. تجميع Maven الطبيعي يترجم مصادر المشروع؛ لم يشغّل اختبارات HR.
- حزمة Java النهائية المحددة بالاسم: **251 passed، 0 failed، 0 skipped**، وتشمل اختبارات التنظيف القديمة في Sales/Purches، `WorkerStoreRuntime/Pool/Health/Diagnostics/Cleanup`، حواجز الملكية والاسترجاع، الإعدادات وإعادة المحاولة، والاختبارات الجديدة الثلاثة: `ReadOnlyMasterFixturesTest`, `PurchaseFilterFixturesTest`, `NonHrPerformanceContractsTest`.
- الاختبارات الجديدة تتحقق من التلوث، المستند الإضافي أو المرحّل أو المكتمل أو المتغير، الفرع الآخر، المالك الآخر وthread آخر، الحذف المتعثر والجورنال المتبقي، التنظيف بعد الاسترداد المحلي، وعودة مفاتيح العزل بعد الفشل.
- JavaScript: **28 passed، 0 failed**. أول محاولة سجلت ستة إخفاقات لأن محاكاة `window` كانت ناقصة؛ أصلحت المحاكاة، مع حفظ المحاولة الأولى وعدم تغيير assertions.
- `tsc --noEmit` وبناء Vite إلى `target/non-hr-performance-20261118/ui-final`: ناجحان. لم يُستبدل `studio/dist` الخاص بالمستخدم.
- فحص التنسيق و`git diff --check` وفحص الأسرار والديون الجديدة: ناجحة. الملاحظات القديمة محفوظة في `static-checks.json`؛ لم يُجر refactor خارج النطاق لإخفائها.
- التحقق من مخططات الدخول: ثبات اختيار Smoke/Sanity/E2E وملفات XML الأربعة المتأثرة. كذلك توليد **15 مخططًا** للأنشطة الخمسة × المستويات الثلاثة، بعامل واحد مقابل ثلاثة مع تفعيل قائمة الاستقلال الجديدة، أثبت تطابق الاختيار وعدم دخول HR. لم تُنفذ الحالات داخل المخططات.

الأدلة المحلية في `target/non-hr-performance-20261118/`: `compile.log`, `contracts-final.log`, `build/surefire-reports`, `javascript-final.log`, `typescript-final.log`, `studio-build-final.log`, `qualification-plans/summary.json`, `static-checks.json`, و`final-verification.json`. ملفات `before/` تحفظ نسخ الملفات السابقة للمبادرة فوق التعديلات المحلية الأصلية.

## خطة التأهيل الحي المقترحة — تنتظر موافقة

معرّف المقارنة المقترح `NON-HR-PERF-Q1`. البيئة `Cloud / Demo`، سقف 3 متصفحات `LocalHeadless`، وبنفس نسخة المصدر والبناء في جانبي المقارنة. `TRANSACTION / NET_BASED / PERIODIC`؛ الضريبة الإضافية مفعلة للمطاعم فقط، وغير مفعلة لباقي الأنشطة. `fixture.pagination.scope=case`، المبيعات `measured` الحالية، وزوج المشتريات القديم `case`. لا بريد أو فيديو، وحماية الموارد مفعلة. لا تُستخدم تعليمات تعطيل الموارد الخاصة بالجولة التاريخية كتفويض لهذه الجولات.

### المرحلة الأولى: 18 تشغيل مقارنة

ثلاث مجموعات؛ لكل مجموعة ثلاثة أزواج بالترتيب `A/B/B/A/A/B`، بنفس الحالات والإعدادات. `A`: البيانات الأساسية `case`، فلاتر المشتريات `case`، وتوازي قوائم النشاط `false`. `B`: البيانات الأساسية `class`، فلاتر المشتريات `class`، والتوازي `true`. تبقى بقية الخصائص ثابتة، ولا يُستخدم المفتاح العام لتغيير سلوك المبيعات. يُبنى التخطيط في الجانبين من نفس الاختيار عبر `ParallelSuitePlanner` حتى تظل مرحلة القفل الحصري صحيحة في `A`.

1. `PUBLIC`: طريقتا `PurchaseListFilterValuesTest`، بإجمالي 8 invocations، مع أربع حالات ضبط أدناه؛ المجموع المستهدف 12 لكل تشغيل.
2. `CONCRETE`: الكلاسات الستة لقوائم الخرسانة كاملة، 36 حالة، ونفس حالات الضبط الأربع؛ المجموع المستهدف 40.
3. `CAR_SHOWROOM`: `CarColorsListValuesTest` كاملًا، 6 حالات، ونفس حالات الضبط الأربع؛ المجموع المستهدف 10.

حالات الضبط الثابتة: `Purches.PurchaseInvoiceCoverageTest.savesOwnedItemFromPicker`, `cashDocumentUsesOwnedPayment`؛ و`Invoice.SalesListCoverageTest.ownCustomerFilterReturnsOnlyOwnDocuments`, `previewOpensTheSelectedOwnedInvoice`. تثبت استمرار الحفظ UI والعزل المالي ومخزن المقارنة في المشتريات، والمشاركة المقاسة وحدودها في المبيعات. تُسجل فحوص تجهيز الفرع الإلزامية منفصلة عن هذه الأعداد. ملفات الانتقاء المقترحة للمراجعة في `proposed-pilots/`، وليست سجلات تنفيذ.

### المرحلة الثانية: 15 تشغيل تأهيل للمستويات الرئيسية

تشغيل Smoke ثم Sanity ثم E2E، مرة لكل نشاط `PUBLIC`, `RESTAURANT`, `CONSTRUCTION`, `CONCRETE`, `CAR_SHOWROOM` بالإعدادات الثابتة أعلاه وبجانب `B`. الأعداد التالية **methods مختارة وليست invocations أو نجاحات** من المخطط المحلي:

- `PUBLIC`: ‏Smoke 14، Sanity 56، E2E 41.
- `RESTAURANT`: ‏12، 70، 48 بالترتيب.
- `CONSTRUCTION`: ‏15، 60، 44.
- `CONCRETE`: ‏14، 60، 42.
- `CAR_SHOWROOM`: ‏11، 47، 16.

تعكس الأعداد قواعد انطباق النشاط والسياسة الحالية، وتُحفظ الاستبعادات الصريحة مع كل تشغيل. ليست شهادة تغطية لكل تركيبات الضرائب والجرد. لا تُشغّل Regression، ولا يُجمع كتالوج الشاشات كله في تشغيل مكافئ لها.

### المرحلة الثالثة: 4 تشغيلات لنقاط دخول الشاشات المتأثرة

مرة لكل XML أصلي: `suites/modules/purchases/purchase-list-testng.xml` على `PUBLIC`؛ `concrete-master-list-review-testng.xml` و`concrete-extended-master-lists-review-testng.xml` على `CONCRETE`؛ `car-color-list-review-testng.xml` على `CAR_SHOWROOM`. نفس إعدادات `B`. سقف المتصفحات ثلاثة؛ قد يكون الاستخدام الفعلي أقل في ملف يحتوي كلاسًا واحدًا، ولا يُحوَّل إلى parallel methods لتحقيق رقم مصطنع.

**الإجمالي المقترح: 37 تشغيلًا متتابعًا في ثلاث مراحل. لا توجد موافقة تنفيذ حي حتى الآن.** نجاح مرحلة شرط للانتقال للتالية؛ لا تشغيلين متنافسين في checkout أو الفرع نفسه.

### قياس النتيجة والتنظيف

بعد كل تشغيل: إثبات اختيارات methods وinvocations والحالات والنجاحات والفشل والتخطّي، والأزمنة الكلية والتجهيز والتنفيذ والتنظيف والانتظار على الأقفال، وعدد السجلات والمخازن و`worker-stores.json`، مع إثبات أن حالات المشتريات الضابطة ظلت `case` وبمخزن المقارنة. لا تُحسب الجولة ذات فشل وظيفي أو تنظيف غير مؤكد كعينة مقارنة صالحة. يُحسب الفرق داخل كل زوج والـ Median والمدى وMAD، وتُذكر فترات التوقف والتحميل الخارجي.

التنظيف يقتصر على سجلات التشغيل المملوكة وفرعه المؤقت، بترتيب الاعتماد وفحوص المصدر/الفرع الحالية، ثم إثبات حذف الفرع وغياب المعلّقات الخاصة بالتشغيل. **أي فشل تنظيف يوقف جميع المراحل فورًا** مع حفظ logs وAllure ولقطات الفشل والجورنالات وبصماتها؛ لا حذف لجورنال، ولا استرداد أو تنظيف واسع تلقائي. يُعرض نطاق استرداد السجلات المملوكة المحدد للموافقة عند الحاجة.

لا يوجد قياس زمني حي جديد ولا تأهيل حي لهذه التغييرات. القرار النهائي بشأن إبقاء افتراضي مشاركة البيانات الأساسية أو تفعيل فلاتر المشتريات والتوازي افتراضيًا ينتظر النتائج. الافتراضي المقاس السابق للمبيعات لا يُعاد تقييمه ببيانات هذه الاختبارات المحلية.

## قائمة الملفات المعدلة لهذه المبادرة

- `docs/project/AUTOMATION_ARCHITECTURE.md`
- `docs/project/CHANGELOG.md`
- `docs/project/DECISION_LOG.md`
- `docs/project/PROJECT_OVERVIEW.md`
- `docs/project/SYNC_STATE.json`
- `docs/testing/DESKTOP_LAUNCHER.md`
- `docs/testing/NON_HR_PERFORMANCE_20261118.md`
- `scripts/fixture_transport.test.cjs`
- `src/main/java/Plugin_ERP/Util/FixtureSharingSettings.java`
- `src/test/java/CoverageTest/ActivityNamedMasterListScenario.java`
- `src/test/java/Purches/PurchaseFilterFixtures.java`
- `src/test/java/Purches/PurchaseFilterFixturesTest.java`
- `src/test/java/Purches/PurchaseFixtureApiStub.java`
- `src/test/java/Purches/PurchaseFixtureDefinitions.java`
- `src/test/java/Purches/PurchaseListFilterValuesTest.java`
- `src/test/java/Purches/PurchaseSeedInvoices.java`
- `src/test/java/Purches/PurchaseTestData.java`
- `src/test/java/SuiteSupport/BranchIsolationListener.java`
- `src/test/java/SuiteSupport/DesktopRunProcess.java`
- `src/test/java/SuiteSupport/NonHrPerformanceContractsTest.java`
- `src/test/java/SuiteSupport/StudioFailedReplay.java`
- `src/test/java/SuiteSupport/StudioGitHubRun.java`
- `src/test/java/SuiteSupport/StudioRunHistory.java`
- `src/test/java/SuiteSupport/StudioRunOptions.java`
- `src/test/java/TestSupport/BasicDataFixtures.java`
- `src/test/java/TestSupport/BasicDataFixturesApiStub.java`
- `src/test/java/TestSupport/ReadOnlyMasterFixtures.java`
- `src/test/java/TestSupport/ReadOnlyMasterFixturesTest.java`
- `studio/src/main.tsx`
- `studio/src/studioModel.ts`

ظهرت أثناء المهمة إضافات توثيق وتصميم غير متعلقة بها؛ لم تُعدَّل ملفاتها. إضافات `CHANGELOG` و`DECISION_LOG` وحالة التزامن أُلحقت بالحالة الأحدث مع حفظ جميع القيم السابقة. المانيفست الأول لا يشمل أسماء الملفات العربية غير الملتقطة وقتها؛ لذلك لا يدّعي التقرير مقارنة تاريخية لبصماتها. مصدر Java وHR وXML المستبعد ذو الأسماء الملتقطة خضع للتحقق بالبصمات.


## تحديث التنفيذ الحي — 2026-11-19

وافَق المستخدم على التشغيلات الـ37، ثم طلب تعطيل حماية الموارد للخطة فقط. نُفذت `01-PURCHASE-A`: خمس حالات ناجحة وثماني حالات فاشلة بسبب null عند قراءة `paid` أثناء تجهيز الفلاتر. تأكد التنظيف الكامل للمخزنين المشتركين والفرع، دون جورنالات معلقة. توقفت الخطة عند خط الأساس بموجب شرط نجاح المرحلة؛ لم يبدأ B أو أي من التشغيلات الـ36 الباقية، ولا توجد مقارنة زمنية صالحة. بقي المصدر والـassertions ثابتين. [التقرير الحي المفصل](NON_HR_PERF_Q1_20261119.md)، والدليل `target/non-hr-perf-q1-20261119-01/final-verification.json`.
