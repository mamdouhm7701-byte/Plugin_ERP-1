# اختلافات البيزنس الموثقة

توضيح صاحب المشروع يوم 14 ديسمبر 2026 يلغي افتراض ظهور الحسابات الفرعية في عرضي كشف الأستاذ بالرئيسي وظهور الحساب الرئيسي في قائمة الدخل. السجلات ACC-LEDGER-001 وACC-LEDGER-002 وACC-REPORT-001 وACC-REPORT-002 تاريخية فقط. تظل مطابقة قيم الإجماليات مطلوبة.

المعرفات التالية داخلية لحالات الاختبار، وليست أرقام تذاكر خارجية. تختلف النتائج الحية عن بلاغ المستخدم أو افتراض تجهيز. تبقى التوقعات الصحيحة فعالة؛ لا نعدّل التطبيق أو نحول الفشل إلى تخطٍ.

## REST-ROUNDING-001 — التقريب المبكر مع الإضافية

- القاعدة: يحتفظ الحساب بالدقة الوسيطة، ويقرب الإجمالي النهائي لرقمين؛ لا تُفرض خانتان على كل حقول الشاشة.
- تجربة NetBased: سعر25.036، كمية1، إضافية100% أعلى من حد25. المتوقع إضافية25.036 ووعاء50.072 وVAT7.5108، ثم صافي57.58. التطبيق احتفظ بسعر البند25.036 لكنه عرض إجمالي25.04 وإضافية25.04 ووعاء50.08 وVAT7.51 وصافي57.59.
- تكرار بصنفين مستقلين من نفس السعر: المتوقع115.17، الفعلي115.18.
- النطاق المثبت: حساب المسودة على فرع مطاعم جديد؛ الحالتان توقفتا قبل الحفظ. لا يُدّعى خطأ المستند المحفوظ أو كل سياسات الضريبة بهذا الدليل.
- الحالة: `SpecialSalesTest.RestaurantAdditionalTaxBoundaryTest`، والدليل `evidence/restaurant-final-rounding-discrepancy.json`، وسجل `target/extended-restaurant-net-live.log`.

## REST-RETURN-001 / REST-RETURN-002 — المرتجع لا يرد الحد الأدنى الأصلي للإضافية

- أكد المستخدم أن المرتجع يجب أن يرد الضريبة، وأبلغ عن وجود مشكلة. أضيفت حالتا المرتجع الجزئي والكلي بتوقعات فعلية.
- تحقق حي NetBased: المصدر بيع مطعم مدفوع بكمية3، سعر10، إضافية75 وVAT15.75 وصافي120.75. نجحت مطابقة المصدر وحفظه وقراءته قبل فتح المرتجع المرتبط.
- كمية مرتجعة1: المتوقع إضافية25 وVAT5.25 وصافي40.25؛ المسودة الفعلية إضافية10 وVAT3 وصافي23.
- كمية مرتجعة3: المتوقع إضافية75 وVAT15.75 وصافي120.75؛ المسودة الفعلية إضافية30 وVAT9 وصافي69.
- الحالة: `SpecialSalesTest.RestaurantAdditionalTaxReturnTest.linkedReturnRefundsOriginalAdditionalTaxAndVat`. ربط المصدر والصنف والكمية تحقق قبل المقارنة. الحالتان توقفتا قبل حفظ المرتجع؛ أثر المخزون بعد الحفظ لم يتأهل بهذه التجربة.
- سجل التجربة: `target/extended-restaurant-net-live.log`. تفاصيل الأرقام في `evidence/restaurant-linked-return-discrepancy.json` بعد تصديرها من مرفقات التشغيل.

## فروق سابقة ما زالت فعالة

