# اختلافات البيزنس الموثقة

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
