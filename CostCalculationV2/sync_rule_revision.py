"""Reconcile r6 source mappings/scope without recreating or rewriting historical execution evidence."""
import json
from pathlib import Path
import xml.etree.ElementTree as ET

ROOT = Path(__file__).resolve().parent
BINDINGS = {
    "CostV2ConfirmedRulesTest.receivingCannotExceedRemainingPurchaseQuantity": [83],
    "CostV2ConfirmedRulesTest.insufficientRawRejectsEntireManufacturing": [111],
    "CostV2ConfirmedRulesTest.sameDatePurchaseOrderUsesCreationSequence": [62, 192],
    "CostV2PurchaseReturnGapsTest.cumulativePurchaseReturnsCannotExceedSourceQuantity": [143],
    "CostV2ConfirmedDeletionTest.followingTransactionsDoNotPreventNativeSaleOrReturnDeletion": [91, 105, 188],
    "CostV2NegativeCasesTest.negativeSaleAndReturnUseTheKnownDayCost": [42, 104],
    "CostV2NegativeCasesTest.manufacturingRejectsAlreadyNegativeRawEvenWhenSalesAllowNegative": [113],
    "CostV2NegativeCasesTest.exchangeAndDamageCannotExceedStockWhenNegativeIsPrevented": [138, 139],
    "CostV2NegativeCasesTest.saleCannotExceedAvailableStockWhenNegativeIsPrevented": [94],
    "CostV2NegativeCasesTest.transferCannotExceedSourceStockWhenNegativeIsPrevented": [127],
    "CostV2NegativeCasesTest.noIncomingHistoryUsesIndependentlyConfiguredDayCost": [93, 103],
    "CostV2LinkedSourceGuardTest.linkedReceivingPreventsDeletingItsIndirectPurchaseInvoice": [85],
    "CostV2GapCasesTest.purchasePriceEditAfterSale": [74],
    "CostV2PendingTransferTest.genuinePendingTransferHasNoEffectUntilWholeDocumentAcceptance": [33, 34, 36, 123, 124, 130],
    "CostV2ManufacturingGapsTest.saleReturnAfterCompleteManufacturedProductDamageUsesKnownDayCost": [232],
    "CostV2NegativeCoverStudyTest.observeNegativeCoverWithoutInventingPositiveTransitionValuation": [59, 86, 183],
    "CostV2ManufacturingGapsTest.deleteManufacturingAfterSaleReversesRawAndOutputOnce": [60, 115],
    "CostV2ReportGapsTest.nativeItemCostAndDetailedMovementsMatchOwnedPurchaseAndSale": [198],
    "CostV2PurchaseExpensesTest.additionalPurchaseExpenseIsAllocatedByLineValue": [81],
    "CostV2DateBehaviorStudyTest.observeFutureSaleEffectWithoutAdoptingItAsAnApprovedRule": [97],
    "CostV2DateBehaviorStudyTest.observeBackdatedReturnValuationWithoutChoosingDocumentDayOrExecutionDay": [102],
    "CostV2DateBehaviorStudyTest.observeLinkedReceiptDateBeforeItsSourceWithoutAssumingAcceptance": [84],
    "CostV2StocktakingChainTest.historicalSourceAndOwnedStocktakingHaveOneAdjustmentEach": [57, 117, 118, 184, 231],
    "CostV2PurchaseUnitsTest.changedMajorUnitFactorPreservesEarlierBaseUnitsAndUsesNewFactorOnce": [150],
    "CostV2MasterHistoryStudyTest.changedBomDefinitionUsesNewConsumptionWithoutInventingHistoricalRecalculation": [151],
    "CostV2PurchaseReturnGapsTest.observeChangedCostAndUnreceivedIndirectPurchaseReturnValuation": [140, 144],
    "CostV2BranchPolicyStudyTest.observeNativeCostPolicyChangeAfterOwnedPurchasesWithoutInventingRepricing": [156],
    "CostV2BranchPolicyStudyTest.observeNativeDirectPurchaseSettingAfterOwnedHistoryWithoutForcingLockedControl": [157],
    "CostV2ManufacturingIntegrationTest.rawHistoricalPriceChangeReconcilesManufacturingTransferReturnAndExactCount": [187],
    "CostV2HistoricalCostReadTest.backdatedSaleAndNativeDateEditsRetainCreationOrderCost": [38,39,90],
    "CostV2BranchIsolationTest.sameOwnedItemKeepsBranchAndWarehouseCostsSeparateAfterSourceEdit": [158,197],
    "CostV2ReceiptTransferChainTest.acceptedTransferAndNativeReceiptDeletionPreserveQuantitiesWithoutInventingOrphanCost": [230],
    "CostV2IndirectSalesTest.indirectSaleChangesStockOnlyWhenItsExactLinkedIssueIsSaved": [96],
    "CostV2TaxPolicyStudyTest.observeNativeTaxPolicyChangeAfterTaxablePurchaseThroughVerifiedTransition": [177],
    "CostV2HistoricalCostReadTest.movingSecondPurchaseAfterSaleRecalculatesHistoricalCost": [7],
    "CostV2ClosedPeriodTest.ownedClosedDayRejectsPurchaseOrRequiresVerifiedCurrentPermissionException": [216],
    "CostV2ManufacturingViewTest.nativeConsumedMaterialViewReconcilesOwnedManufacturingWithoutClaimingUnqualifiedPrint": [200],
    "CostV2RestrictedPurchaseTest.ownedRestrictedPrincipalCannotEditHistoricalPurchaseOrChangeItsStock": [217],
    "CostV2InterruptedPurchaseTest.interruptedNativeCreateReconcilesByOwnedMarkerWithoutResubmission": [222],
}


