# Saved sales cost owner correction 2026-12-07

## Free purchase average owner confirmation (2026-12-07)

The owner confirmed that opening100@10 plus a free purchase10@0 leaves110 units/value1000 and average9.090909 at six displayed decimals. A preserved average10/value1100 is incorrect for this scenario. AllowZeroItemPrice must be enabled only for the owned free-purchase attempt and restored. The observed mismatch remains a candidate until the independent native item-card readback is captured; do not relax the numerical assertion. This confirmation is about average costing, not a new LastPrice rule. Displayed cost multiplied back by quantity may contain the documented six-decimal rounding residual; it must not create an extra inventory receipt value.


## Zero quantity and saved manufacturing owner confirmation (2026-12-07)

The owner confirmed that zero-quantity purchase lines may be saved without stock/cost effects. CV2-205 now requires one saved zero-net invoice and unchanged stock10/cost10. CV2-220 permits a zero line alongside2@20: invoice net40, zero-line item stays10@10, and the valid item becomes12 with average11.666667 at six displayed decimals. Negative quantity, negative price and nonnumeric input retain rejection assertions. This supersedes the previous whole-invoice rejection assumption for zero lines only.

The owner confirmed that saved manufacturing keeps its original cost and a changed BOM applies only to new manufacturing. CV2-151 uses raw100@10, manufacture4 consuming2 each (raw92/product4@20/value80), then changes the BOM to3 without changing that history or inventory. New manufacture1 consumes3/raw89 and costs30; product becomes5 at average22/value110. The old financial fields and cost20 remain unchanged after both the master edit and the new manufacturing. LastPrice uses the existing receipt-policy oracle for the new stock; it does not reprice the old document.

Both rules were confirmed during replay and are prepared in source/manual cases; they require their own updated live assertions. Previously recorded failures/skips remain dated evidence and are not retroactively changed to passes.


## Purchase return current cost owner confirmation (2026-12-07)

User confirmation: purchase returns are valued at average cost at the time of return. CV2-140 now checks stock16 and current average20/value320 after purchasing10@10 and10@30 then returning4 against the first source. Source commercial price10 remains unchanged. This confirmation covers average valuation. LastPrice return valuation remains observational pending a separate rule; it is not inferred from average costing. CV2-144 stock effects before indirect receipt remain unresolved. This requirement correction does not label prior observations or the updated case as freshly executed.


The owner confirmed that a saved sales invoice retains its unit cost at save time, even if its source purchase is subsequently edited. For CV2-051: purchase100@10, save sale20 with cost10/COGS200, then edit the purchase to15; the existing sale must remain cost10/COGS200, not15/300. The current inventory checkpoint remains independently tested; this correction does not redefine inventory valuation, posting or sales-return valuation.

CV2-051 automation, the revisioned manual override/case, its generation source and Arabic Allure explanation now use the fixed saved cost. Previous run47698612957 and its original Allure/evidence remain unchanged: actual stored sale cost was0, but the old expected15/COGS300 is superseded by expected10/COGS200. No corrected live execution is claimed. CV2-062 and CV2-192 sell after purchases/edits and retain the applicable cost at their own save time. Historical opening-voucher and manufacturing-chain sale-repricing assumptions require separate downstream review; their old expectations must not be presented as current owner-approved saved-sales behavior.

Local correction only: no commit, push, workflow dispatch, live ERP mutation or recovery.

# Selected branch cost policy — 2026-12-06

The owner added an independent Average cost /Last purchase price choice to the ordinary and Cost run settings. It is applied and verified when the new owned branch is created, remains fixed throughout that run, and is preserved in local/GitHub request serialization, saved history and replay. Studio/legacy launchers and Arabic confirmation/report explanations show the selected policy. Existing callers and old request files default to PricesAverage; historical results are not rewritten.

A Studio run now selects only its chosen cost policy, tax and purchase mode for the purchase lifecycle: one matching invocation, rather than two cost policies. Shared pending and opening providers also honor that policy. Explicit incompatible recipes are Not Applicable before branch-setting mutation; their financial assertions are not weakened. Historical cost-policy-change studies cannot switch an active selected-policy run. Legacy standalone providers with no business.costPolicy retain their former two-policy behavior.

This is local preparation only. The owner prohibited commit/push and new GitHub execution. GitHub run47686220418 used the older published commit28b07990 and ended0 business passes /1 business failure /91 skips, exit2, cleaned=false. Its retained recovery evidence must not be deleted or force-cleaned. The standalone original Allure report is outputs/Mamdouh-QA-Allure-47686220418.html; configuration failures in Allure are separate from business-method counts. Monitoring was deleted after delivery. These local changes cannot alter that run or its report.

Windows offline checks passed:1670 CI contracts,105 Cost contracts,34 Python gate tests and31 Node contracts. Studio TypeScript/Vite build passed; credential and maintainability violations0. No live qualification or Linux result is claimed for this change.

# Independent branch stock-effect selections — 2026-12-06

The owner confirmed two independent run choices: direct/indirect sales and direct/indirect purchases. Both are selected before branch creation, saved in the original run request, sent through local/GitHub launchers and replay, and verified against the persisted new branch. Existing callers without these fields default to direct/direct; old stored results are not rewritten.

- Studio (ordinary and Cost) exposes both choices beside tax/discount/stocktaking and repeats them in the confirmation summary. Legacy launch dialogs expose the same choices. Allure environment identifies both saved choices.
- Direct means the invoice immediately affects inventory; indirect sales/purchases require the appropriate separate stock movement. These modes are independent and remain fixed for the run.
- Cost purchase lifecycle now has two invocations (Average and LastPrice) for the selected purchase mode and selected tax. The sales mode remains independent. This supersedes the former four-invocation mixed-mode lifecycle.
- An existing recipe that explicitly requires a different mode is Not Applicable and reported as Skip with the required setting, before changing branch settings or writing its financial data. Run it separately with its required mode. Such a Skip is not an application failure or coverage pass. Direct-only financial assertions were not converted into indirect expectations without a verified recipe.
- Branch-mode drift is a configuration failure, not permission to change a used branch. No forced checkbox assignment, shared-branch reuse or cleanup bypass was introduced. The running GitHub47686220418 stays on commit28b07990; these changes cannot affect it retroactively.
- No new live qualification is claimed. Windows offline verification passed:1667 CI contracts,104 Cost contracts,34 Python gate tests and31 Node transport tests; Studio TypeScript/Vite build passed; credential/maintainability violations0. Changes remain local by explicit owner request: no commit, push or new GitHub run. Linux and complete indirect-suite behavior remain unverified.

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
