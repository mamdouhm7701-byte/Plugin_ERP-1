# متطلبات اختبار احتساب التكلفة V2

Current r6 authority (2026-12-02): `confirmed-rules-20261202.json` and `manual-rule-overrides-r6.json` supersede contradictory dated expectations below. Ordinary Test is preparation only, no V2 qualification/integration. Financial history follows document creation time, including different document dates; date edits alone do not reorder it. Concrete/cross-branch-transfer exclusions and source-linked deletion rules follow the explicit user clarification. Current source/execution counts and unresolved partial studies are in `results.json` and `CONTINUATION_R6.md`; old counts and open tie-order notes below are historical.

المصدر هو التكليف المرفق بأقسامه الأربعين. المتطلبات التالية مؤكدة بالتكليف، وسلوك التطبيق يحتاج دليل تنفيذ.

## COST-V2-BR-01 — نطاق الإصدار

التحقق من محرك V2 وحده، وإثبات تفعيله قبل حركات التكلفة.

## COST-V2-BR-02 — السياسات

تغطية متوسط التكلفة وآخر سعر وجميع السياسات الضريبية الفعلية والصرف المباشر وغير المباشر والأنشطة المتاحة.

## COST-V2-BR-03 — السجل التاريخي

ظهور كل حركة مؤثرة مرة واحدة، مع تطابق الكمية والتكلفة والتاريخ والصنف والمخزن، والتحقق من التعديل والحذف المتسلسل.

## COST-V2-BR-04 — المشتريات والاستلام

منع ازدواج أثر الفاتورة والاستلام المرتبط بها، ومراجعة الإنشاء والتعديل والحذف والخصومات والضريبة والوحدات.

## COST-V2-BR-05 — البيع والمرتجع

مراجعة تكلفة تاريخ البيع وتكلفة اليوم للمرتجع الحر والمرتبط، والرصيد السالب والقيود على الكميات.

## COST-V2-BR-06 — التصنيع

تكلفة المنتج من كميات وتكلفة مكوناته بتاريخ الحركة، مع التحقق من استهلاك المكونات والتعديل والحذف.

## COST-V2-BR-07 — الجرد

الفائض يؤثر في التكلفة، مع مراجعة العجز والرصيد المطابق والحالة المختلطة ومراحل الاعتماد المتاحة.

## COST-V2-BR-08 — التحويل

حفظ الكمية والقيمة بين المصدر والوجهة، وتحديد لحظة الأثر ومراجعة القبول المكرر والمرفوض والجزئي إن توفر.

## COST-V2-BR-09 — الخرسانة

مراجعة الإنشاء والتعديل وحذف الإذن وروابطه والأرصدة والتكلفة بعد الحذف.

## COST-V2-BR-10 — الأصناف والفروع

حفظ التكلفة والرصيد عند تعديل بيانات وصفية، واستمرار حماية حقول الفرع المقفلة بعد التنقل.

## COST-V2-BR-11 — مطابقة التقارير

مطابقة الحركة والرصيد والتقييم والتكلفة والأرباح والتصنيع والتقارير المالية بفلاتر وتواريخ ووحدات مكافئة.

## COST-V2-BR-12 — التاريخ والحدود

تعديل وحذف حركة وسط سلسلة وإعادة حساب اللاحق، وفحص الوحدات والكسور والصفر والسالب والرفض دون تغيير الأرصدة.

## COST-V2-BR-13 — العزل والأدلة

بيانات مستقلة ببادئة COST_V2_TEST، وأدلة فعلية قبل التنظيف، واستعادة الإعدادات المسموح بتغييرها والتحقق منها.

## COST-V2-BR-14 — الاستوديو

حزمة مستقلة واحدة باسم Cost & Stock V2 داخل الاستوديو الحالي، مع إعادة استخدام التصفية والتجميع ومنع تكرار تنفيذ نفس الحالة والتوليفة بلا داع. أُلغي شرط الأقسام الاثنين والعشرين بالتكليف المصحح.

## COST-V2-BR-15 — التقارير والتدقيق