- NetBased مع خصم حركة10%: الإضافية يجب أن تنخفض إلى90، والتطبيق أبقاها100. التفاصيل في `RESTAURANT_ADDITIONAL_TAX_AR.md`.
- ItemBased: تفاعل الإعفاء والإضافية، وVAT على الحد الأدنى25، لا يطابقان القاعدة المعتمدة. الأدلة في `evidence/restaurant-minimum-itembased-discrepancy.json`.
- العقود: الكمية المتبقية بعد الفوترة الجزئية/الكلية لا تُخصم تلقائيًا. الدليل `evidence/construction-contract-remaining-discrepancy.json`.
- الخرسانة تحت الإجراء: قراءة المستند ناجحة، وشاشة التعديل فارغة رغم تحميل بياناته. الدليل `evidence/concrete-underreview-reopen-discrepancy.json`.

## حدود التحقق المحاسبي

قراءات الفروع الجديدة أظهرت `accounts={}`. اكتمل بعد ذلك ربط حسابات اختبار مملوكة والتحقق الحي من قيد بيع آجل واحد لكل من الدوري والمستمر على النشاط العام/NetBased. الدوري طابق العميل230 والمبيعات200 والضريبة30؛ المستمر أضاف تكلفة160 ومخزون160 على تكلفة إنشاء مستقلة80×2. كلاهما ألغى الترحيل وحذف القيد الملغى والبيانات والفرع. الأدلة `evidence/public-periodic-accounting.json` و`evidence/public-continuous-accounting.json`. لا يُعمم ذلك على بقية الأنشطة أو السياسات أو المرتجعات، ولا يُسجّل نقص الربط أثناء التجهيز كبج في الحسابات.


## تشخيص التشغيل وCI — 28 أكتوبر

- PR40، revision `9c9b81af66e31a498aba213f4e6d5beb38f8ae7e`، run40687926692: فشل Windows وUbuntu في نفس3 اختبارات `BusinessRunListenerTest`. السبب: helper اختار بيانات Demo المحلية بدل بيانات اختبار مستقلة؛ GitHub لا يحتوي ملف الدخول المحلي. الإصلاح يمرر `contract-user/contract-secret` إلى الهدف الوهمي داخل الاختبار فقط. لا يلغي فحص بيانات الدخول للتشغيل الحقيقي.
- تحقق محلي ببيانات Demo فارغة: `target/ci-without-demo-credentials.log`،851 اختبارًا بلا فشل أو تخطٍ. نجاح GitHub نفسه يحتاج رفع التعديل وتشغيل الـworkflow؛ لم يُدّع نجاحه عن بُعد.
- رن IntelliJ الساعة15:41: ملف `temp-testng-customsuite.xml` اختار `cleanup/setup/verifyProfileBeforeScenario/fixtures/scenario` فقط، دون أي `@Test`. سجل `test-outputs/Logs/log_2026-10-28_15-41-27.log` انتهى بعد اكتشاف دوال التجهيز. تقرير `allure-report/widgets/summary.json` كان صفر حالات، وليس فشل بيزنس أو تعطيل التستات. التشغيل الصحيح `Alt+Shift+F10 > ERP - Business run`، مع تجنب Rerun Failed حين يحدد دوال التجهيز فقط.
- الترحيل الدوري: تحقق حي فعلي ناجح لقيد فاتورة مملوكة، مع مطابقة حساب العميل والمبيعات والضريبة والتكلفة المستقلة، ثم إلغاء الترحيل وحذف القيد الملغى وبياناته والفرع. الدليل `evidence/public-periodic-accounting.json`. تأهل المستمر لاحقًا بدليل مستقل `evidence/public-continuous-accounting.json`؛ بقية السياسات والأنشطة غير مثبتة بهذا التشغيل.


تحقق محلي سابق مجمع:853 اختبارًا، صفر فشل/أخطاء/تخطٍ، في `target/business-and-ci-current-validation.log`، مع Spotless وبيانات Demo فارغة. ربطت اختبارات دقة إجمالي البيع والقيود المحاسبية بالحزم الأوسع حسب النشاط؛ لا تضاف هذه الرحلات الطويلة إلى Smoke.


## SALES-ROUNDING-001 — التقريب المبكر في البيع العام