def read(name):
    return json.loads((ROOT / name).read_text(encoding="utf-8-sig"))


def write(name, value):
    (ROOT / name).write_text(json.dumps(value, ensure_ascii=False, indent=2) + "\n", encoding="utf-8")


def main():
    data = read("results.json")
    override = read("manual-rule-overrides-r6.json")
    cases = data["baseChecklist"]["cases"]
    by_id = {c["id"]: c for c in cases}
    added = []
    for method, numbers in BINDINGS.items():
        for number in numbers:
            case = by_id[f"CV2-{number:03}"]
            if not case.get("suiteMethods"):
                added.append(case["id"])
            methods = case.setdefault("suiteMethods", [])
            if "Purches." + method not in methods:
                methods.append("Purches." + method)
            old = case.pop("preparationDependency20261202", None)
            if old:
                case.setdefault("priorPreparationDependencyBeforeR6", old)
            case["automationReadiness"] = "PREPARED_PENDING_NATIVE_QUALIFICATION_NOT_EXECUTED"
            if ("StudyTest" in method and number != 102) or "deleteManufacturingAfterSale" in method or number in {57,117,118,140,144,188,200,230}:
                case["automationReadiness"] = "PARTIAL_BEHAVIOR_STUDY_VALUATION_ORACLE_UNCONFIRMED"
                case["remainingFinancialOracle"] = "Independent intended-rule reconciliation remains required; observed valuation/date behavior and quantity coverage do not establish full financial correctness"
            if old_block := case.pop("existingBlockedAutomation", None):
                case.setdefault("priorExistingBlockedAutomationBeforeR6", old_block)
    reviewed=by_id["CV2-102"]
    if old_oracle := reviewed.pop("remainingFinancialOracle", None):
        reviewed.setdefault("priorPartialOracleBeforeCreationOrderReview20261203", old_oracle)
    reviewed["automationReadiness"]="PREPARED_COMPLETE_FINANCIAL_ASSERTIONS_PENDING_NATIVE_RUN"
    deferrals=read("automation-deferrals.json")
    for case in cases:
        if case["id"] in deferrals["caseIds"]:
            case["automationDeferredByUser"]={"source":"automation-deferrals.json","meaning":deferrals["meaning"]}
            case["automationReadiness"]="AUTOMATION_DEFERRED_BY_USER"
        case["scopeStatus"] = (
            "TEMPORARILY_EXCLUDED_BY_USER" if case["id"] in override["temporarilyExcluded"] else
            "NOT_SUPPORTED_CROSS_BRANCH_TRANSFER" if case["id"] in override["unsupported"] else "IN_SCOPE")
        if case["id"] in override["cases"]:
            case["currentRuleRevision"] = override["revision"]
            if dependency := case.get("preparationDependency20261202"):
                case.setdefault("priorPreparationDependencyBeforeR6", dict(dependency))
                dependency["confirmedRuleSource"] = override["rulesSource"]
                dependency["businessClarificationStatus"] = "User answered relevant rules; remaining native/valuation contract requires review, not a repeated user questionnaire"
        dependency=case.get("preparationDependency20261202")
        if dependency and not case.get("suiteMethods"):
            updates={
                "CV2-121": ("screen-contract-discovery-f4eb19ea-2ba9-4dd1-9eea-651d8a31dfa2", "Close is qualified; no supported closed-count date editor or adjustment re-dating operation has been established. Preserve audit history."),
                "CV2-122": ("screen-contract-discovery-f4eb19ea-2ba9-4dd1-9eea-651d8a31dfa2", "User cancellation equals deletion; this does not prove reopening support. Published inventory list methods expose Close, not a qualified Reopen operation."),
                "CV2-223": ("confirmed-rules-20261202.json", "Creation-time ordering is user-confirmed. Remaining blocker is coordinated owned concurrent sessions and proof of persisted creation order, not another ordering question."),
                "CV2-230": ("remaining-confirmed-pending-observe-250f80a5-2bd2-44ef-929e-4a99424237e0", "Genuine Pending is qualified using authenticated test principal; receipt/transfer/delete chain prepared with unresolved sole-source-deletion valuation explicitly partial."),
                "CV2-216": ("screen-contract-discovery-61d09a4b-876d-41c5-bc75-b436e163e057", "Native isAllowedPeriod checks enableClosedPeriod, branch date bounds and skipClosedPeriod permission. A dedicated owned closed-period context and matching principal are required; no shared period changes."),
            }
            if case["id"] in updates:
                evidence,detail=updates[case["id"]]
                dependency["currentNativeContractEvidenceR6"]=evidence
                dependency["currentRemainingDependencyR6"]=detail
            if case["id"] in {"CV2-019","CV2-114"}:
                dependency["currentNativeContractEvidenceR6"]="screen-contract-discovery-48a11bfd-ee9a-48d6-b7e0-ed0861b9357c"
                dependency["currentRemainingDependencyR6"]="Published ManufacturingExchangeOrders consumed-material view is distinct from output/BOM. Current render exposes Print but no native Save action or waste field. Template-only view/0 does not qualify editing a real owned consumed line or waste allocation."
            if case["id"] in {"CV2-161","CV2-166","CV2-171"}:
                dependency["currentNativeContractEvidenceR6"]="screen-contract-discovery-6288809f-2b1f-4c86-b972-207d36584da7"
                dependency["currentRemainingDependencyR6"]="Published purchase item columns contain quantity/price/discount/cost, not an editable tax-rate field. An owned historical invoice rate editor or dedicated tax context remains required; never change shared company15% rates or relabel item-master exemption as invoice-rate editing."
            if case["id"] in {"CV2-214","CV2-215"}:
                dependency["currentNativeContractEvidenceR6"]="screen-contract-discovery-291ab83f-d47d-4e6f-abb1-16840e54bf75"
                dependency["currentRemainingDependencyR6"]="Native initStore.isActive is an item/store association, not a verified global item or warehouse activation contract. No invented global API flag or silent scope substitution."
            if case["id"] in {"CV2-019","CV2-114","CV2-121","CV2-122","CV2-161","CV2-166","CV2-171","CV2-214","CV2-215"}:
                dependency["currentDeploymentReadOnlyEvidence20261203"]="screen-contract-discovery-3fa8b899-42a3-445c-9960-6833eff2b5bc"
                dependency["currentDeploymentReadOnlyMeaning"]="Fresh2346 template review, no record qualification or write: consumed view has no qualified Save/waste editor; inventory exposes Close, not qualified Reopen; warehouse/item lack a global activation contract; purchase exposes no qualified historical invoice tax-rate editor. Inherited methods/field absence do not prove backend impossibility. Original intended outcomes remain unchanged."
            if case["id"]=="CV2-223":
                case.setdefault("priorPreparationDependencyBeforeR6",dict(dependency))
                dependency["reason"]="ترتيب التكلفة بوقت إنشاء المستند مؤكد من المستخدم؛ المتبقي تجهيز جلستي اختبار مملوكتين ومنسقتين مع قراءة ترتيب الإنشاء المحفوظ، دون كتابات مستقلة متنافسة."
                dependency["requiredToProceed"]="عقد تنسيق تزامن محدود داخل مشغل واحد ونطاق تنفيذ مؤهل؛ لا يلزم إعادة سؤال المستخدم عن قاعدة ترتيب المستندات."
    xml = ET.parse(ROOT / "cost-stock-v2-testng.xml").getroot()
    methods = sorted({c.attrib["name"] + "#" + m.attrib["name"]
                      for c in xml.findall(".//class") for m in c.findall("methods/include")})
    contexts = len(xml.findall("test"))
    mapped = sum(bool(c.get("suiteMethods")) for c in cases)
    pending = [c for c in cases if not c.get("suiteMethods") and c["scopeStatus"] == "IN_SCOPE"]
    data["baseChecklist"]["counts"]["withIdentifiedSuiteMethod"] = mapped
    transfer=data["transferAcceptanceRule"]
    transfer.setdefault("priorPendingTimingBeforeR6",transfer.get("pendingTiming"))
    transfer["pendingTiming"]="User r6: no stock/cost effect before quantity acceptance; cancellation equals deletion"
    gap = data["ordinaryAutomationGaps20261202"]
    gap.update(canonicalContexts=contexts, canonicalMethodFamilies=len(methods), mappedBaseIds=mapped,
               taskComplete=False, status="CONFIRMED_R6_PREPARATION_CONTINUES_NO_INTEGRATION")
    ids = sorted(f"CV2-{n:03}" for numbers in BINDINGS.values() for n in numbers)
    gap["newManualIds"] = sorted(set(gap["newManualIds"]) | set(ids))
    gap["newManualCount"] = len(gap["newManualIds"])
    gap["newMethods"] = len(methods) - 16
    runtime_results=[]
    for file in sorted((ROOT / "evidence").glob("isolated-runtime-*/result.json")):
        result=json.loads(file.read_text(encoding="utf-8"))
        runtime_results.append(dict(evidence=file.relative_to(ROOT).as_posix(), **result))
    partial_ids=[c["id"] for c in cases if c.get("remainingFinancialOracle")]
    checkpoint = dict(revision=override["revision"], rulesSource=override["rulesSource"], executionTarget=read("target.json"),
                      newlyPreparedIds=ids, newlyPreparedCount=len(ids), contexts=contexts,
                      methodFamilies=len(methods), mappedManualIds=mapped,
                      applicableManualIds=248-len(override["temporarilyExcluded"])-len(override["unsupported"]),
                      temporarilyExcluded=override["temporarilyExcluded"], unsupported=override["unsupported"],
                      remainingApplicableUnmappedIds=[c["id"] for c in pending],
                      remainingApplicableUnmappedCount=len(pending), liveFinancialExecution=bool(runtime_results),
                      partialFinancialOracleIds=partial_ids, sourceMappingsAreNotFullManualCaseCoverage=True,
                      runtimeResults=runtime_results,
                      affectedRecovery="Ignored/outside current work; original evidence and replay hold preserved",
                      integrationAuthorized=False, overallTaskComplete=False)
    data["confirmedRulesContinuationR6"] = checkpoint
    scenario_prefixes=("negative-day-cost-", "negative-cover-study-", "confirmed-", "prevent-negative-", "no-history-day-cost-",
                       "manufacturing-negative-raw", "indirect-source-delete-guard", "exhausted-manufactured-return",
                       "manufacturing-delete-after-sale", "item-card-movement-reconciliation", "purchase-expenses-by-value")
    scenario_prefixes += ("future-sale-behavior", "backdated-return-behavior", "linked-receipt-before-source")
    scenario_prefixes += ("count-chain-",)
    scenario_prefixes += ("unit-factor-history", "bom-definition-history")
    scenario_prefixes += ("purchase-return-study-",)
    scenario_prefixes += ("branch-cost-policy-history",)
    scenario_prefixes += ("manufacturing-full-history-chain",)
    scenario_prefixes += ("branch-direct-purchase-history", "creation-order-sale-dates", "two-branch-owned-cost-isolation",
                          "receipt-transfer-source-deletion", "indirect-sale-linked-issue", "owned-tax-policy-history", "owned-closed-period-purchase",
                          "manufacturing-consumed-view")
    current_executions=[]
    for file in sorted((ROOT / "evidence").glob("remaining-*/result.json")):
        if not any(file.parent.name.startswith("remaining-"+prefix) for prefix in scenario_prefixes):continue
        result=json.loads(file.read_text(encoding="utf-8"))
        steps=result.get("steps",[])
        current_executions.append(dict(scenario=result.get("scenario"), caseIds=result.get("caseIds",[]),
                    costPolicy=result.get("costPolicy"), status=result.get("status","In progress; no completed outcome"),
                    cleanup=result.get("cleanup","Unconfirmed"), branchCleanup=result.get("branchCleanup","Unconfirmed"),
                    numericalPhases=sum(s.get("numericalStatus") in {"Matched","Mismatch"} for s in steps),
                    numericalMismatches=sum(s.get("numericalStatus")=="Mismatch" for s in steps),
                    nativeBlocked=sum(s.get("status")=="Blocked" for s in steps),
                    evidence=file.relative_to(ROOT).as_posix(), isolatedRuntimeRoot=result.get("isolatedRuntimeRoot")))
    checkpoint["executions"]=current_executions
    previous=[e for e in gap.get("executions",[]) if e.get("evidence") not in {e["evidence"] for e in current_executions}]
    gap["executions"]=previous+current_executions
    data["confirmedRulesContinuationR6"]=checkpoint
    write("results.json", data)
    catalog = read("catalog.json")
    catalog["entries"][0].update(count=len(methods), methods=methods)
    write("catalog.json", catalog)
    from split_suites import build as split_cost_suites
    split_cost_suites()
    queue = read("remaining-execution-queue-rebuilt-20261202.json")
    queue["ordinaryAutomation"] = gap
    queue["confirmedRulesContinuationR6"] = checkpoint
    queue["currentApplicablePreparationBacklog"] = pending
    queue["ordinaryAutomationBacklog"] = dict(unmappedIds=[c["id"] for c in cases if not c.get("suiteMethods")],
                                              items=[c for c in cases if not c.get("suiteMethods")],
                                              allReviewed=True, noPlaceholderTests=True,
                                              meaning="Current r6 source backlog, including explicitly excluded/non-applicable IDs; historical remaining89 review retained separately")
    queue["activeRun"]["scopeNoteR6"] = "Historical interrupted run only. This field does not report current isolated preparation workers; per-runtime outcome is authoritative after completion."
    write("remaining-execution-queue-rebuilt-20261202.json", queue)
    print(json.dumps(dict(addedMappings=added, mapped=mapped, contexts=contexts,
                          methodFamilies=len(methods), pendingApplicable=len(pending))))


if __name__ == "__main__":
    main()