تقارير عربية بخطوات وأرقام متوقعة وفعلية، وتمييز المصمم والمؤتمت والمنفذ والناجح والفاشل والمتعذر.

## أسئلة تحتاج تحققًا

إشارة تفعيل V2، نطاق إعدادات السياسات، ترتيب حركات اليوم الواحد، دقة التقريب، أثر الاستلام بعد رصيد سالب، وتفسير العكس في البيع السالب. يجري البحث عنها في الوثائق والبيئة، مع استمرار الأعمال المستقلة.


## Supplemental opening requirements — 2026-12-01
COST-V2-OPEN-REQ-01..15 map one-to-one to COST-V2-OPEN-01..15 in results.json and existing reports. Two independent native entry paths are mandatory; neither fixture-created stock nor regular receipt coverage substitutes for opening UI coverage. Apply both cost policies and impactful supported dimensions after qualification; no invented full-cartesian coverage denominator. Six boundary variants (zero/negative quantity, zero cost, duplicate save, precision, linked locks) are attached to both opening creation paths. All before/after source/history/cost/quantity/COGS/valuation/control checks and atomic rejection are mandatory. Unsupported or unresolved expected behavior stays Blocked.


### User clarification — database-only Cost History
Correct stock, item cost and historical transaction values are the approved functional proxy. Database Cost History rows are unavailable for direct inspection; this is a reporting limitation, not an automatic Blocked gate. Never infer direct row integrity checks.


### 2026-12-01 — User confirms Item Master cost lock after transactions
User states Item Master cost modification after subsequent transactions is unsupported. Case04 now expects native prevention/atomic unchanged functional state, not cascading opening-price recalculation. Accepted edits or cost/stock/historical-sale mutation violate this confirmed rule. Scope is Item Master only; Opening Receiving Voucher edit/delete tests remain independently authorized. Canonical manual case updated without deleting original evidence.


### 2026-12-01 — Master opening linked-movement rule and observed controls
Confirmed intended behavior: Item Master cost edit after transactions is unsupported (user answer); case04 requires rejection without mutation. Current target native observation under both PricesAverage and LastPrice: row edit after purchase and after sale returns unableEditingItemAtSelectedStore; store-row removal after sale returns unableDeletingItemAtSelectedStore. Cases03/04/05 captured identical before/after owned stock, purchase lines, sale lines where applicable and control stores, with zero master write attempts. This proves scoped functional atomic rejection, not database-row inspection or all-configuration coverage. Saved sales independently retained initial unitcost10:300 vs400 Average/600 LastPrice after purchase; BUG002. Cases11-15 now have detailed numerical manual steps, remain unexecuted; unverified dates/UOM/cost scope explicitly conditional.


### 2026-12-01 — Item Master opening temporal semantics confirmed
User states master opening represents the tenant-level beginning of item operation and is unaffected by date. Do not assign fiscal-start or creation-date semantics. Case14 explicit backdated insertion applies to the dated receiving voucher; master has no equivalent date mutation. Case15 compares equivalent initialized quantities/costs with equal subsequent transaction dates; missing master opening calendar date is not a blocking unknown.


### 2026-12-01 — Opening boundary rules confirmed
User confirms negative opening quantities are forbidden; zero quantity with entered cost10 must retain unitcost10; manually entered opening cost rounds to the configured branch decimal places. Discover and record the actual branch setting, apply HALF_UP ordinary rounding, do not assume a fixed precision or change existing calculated-average precision expectations.

## 2026-12-06 — User-selected tax policy per Studio run

The user explicitly approved using the tax policy selected in Studio for the current purchases/units run, with other policies tested in separate runs. This supersedes the previous default all-three-tax expansion inside one purchase lifecycle run. Both cost methods and both purchasing modes remain:4 lifecycle invocations per selected tax, with all3 taxes still supported across separate runs. Ordinary owned Cost cases also retain the selected activity, discount and stocktaking. Explicit data-row filters must match the selected tax; historical foreign-policy results are not relabelled passed. Financial assertions, manual case identities, ownership and cleanup remain unchanged.