على فرع عام/ضريبة على الصافي: صنف بسعر25.036 أعطى صافي28.80 بدل28.79، وصنفان مستقلان أعطيا57.59 بدل57.58. السعر المحفوظ للصنف تحقق قبل الإضافة، والتوقع مستقل ويحافظ على الدقة الوسيطة. الحالتان توقفتا في المسودة قبل الحفظ. الدليل `evidence/public-final-rounding-discrepancy.json`؛ بيانات وفرع التجربة حُذفت.

## إتاحة السجل — تشخيص غير معتمد كحالة بيزنس تلقائية

تحديث 31 أكتوبر 2026: أكد صاحب المشروع أن شاشة سجل العمليات حُذفت من البرنامج. أزيل ملف اختبار الوصول المتبقي؛ المسار القديم ليس شاشة ناقصة أو عيب تطبيق مفتوحًا. يبقى `evidence/history-access-unqualified.json` دليلًا تاريخيًا فقط.

## السبب الأصلي لتجاهل المطاعم في IntelliJ

راجعنا ملف تاريخ IntelliJ لتشغيل15:15: تنظيف `RestaurantMinimumAdditionalTaxTest` واجه `Network Error` على API بيئة Test، ثم `RestaurantAdditionalTaxSmokeTest.setup` لم يؤكد الدخول خلال30 ثانية؛ تجاهل TestNG حالاته الثلاث التابعة لفشل التجهيز. تشغيل15:41 أعاد دوال التجهيز فقط دون حالات. لا توجد `enabled=false` لهذه الحالات. استعادت محاولة لاحقة السجل المملوك `ff1a9446-e49` وحذفت بياناته والفرع `business-f50fe55538203f1b` بعد التأكد من عدم وجود رن نشط؛ سجل الاسترجاع `target/user-restaurant-run-recovery.log`.


## التحقق النهائي — 28 أكتوبر 2026، 18:21

`target/business-and-ci-final-verification.log`:868 اختبارًا محليًا دون فشل أو أخطاء أو تخطٍ، مع بيانات Demo فارغة وSpotless ناجح. التقارير التشغيلية الأربعة ومرتجع الشاسيه تأهلا حيًا بدليلَي `evidence/business/concrete-operational-rendered-reports.json` و`evidence/business/showroom-linked-chassis-return.json`. هذه النتائج لا تحول حالات التطبيق الحية الفاشلة أعلاه إلى نجاح؛ التشغيل الكامل للحزم مؤجل بطلب المستخدم. كل الفروع85 المؤكدة في سجل التشغيل حُذفت، بما فيها فرع Test المسترجع.


## STORE-LIST-001 — ملاحظات تسوية التالف لا تظهر في الاستعراض

- تحقق حي على فرع Demo تجريبي مستقل بتاريخ 1 نوفمبر 2026: أُنشئت تسوية تالف بملاحظات فريدة، ونجحت قراءة المستند المحفوظ ومطابقة الملاحظات والكود والأثر المخزني. عند فتح الاستعراض وقراءة صف المستند نفسه، ظهر عمود الملاحظات بخانة فارغة.
- الحالة: `StoreTest.DamageAdjustmentTest`، الطريقة الموروثة `SM_ListStructure`. التوقع يظل فعّالًا؛ لا يحول الفشل إلى تخطٍ.
- يختلف هذا عن عدم وجود عمود ملاحظات في قوائم الإضافة والصرف والتحويل؛ تلك شاشات لها أعمدة مختلفة ويجب مراجعتها وفق تصميمها الفعلي.
- الدليل الأصلي: `target/coverage-resumption-live-2026-11-01/allure-results/2e37a197-eabc-4e9b-a43f-85012d2b90b1-result.json`. الجولة ما زالت تنظف بياناتها؛ لا يُعلن اكتمال تنظيف الفرع قبل نتيجة النهاية.
- تكرر نفس الاختلاف في الجولة الثانية بفرع مستقل، وصُنّف `APPLICATION_DEFECT` بالتوقيع المحدد. بيانات الصف والملاحظات المحفوظة في `evidence/damage-list-notes-2026-11-01.json`. المعرف داخلي وليس تذكرة خارجية؛ إعادة الاختبار بعد إصلاح التطبيق ما زالت مطلوبة.


## PURCH-REPORT-001 — تقرير مشتريات الأصناف يضيف ضريبة غير موجودة بالفاتورة

- نشاط عام، سياسة على الصافي، فاتورة مشتريات آجلة محفوظة من الواجهة لمورد غير ضريبي، كمية 3 وسعر 100. القراءة بعد الحفظ تؤكد الصافي 300 والضريبة صفر.
- تقرير مشتريات الأصناف لنفس الكود 7 والمورد والصنف يعرض الضريبة 45 والصافي 345؛ صف الإجمالي يكرر نفس الاختلاف. تقارير المشتريات التفصيلي والإجمالي وطرق الدفع والموردين نجحت بمطابقة المستند الصحيح.
- الحالة مستقلة داخل `PurchaseReportContentTest.filteredReportMatchesSavedUntaxablePurchaseAndExcludesOtherSupplier`. التوقع يظل فعّالًا ولا يُستثنى التقرير بسبب العيب.
- الدليل: `evidence/purchase-item-report-tax-2026-11-01.json`. المعرف داخلي وليس تذكرة خارجية. اكتمل تنظيف بيانات الجولة وحذف الفرع؛ الدليل `evidence/purchase-dealer-native-2026-11-01.json`. إعادة الاختبار بعد إصلاح التطبيق مطلوبة.

### FIN-REPORT-001 — فلتر العميل في تقرير سند القبض

العميل المختار يظل ظاهرًا قبل عرض التقرير، لكن الطلب يرسل `dealerId=null`؛ فيظهر سند العميل المطلوب 100.25 ومعه سند عميل المقارنة 40. تكرر العيب في فروع مستقلة. الحالات تبقى مفعلة، ولا يصنف اختلاف عام أو انتهاء مهلة بهذا العيب. الدليل: `evidence/receipt-report-customer-filter-2026-11-01.json`.

### ACC-MASTER-001 — ملاحظات مركز التكلفة لا تظهر بعد إعادة الفتح

تكرر في فرعين مستقلين: طلب إنشاء مركز التجربة يتضمن ملاحظاته، لكن إعادة فتح نفس الاسم والكود تعرض حقلًا فارغًا بعد انتظار15ثانية. القراءة التفصيلية لا تعيد حقل الملاحظات. الاسم والكود وبقية بيانات الهوية تظهر صحيحة. حالة `MasterCoverageScenario.savedNotesSurviveReopening` تبقى مفعلة؛ التصنيف مقيد برسالة التشخيص الخاصة بمركز التكلفة، ولا يشمل أي انتهاء مهلة عام. الدليل `evidence/cost-center-notes-native-2026-11-02.json`. لا توجد تذكرة خارجية بعد.

### ACC-MASTER-002 — ملاحظات الحساب لا تظهر بعد إعادة الفتح

تكرر فقدان الملاحظات في دليل الحسابات بعد حفظها وفتح نفس الكود والاسم. توثيق النموذج **قبل** القراءة التشخيصية يثبت أن الكود والاسم العربي والإنجليزي محملون والملاحظات فارغة، ولا يوجد تحميل للنموذج؛ أيقونة إعدادات المظهر الدوارة ليست انتظار بيانات. صورة التحميل في المحاولات السابقة كانت أثناء طلب القراءة التشخيصية اللاحق، لذلك صححنا تفسيرها ولم نضعف التوقع. الحالة تبقى مفعلة. الدليل `evidence/account-notes-native-2026-11-02.json`. معرف داخلي بلا تذكرة خارجية حاليًا.


### ACC-REPORT-001 — حساب الإيراد الرئيسي يعرض صافي الربح بدل رصيد ابنه

تجربة نشاط عام/ضريبة على الصافي/جرد مستمر: كمية 3 وسعر 100 وتكلفة 80. قائمة الدخل تطابق الحساب الفرعي للإيراد -300 والتكلفة 240 وصافي الربح -60، لكن الحساب الرئيسي للإيراد يعرض -60 بدل -300 رغم أن التكلفة تحت حساب رئيسي آخر. تحققت طبيعة الحسابات وتأثيرها المحاسبي من القراءة بعد الحفظ، ثم طابق الفحص اسم ورمز الرئيسي ومبلغه من صندوق النص الفعلي في التقرير.

الحالة مستقلة ومفعّلة ولا تُضعف المقارنة لقبول صافي الربح مكان الإيراد. تعثر قراءة النص المنسق أو عدم ظهور صف لا يصنّف تلقائيًا بهذا العيب؛ التصنيف مقيد باختلاف مبلغ الرئيسي بعد مطابقة الابن والهوية. نجحت الحالتان الطولية والعرضية للميزانية وحالة صفوف وإجماليات قائمة الدخل في نفس الجولة. الدليل `evidence/statement-account-validation-continuous-native-2026-11-02.json`. معرف داخلي، ولا توجد تذكرة خارجية بعد. بقية التركيبات تحتاج تأهيلًا مستقلًا.

متابعة التأهيل: إعادة مستقلة للجرد المستمر لم تُظهر صف الرئيسي، وكذلك إعادة الجرد الدوري، بينما ظهر ونجح في محاولة دورية سابقة. هذه النتائج محفوظة كـ«تحتاج مراجعة» ولا تُنسب آليًا إلى اختلاف المبلغ ACC-REPORT-001. دليلا المتابعة `evidence/statement-parent-known-issue-native-2026-11-02.json` و`evidence/statement-periodic-zero-visible-native-2026-11-02.json`.

### ACC-REPORT-002 — حساب الإيراد الرئيسي لا يظهر مع ظهور ابنه

تكرر غياب اسم وكود الرئيسي المحفوظ والمصنف لقائمة الدخل، رغم ظهور ابنه المرحل وإلغاء إخفاء الأرصدة الصفرية. فحص عناصر التقرير الفعلية وصورة الصفحة أكدا غياب الصف في تجربة مستقلة، لا فقده في القارئ. التشخيص مسجل منفصلًا عن اختلاف مبلغ الرئيسي ACC-REPORT-001؛ لا يشمل أي رسالة عامة عن صف مفقود. تبقى الحالة فاشلة ومفعلة. إعادة تصنيف التشغيل الفعلي قيد التحقق، ولا تُعدل النتائج الخام السابقة بأثر رجعي.

STORE-LIST-001 was reproduced again on2November:strengthened damage list check first matched code/date/store/time, then found the exact saved notes blank in the displayed Notes column. It remains FAILED/APPLICATION_DEFECT. Evidence: [warehouse-list-values-five-native-2026-11-02.json](evidence/warehouse-list-values-five-native-2026-11-02.json). This run finished owned-data cleanup and deleted branchf483e208cf090be8;4 other warehouse list cases passed.


## POS-CREDIT-001 — Credit POS does not update registered customer debt (2026-11-02)

Native Public/NetBased/Continuous: UI saved an owned Credit/POS invoice with net115, paid0, no payments, exact registered taxable customer and zero discount. Stock999 passed; currentDebit/currentCredit/prevDebit/prevCredit all remained0 instead of customer debt115. Application defect; source assertions preserved. The original raw report is NEEDS_REVIEW and has not been rewritten. The guarded signature for subsequent runs requires this exact method and unchanged zero readback after persisted identity/payment/stock checks. Ticket is not invented. Evidence: [native verification](evidence/warehouse-filters-pos-credit-native-2026-11-02.json). Owned data/branch cleanup completed.


## USERS-SEARCH-001 / USERS-SEARCH-002 — User full-name/login-name search excludes the matching user (2026-11-02)

These two failed acceptance cases share one observed cause group, USERS_SEARCH_BINDING. Both exact owned users exist in loaded list data; entered filter matches fullName/userName, the table is idle, but the rendered result is empty. The table includes only arabicName/code in its filter fields, while the source user has fullName/userName and no arabicName. Code search, missing search after a matching code, clearing search and all5 rendered identity columns passed. Independent assertions remain; no application source was modified. Exact method/field signature guards classification. Original raw results remain NEEDS_REVIEW; replay with registry classification is separate. No external ticket invented.

## ACC-TAX-001 — تقرير الضرائب يصفّر قيمة وصافي فاتورة معفاة

في سياسة الضريبة على الأصناف، الفاتورة المطلوبة محفوظة بكمية 3 وسعر 100: القيمة والصافي قبل وبعد الضريبة 300، والضريبة صفر. تعريف عميل التجربة ضريبي والصنف معفى. التقرير يعرض نفس الكود والعميل والتاريخ ونوع الحركة والكمية 3، لكنه يعرض القيمة والصافي قبل وبعد الضريبة وإجمالياتها بصفر. تكرر العرض في ملاحظة مستقلة، وفاتورة عميل المقارنة مستبعدة. الفرعان نُظفا وحُذفا.

الدليل: [الفاتورة المحفوظة وخلايا التقرير](evidence/tax-report-exempt-values-zero-native-2026-11-02.json). النطاق المؤكد: Public / ItemBased / Continuous. اتجاه الإشارة المحاسبية ليس سبب هذا الاختلاف، لأن الصفر يخالف مقدار الفاتورة نفسه. الفشل الخام محفوظ، والتحقق من التصنيف الآلي اللاحق جارٍ. المعرّف داخلي، ولا توجد تذكرة خارجية بعد. خطأ تمرير الإعفاء المؤقت في الاختبار موثق منفصلًا وتم تصحيحه؛ لا يُنسب للتطبيق.


## ACC-LEDGER-001 / ACC-LEDGER-002 — Main ledger omits posted child

Two independent detail/total acceptance cases share MAIN_LEDGER_CHILD_FILTER. Standard ledger first matched the same owned child account/code with debit345 credit0 balance345; main-account report received the correct parent code but omitted the child. UI-created posted3unit invoice and unposted1unit invoice share the customer account. Original failures remain preserved; branch0bae927e63df138a DELETED after posting/binding restoration. Evidence: [native result](evidence/main-ledger-content-missing-child-native-2026-11-02.json). Guarded classification replay running. Internal IDs only; no external ticket invented.


## STORE-REPORT-001 — Receipt summary omits supplier and receipt numbers

Public/NetBased/Continuous:detail receipt report matched own supplier/code/date/item/unit/qty3/cost80/total240 and totals. Summary matched own item/barcode/unit/qty3/value240 but supplier cell missing; independent layout showed both supplier and receipt-number columns empty. Source assertion remains failed. Initial4-case run3passed1failed, branch2766dd5636d3d029 DELETED. [Evidence](evidence/warehouse-receipt-damage-report-content-native-2026-11-02.json). Exact outgoing code/bothblank guarded replay running; raw failure unchanged. Internal identifier only, no external ticket.


## REST-DISCOUNT-001 — Closed paid restaurant order loses discount type reference

Fresh Demo Cloud Restaurant/NetBased/noadditional: UIheldinternalorder100,explicitowneddiscount10percent identity asserted before closing. Paid/closed invoice complete=true,onhold=false,total100,discount10/10percent,base90,VAT13.5,net/paid103.5 but discountTypeId=null. Formal assertion failed after all financial/state checks. Filtered/global discount reports empty in earlier observations; reporting impact remains separate from proven reference loss. Internal ID only; no external ticket. Original raw result `target/coverage-restaurant-discount-reference-native-2026-11-03`; cleanup/classified replay pending.

### REST-QR-001 — Table QR rendering error

- Confirmed application failure on Demo Cloud Restaurant/NetBased without additional tax. Exact selected owned table number matches the printed label, but the QR element displays `#Error` in a visible report-engine alert table.
- Formal case: `SpecialSalesTest.TableQrReportContentTest.selectedTableNumberMatchesAndQrElementHasNoRenderingError`; exact signature `TABLE_QR_RENDERING_ERROR:` required. Generic ownership/wait failures are not classified under this issue.
- Evidence: [raw formal failure](evidence/table-qr-rendering-error-native-2026-11-03.json). Owned branch `9a4a0738c35ea825` deleted. [Classified replay](evidence/table-qr-classified-stagnation-observation-native-2026-11-03.json) reproduced APPLICATION_DEFECT and branch `57d61f115ddea4ab` deleted. Machine decoding/destination validity remain OPEN. Internal ID only; no external ticket created.

### ACC-COST-001..004 — Saved cost-center allocation missing in four report views

- Four acceptance cases share cause group `COST_CENTER_SAVED_ALLOCATION_MISSING`; they are not four established backend causes. Public/NetBased/Continuous, exact owned distributable sales account and child center, UI sales allocation300 persisted with correct name/notes. Outgoing report accountId/costCenterId/groupBy verified before absence assertion.
- Detail/total grouped by Account and CostCenter omit the saved center. Expected immediate report visibility follows the owner rule: only trial balance/general ledger/balance sheet require posting. Backend root cause remains unverified.
- [Formal raw evidence](evidence/cost-center-report-missing-allocation-native-2026-11-03.json); branch `59608070767355fe` deleted. [Classified replay](evidence/cost-center-report-classified-replay-native-2026-11-03.json) reproduced all four APPLICATION_DEFECT failures; branch `6ad49b43853e3c4e` deleted. Column/financial total checks not reached; no full report coverage claim. IDs are internal; no external tickets created.


### REST-REPORT-001..004 — Closed discounted restaurant invoice absent from report

Four formal cases share `RESTAURANT_DISCOUNT_REPORT_SOURCE_MISSING`. Own paid/closed invoice100,discount10,base90,VAT13.5,net103.5 persisted; exact outgoing own customer ID verified. Report omits invoice. Each negative case verifies the positive baseline first, so missing data remains a failure rather than a false successful filter. Related source issue REST-DISCOUNT-001 exists; causation is not separately established. [Raw evidence](evidence/restaurant-discount-report-missing-invoice-native-2026-11-03.json). Owned branch deleted. Numeric/type/date/filter assertions remain blocked; internal IDs, no external tickets. Classified replay tracked separately.

### SALES-ADV-REPORT-001..004 — Paid cash sales order absent from advance consumption report

Four formal cases share `CASH_ORDER_ADVANCE_REPORT_MISSING`. Own cash order paid345/net345, unchanged stock and exact outgoing own customer ID verified; expected advance345/unconsumed345/consumed0/executed0 cannot be matched because the order row is missing. Related cash-order customer balance issue exists; backend relationship remains unproven. [Raw evidence](evidence/advance-consumption-report-missing-order-native-2026-11-03.json). Owned branch deleted. Negative customer/start/end filters stop at positive baseline failure. Internal IDs, no invented external tickets.

### Loyalty reversal cleanup blocker — owned phone ledger retained

After normal owned POS invoice deletion, its unique owned phone still has5points/amount1. Original branch option restored, exact phone recovery journal and owned branch retained; no global rates or point balances reset. Read-only schema has no phone-ledger mutation/reset endpoint, and shipped UI uses the same POS delete path as the fixture. [Evidence and limitations](evidence/loyalty-report-layout-and-cleanup-blocker-native-2026-11-03.json). Four new formal cases remain unexecuted/unintegrated pending safe reversal; an observed diagnostic is not four passed acceptance cases.

### CONCRETE-CAR-SEARCH-001..003 — Cars native search leaves both owned rows visible

ConcreteNetBasedContinuous: own car names/codes/plate columns match. Exact name and unmatched native query reach both the input and BTable.filter, but computed/visible rows retain both own cars. Three formal search methods fail; one shared cause group, not three backend causes. Evidence: [native binding replay](evidence/concrete-native-search-binding-replay-2026-11-03.json). All own records/branch deleted. Guarded classification requires matching input/table query, one visible table/input and idle state; generic timeouts and Drivers/Projects are not automatically assigned these IDs. Internal IDs only; no external ticket. Guarded classified replay pending.

Cars search follow-up: [three guarded native failures](evidence/concrete-car-search-guarded-failures-native-2026-11-03.json) each verify matching query in one input/idle table; branch deleted. Inherited Allure fullName caused the raw NEEDS_REVIEW classification. Safe concrete-class lookup now verifies declaring method by reflection without changing fullName/history. [Offline derived classification](evidence/concrete-car-search-derived-classification-2026-11-03.json) resolves all3APPLICATION_DEFECT references; original result files unchanged. This is not another ERP execution.

### CONCRETE-DRIVER-SEARCH-001..003 / CONCRETE-PROJECT-SEARCH-001..003

Three independent native search cases per screen reach the exact own-name/unmatched query in one visible input and one idle table, but rows do not match. Initial code/name/driver nature columns verified. [Six guarded native failures](evidence/driver-project-search-guarded-native-2026-11-03.json); all own records/branch deleted. Distinct cause group per screen; shared backend root cause not assumed. [Offline derived metadata classification](evidence/driver-project-search-derived-classification-2026-11-03.json) confirms6APPLICATION_DEFECT matches after exact registry update, raw files unchanged. Internal IDs only; no external tickets. Tests remain failing; ERP source not modified.

### CONCRETE-CAR-SORT-001..002 / CONCRETE-DRIVER-SORT-001..002 / CONCRETE-PROJECT-SORT-001..002

Six native cases verify one code header reachesascending while the same complete owncode set remains2,1or4,3,2,1. [Exact code/header evidence](evidence/master-sort-exact-code-guards-native-2026-11-03.json); owned branch deleted. Descending-transition cases stop at required ascendingbaseline, so no separate descending implementation defect claimed. Distinct causegroup per screen; common backend cause unproven. [Offline derived classification](evidence/master-sort-derived-classification-2026-11-03.json) confirms6APPLICATION_DEFECT references; rawfilesunchanged, no newERPexecution. Original first-round expected-set defect separately preserved and corrected; it is not part of these appissue signatures. Internal IDs only, no external tickets.


## HOME-DASHBOARD-SALES-001 — Saved credit invoice missing from Home sales

Owner-confirmed expectation on 2026-11-30: the Home sales card includes a credit invoice immediately on save, without requiring posting (BR-DASH-001). Under the scoped Cloud / Demo Public / NetBased / Periodic / Transaction recipe, a native invoice persisted net345, date2026-11-30 and isPosted:false. Home model and rendered card remained0. The actual MainDashboard/data requests and selected period were 2026-01-01 through2026-12-31, which includes the invoice date. A native full-document refresh fetched the same valid period and still returned/displayed0; the original failure was rethrown, not converted to a pass.

Evidence: run `17f98ffd-b834-4513-bc14-f1caad3c4b4b`, safe period/model/UI projections in Allure attachments `a2e67d11-f0f2-430c-a866-3dd20d76b032-attachment.json` (baseline), `e609bcd9-bd04-4600-b4d2-45b44ade2c3d-attachment.json` (before reload, stored net/date/posting state) and `18cda638-9c74-4956-9b62-7e5d8ccfaf11-attachment.json` (after reload). Both financial selections remain broken on the unchanged345 expectation. Do not claim this is recovered or fixed. Earlier leading-space locator failures were distinct automation errors and were corrected.

The run's original cleanup stopped on a transient HTTP500 deleting one owned store, retaining three records and its branch. Exact guarded recovery `target/cleanup/17e8a99a-8e4c-4bc3-83ed-c36f8db39a05/summary.json` subsequently confirmed dataCleaned:true, branchDeleted:true and zero remaining errors. Keep the original run's cleaned:false outcome and recovery journals; do not rewrite it as a successful run. Application source was not modified. This is scoped evidence, not a claim about all environments or policies.
