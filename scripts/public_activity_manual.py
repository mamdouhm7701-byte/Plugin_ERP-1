"""Restore reserved Public-scan catalogue rows and map remaining existing automation."""
import json
from pathlib import Path

ROOT = Path(__file__).resolve().parents[1]
OUT = ROOT / "outputs/erp-manual-20261102"
RESTORE = {
    "ERP-1363": "CoverageTest.BranchSettingsReadbackTest#nameFieldMatchesOwnedBranchIdentity",
    "ERP-1364": "CoverageTest.BranchSettingsReadbackTest#reloadDiscardsUnsavedBranchNameAndKeepsPolicies",
    "ERP-1365": "CoverageTest.BranchSettingsReadbackTest#visiblePolicyMatchesRequestedBranchConfiguration",
    "ERP-1386": "CoverageTest.CompanySettingsReadbackTest#eachCompanyFieldMatchesItsSavedValue",
    "ERP-1387": "CoverageTest.CompanySettingsReadbackTest#reloadingUnsavedCompanyNamePreservesStoredIdentity",
    "ERP-1404": "CoverageTest.PermissionsCoverageTest#restrictedUserCannotOpenBranchesDashboardOrReadApi",
    "ERP-1407": "CoverageTest.PermissionsCoverageTest#restrictedUserCannotOpenUsersDashboardOrReadApi",
    "ERP-1412": "CoverageTest.SubscriptionDataReadbackTest#companyAndPlanIdentityMatchLoadedSubscription",
    "ERP-1413": "CoverageTest.SubscriptionDataReadbackTest#displayedSubscriptionDatesMatchCurrentProfile",
    "ERP-1414": "CoverageTest.SubscriptionDataReadbackTest#nativeQuotaCardShowsIndependentRemainingCalculationAndRestoresChart",
    "ERP-1433": "CoverageTest.UsersAndAgentsDashboardContentTest#agentsTypeShowsReceiptsCardAndKeepsInvoiceValue",
    "ERP-1434": "CoverageTest.UsersAndAgentsDashboardContentTest#savedInvoiceAverageMatchesIndependentQuantityAndValue",
    "ERP-1435": "CoverageTest.UsersAndAgentsDashboardContentTest#savedInvoiceIncreasesUserInvoiceQuantityAndValue",
    "ERP-1436": "CoverageTest.UsersAndAgentsDashboardContentTest#yesterdayRangeExcludesTodaysInvoiceThenCurrentYearRestoresIt",
    "ERP-1450": "GenralAccountantTest.ClosedVoucherPreviewTest#closingDateUsesLastDayOfSelectedFiscalYear",
    "ERP-1451": "GenralAccountantTest.ClosedVoucherPreviewTest#closingDraftReversesKnownIncomeBalanceWithoutSaving",
    "ERP-1452": "GenralAccountantTest.ClosedVoucherPreviewTest#reopeningDiscardsUnsavedClosingAmountWithoutChangingLedger",
    "ERP-1457": "Invoice.BranchesDashboardContentTest#currentBranchFilterKeepsOwnedItemSales",
    "ERP-1458": "Invoice.BranchesDashboardContentTest#ownedAgentAppearsWithIndependentSalesNet",
    "ERP-1459": "Invoice.BranchesDashboardContentTest#ownedItemAppearsWithIndependentSalesValue",
    "ERP-1488": "Invoice.HomeDashboardContentTest#creditInvoiceDoesNotInflateUnrelatedHomeFinancialCards",
    "ERP-1489": "Invoice.HomeDashboardContentTest#nativeCreditInvoiceContributesIndependentNetToHomeSalesCard",
    "ERP-1529": "Invoice.SalesDashboardContentTest#savedInvoiceContributesItsIndependentNetToSalesDashboard",
    "ERP-1530": "Invoice.SalesDashboardContentTest#savedInvoiceDoesNotInflateOtherSalesDocumentCards",
    "ERP-1531": "Invoice.SalesDashboardReturnContentTest#savedReturnContributesItsIndependentNetToReturnCard",
    "ERP-1532": "Invoice.SalesDashboardReturnContentTest#savedReturnDoesNotInflateSalesCard",
}
SCREENS = {
    "CoverageTest.BranchSettingsReadbackTest": ("الفروع", "الإعدادات والصلاحيات"),
    "CoverageTest.CompanySettingsReadbackTest": ("إعدادات الشركة", "الإعدادات والصلاحيات"),
    "CoverageTest.PermissionsCoverageTest": ("الصلاحيات", "الإعدادات والصلاحيات"),
    "CoverageTest.SubscriptionDataReadbackTest": ("بيانات الإشتراك", "الإعدادات والصلاحيات"),
    "CoverageTest.UsersAndAgentsDashboardContentTest": (
        "إحصائيات المستخدمين",
        "الإعدادات والصلاحيات",
    ),
    "GenralAccountantTest.ClosedVoucherPreviewTest": ("قيود اليومية", "الحسابات العامة"),
    "Invoice.BranchesDashboardContentTest": ("إحصائيات الفروع", "المبيعات"),
    "Invoice.HomeDashboardContentTest": ("الصفحة الرئيسية", "المبيعات"),
    "Invoice.SalesDashboardContentTest": ("إحصائيات المبيعات", "المبيعات"),
    "Invoice.SalesDashboardReturnContentTest": ("إحصائيات المبيعات", "المبيعات"),
    "Invoice.InvoiceListTestCases": ("استعراض المبيعات", "المبيعات"),
    "Invoice.SalesListCoverageTest": ("استعراض المبيعات", "المبيعات"),
    "FinancialMovementsTest.CustomerReceiptTest": ("سند قبض عميل", "الحركات المالية"),
    "FinancialMovementsTest.SupplierBillOfExchangeTest": ("سند صرف مورد", "الحركات المالية"),
    "Invoice.SalesCreateBalanceTest": ("فاتورة مبيعات", "المبيعات"),
    "Invoice.SalesCreateCostReadbackTest": ("فاتورة مبيعات", "المبيعات"),
    "Invoice.SalesCreateCreditLimitTest": ("فاتورة مبيعات", "المبيعات"),
    "Invoice.SalesCreatePricePolicyTest": ("فاتورة مبيعات", "المبيعات"),
    "Invoice.SalesCreateSheetTest": ("فاتورة مبيعات", "المبيعات"),
    "Invoice.SalesCreateSourceTest": ("فاتورة مبيعات", "المبيعات"),
    "Invoice.SalesCreateWarehouseTest": ("فاتورة مبيعات", "المبيعات"),
    "Invoice.SalesFinalRoundingTest": ("فاتورة مبيعات", "المبيعات"),
    "Invoice.CustomerMonthlySalesContentTest": ("مبيعات العملاء بالشهور", "المبيعات"),
    "Invoice.FinancialStatementReportContentTest": ("تقارير الحسابات", "المبيعات"),
    "Invoice.MainLedgerReportContentTest": ("كشف الأستاذ بالرئيسي", "المبيعات"),
    "Invoice.StockMovementReportContentTest": ("تقارير الأصناف", "المبيعات"),
    "Invoice.SalesReportContentTest": ("تقارير المبيعات", "المبيعات"),
    "StoreTest.TransferAcceptanceCoverageTest": ("التحويل بين المخازن", "المخازن"),
    "StoreTest.TransferAcceptanceDecisionTest": ("التحويل بين المخازن", "المخازن"),
    "SpecialSalesTest.BulkInvoicePreviewContentTest": ("الفواتير المجمعة", "المبيعات"),
}
FOLLOWUP = {
    "ERP-1406": "CoverageTest.PermissionsCoverageTest#restrictedUserCannotOpenCustomersOrReadApi",
    "ERP-1408": "CoverageTest.PermissionsCoverageTest#unauthenticatedCustomersRouteRequiresLogin",
    "ERP-1444": "FinancialMovementsTest.CustomerReceiptTest#reopenedEditedReceiptShowsNewValuesAndSameCode",
    "ERP-1445": "FinancialMovementsTest.CustomerReceiptTest#reopenedReceiptShowsSavedFields",
    "ERP-1446": "FinancialMovementsTest.SupplierBillOfExchangeTest#reopenedEditedPaymentShowsNewValuesAndSameCode",
    "ERP-1447": "FinancialMovementsTest.SupplierBillOfExchangeTest#reopenedPaymentShowsSavedFields",
    "ERP-1485": "Invoice.CustomerMonthlySalesContentTest#invoiceDayIsIncludedAtBothDateBoundaries",
    "ERP-1486": "Invoice.CustomerMonthlySalesContentTest#laterStartDateRemovesPreviouslyVisibleMonthlySale",
    "ERP-1487": "Invoice.FinancialStatementReportContentTest#incomeStatementShowsPostedRevenueLeafWithoutParent",
    "ERP-1490": "Invoice.InvoiceListTestCases#BroadValidInvoiceDateRangeKeepsTheInvoiceListAvailable",
    "ERP-1491": "Invoice.InvoiceListTestCases#BrowseInvoiceListShowsDefaultRows",
    "ERP-1492": "Invoice.InvoiceListTestCases#ChangingAppliedFilterRefreshesResults",
    "ERP-1493": "Invoice.InvoiceListTestCases#CombinedCodeAndDateFilterReturnsOnlyMatchingCode",
    "ERP-1494": "Invoice.InvoiceListTestCases#CombinedInvoiceFiltersAndSortingKeepBothConditions",
    "ERP-1495": "Invoice.InvoiceListTestCases#ConflictingInvoiceFiltersShowNoResults",
    "ERP-1496": "Invoice.InvoiceListTestCases#DateRangeWithoutRecordsShowsNoStaleRows",
    "ERP-1497": "Invoice.InvoiceListTestCases#EmptyFiltersAndRefreshKeepInvoiceListHealthy",
    "ERP-1498": "Invoice.InvoiceListTestCases#ExportInvoiceListToExcel",
    "ERP-1499": "Invoice.InvoiceListTestCases#ExportInvoiceListToPdf",
    "ERP-1500": "Invoice.InvoiceListTestCases#InvalidInvoiceDateRangeDoesNotReturnMisleadingRows",
    "ERP-1501": "Invoice.InvoiceListTestCases#InvoiceDropdownFilterCanSelectAnExistingOption",
    "ERP-1502": "Invoice.InvoiceListTestCases#InvoiceListTableShowsColumnsAndAlignedRows",
    "ERP-1503": "Invoice.InvoiceListTestCases#InvoiceMovementTypeCanBeFilteredAndResetToAll",
    "ERP-1504": "Invoice.InvoiceListTestCases#NotFoundInvoiceTextFiltersShowEmptyState",
    "ERP-1505": "Invoice.InvoiceListTestCases#PartialCodeFilterReturnsOnlyMatchingRows",
    "ERP-1506": "Invoice.InvoiceListTestCases#PaymentStatusAllRestoresUnrestrictedResults",
    "ERP-1507": "Invoice.InvoiceListTestCases#PaymentStatusFilterShowsOnlySelectedStatus",
    "ERP-1508": "Invoice.InvoiceListTestCases#PreviousIsDisabledOnFirstInvoicePage",
    "ERP-1509": "Invoice.InvoiceListTestCases#RefreshAfterApplyingFilterKeepsAConsistentState",
    "ERP-1510": "Invoice.InvoiceListTestCases#ResetInvoiceFiltersReturnsToDefaultResults",
    "ERP-1511": "Invoice.InvoiceListTestCases#SortingByDateColumn",
    "ERP-1512": "Invoice.InvoiceListTestCases#SortingInvoiceCodeAscendingAndDescending",
    "ERP-1513": "Invoice.InvoiceListTestCases#ValidAndSingleDayInvoiceDateRangesAreAccepted",
    "ERP-1514": "Invoice.MainLedgerReportContentTest#detailedMainLedgerShowsOnlyPostedTotals",
    "ERP-1515": "Invoice.MainLedgerReportContentTest#totalMainLedgerShowsOnlyPostedTotals",
    "ERP-1516": "Invoice.SalesCreateBalanceTest#convertedQuantityRespectsPreparedBalancePolicy",
    "ERP-1517": "Invoice.SalesCreateBalanceTest#mixedBaseAndMajorUnitLinesDeductTheirCombinedBaseQuantity",
    "ERP-1518": "Invoice.SalesCreateBalanceTest#repeatedItemLinesCannotTogetherExceedAvailableStock",
    "ERP-1519": "Invoice.SalesCreateCostReadbackTest#savedUnitCostAndNativeLineCostUseThePreSaleWarehouseCost",
    "ERP-1520": "Invoice.SalesCreateCreditLimitTest#collectionRestoresCreditHeadroomForThePreviouslyRejectedSale",
    "ERP-1521": "Invoice.SalesCreateCreditLimitTest#creditBoundaryUsesAdminBranchFlagOrOperatorPermission",
    "ERP-1522": "Invoice.SalesCreatePricePolicyTest#priceRuleMatchesPreparedPolicyAndPermission",
    "ERP-1523": "Invoice.SalesCreateSheetTest#discountedInvoiceReopensWithSavedFinancialValues",
    "ERP-1524": "Invoice.SalesCreateSheetTest#distinctItemsSaveWithExactLinesAndBalances",
    "ERP-1525": "Invoice.SalesCreateSheetTest#nonStockItemSavesWithoutWarehouseBalance",
    "ERP-1526": "Invoice.SalesCreateSheetTest#tenSufficientLinesSaveUnderErrorPolicy",
    "ERP-1527": "Invoice.SalesCreateSourceTest#partialThenFullSourceConsumptionLeavesNoQuantityForAnotherInvoice",
    "ERP-1528": "Invoice.SalesCreateWarehouseTest#selectedWarehouseUsesItsOwnBalanceAndLeavesTheOtherStoreUnchanged",
    "ERP-1533": "Invoice.SalesFinalRoundingTest#savedInvoiceRoundsFinalNetWithoutRoundingEveryInput",
    "ERP-1534": "Invoice.SalesListCoverageTest#cancellingOrderDeletionFromListKeepsTheOrder",
    "ERP-1535": "Invoice.SalesListCoverageTest#clearingNotesRestoresBothOwnedInvoices",
    "ERP-1536": "Invoice.SalesListCoverageTest#confirmingOrderDeletionFromListRemovesOnlyTheOrder",
    "ERP-1537": "Invoice.SalesListCoverageTest#conflictingCodeAndNotesRecoverWhenBothMatch",
    "ERP-1538": "Invoice.SalesListCoverageTest#editActionOpensTheSelectedOwnedOrder",
    "ERP-1539": "Invoice.SalesListCoverageTest#invoiceWithoutAttachmentShowsEmptyFolder",
    "ERP-1540": "Invoice.SalesListCoverageTest#previewOpensTheSelectedOwnedInvoice",
    "ERP-1541": "Invoice.SalesListCoverageTest#printActionShowsTheSelectedOwnedInvoice",
    "ERP-1542": "Invoice.SalesListCoverageTest#returnActionKeepsTheSelectedInvoiceAsSource",
    "ERP-1546": "Invoice.SalesReportContentTest#profitReportRetainsSaleTimeCostAfterCurrentCostChanges",
    "ERP-1550": "Invoice.StockMovementReportContentTest#changingStoreExcludesPreviouslyVisibleSaleWithoutChangingBalances",
    "ERP-1573": "SpecialSalesTest.BulkInvoicePreviewContentTest#emptyRangeClearsPreviousTotalsAndRestoredRangeRecalculates",
    "ERP-1574": "SpecialSalesTest.BulkInvoicePreviewContentTest#exactCodeIncludesOnlySelectedOwnedInvoice",
    "ERP-1575": "SpecialSalesTest.BulkInvoicePreviewContentTest#inclusiveCodeRangeSumsBothOwnedInvoices",
    "ERP-1653": "StoreTest.TransferAcceptanceCoverageTest#clearingCodeRestoresBothOwnedTransfers",
    "ERP-1654": "StoreTest.TransferAcceptanceCoverageTest#codeFilterShowsOnlyOwnedTransferWithCorrectStores",
    "ERP-1655": "StoreTest.TransferAcceptanceCoverageTest#missingCodeRemovesPreviouslyVisibleTransfer",
    "ERP-1656": "StoreTest.TransferAcceptanceCoverageTest#ownedPreviewMatchesSavedIdentityNotesAndStores",
    "ERP-1657": "StoreTest.TransferAcceptanceCoverageTest#sourceStoreFilterShowsOwnedTransfersFromThatStore",
    "ERP-1658": "StoreTest.TransferAcceptanceCoverageTest#unrelatedDestinationStoreFilterHidesOwnedTransfers",
    "ERP-1659": "StoreTest.TransferAcceptanceDecisionTest#acceptingOwnedPendingTransferMovesStockToDestination",
    "ERP-1660": "StoreTest.TransferAcceptanceDecisionTest#pendingStatusFilterShowsOwnedTransferBeforeDecision",
    "ERP-1661": "StoreTest.TransferAcceptanceDecisionTest#rejectingOwnedPendingTransferKeepsOriginalStoreBalances",
}
NEW = {
    "ERP-1809": "Invoice.SalesDashboardContentTest#sortNetKeepsDashboardRowsIntact",
    "ERP-1810": "Invoice.SalesDashboardContentTest#refreshKeepsSingleSalesChartAndValues",
}
MAP = {
    "ERP-1713": (
        "Purches.PurchaseReconciliationTest#dashboardSupplierNet",
        ["purchase-manual-coverage-testng.xml"],
    ),
    "ERP-1714": (
        "Purches.PurchaseReconciliationTest#dashboardConvertedOrder",
        ["purchase-manual-coverage-testng.xml"],
    ),
    "ERP-1716": (
        "Purches.PurchaseReconciliationTest#dashboardAgentAttribution; Purches.PurchaseDashboardCoverageTest#dashboardRegionAttribution",
        ["purchase-manual-coverage-testng.xml", "purchase-new-cases-1219-testng.xml"],
    ),
    "ERP-1717": (
        "Purches.PurchaseReconciliationTest#dashboardSupplierSort; Purches.PurchaseDashboardCoverageTest#dashboardSupplierPageSizeKeepsRows",
        ["purchase-manual-coverage-testng.xml", "purchase-new-cases-1219-testng.xml"],
    ),
    "ERP-1760": (
        "Invoice.ConcreteSalesReviewTest#dashboardDayChangeExcludesThePreviousDay",
        ["concrete-manual-review-testng.xml"],
    ),
    "ERP-1762": (
        "SpecialSalesTest.BulkInvoiceRangeTest#periodShortcutsRestorePreviewTotals",
        [
            "bulk-invoice-preview-content-testng.xml",
            "all-testng.xml",
            "regression-testng.xml",
        ],
    ),
}
SUITES = {
    "CoverageTest.BranchSettingsReadbackTest": [
        "branch-settings-readback-testng.xml",
        "all-testng.xml",
        "regression-testng.xml",
    ],
    "CoverageTest.CompanySettingsReadbackTest": [
        "company-settings-readback-testng.xml",
        "all-testng.xml",
        "regression-testng.xml",
    ],
    "CoverageTest.PermissionsCoverageTest": [
        "permissions-testng.xml",
        "all-testng.xml",
        "regression-testng.xml",
    ],
    "CoverageTest.SubscriptionDataReadbackTest": [
        "subscription-data-readback-testng.xml",
        "all-testng.xml",
        "regression-testng.xml",
    ],
    "CoverageTest.UsersAndAgentsDashboardContentTest": [
        "users-and-agents-dashboard-content-testng.xml",
        "all-testng.xml",
        "regression-testng.xml",
    ],
    "GenralAccountantTest.ClosedVoucherPreviewTest": [
        "closed-voucher-preview-testng.xml",
        "all-testng.xml",
        "regression-testng.xml",
    ],
    "Invoice.BranchesDashboardContentTest": [
        "branches-dashboard-content-testng.xml",
        "all-testng.xml",
        "regression-testng.xml",
    ],
    "Invoice.HomeDashboardContentTest": [
        "home-dashboard-content-testng.xml",
        "all-testng.xml",
        "regression-testng.xml",
    ],
    "Invoice.SalesDashboardContentTest": [
        "sales-dashboard-content-testng.xml",
        "all-testng.xml",
        "regression-testng.xml",
    ],
    "Invoice.SalesDashboardReturnContentTest": [
        "sales-dashboard-return-content-testng.xml",
        "all-testng.xml",
        "regression-testng.xml",
    ],
    "Invoice.InvoiceListTestCases": [
        "sales-list-testng.xml",
        "all-testng.xml",
        "regression-testng.xml",
    ],
    "Invoice.SalesListCoverageTest": [
        "sales-list-testng.xml",
        "all-testng.xml",
        "regression-testng.xml",
    ],
    "FinancialMovementsTest.CustomerReceiptTest": [
        "customer-receipt-testng.xml",
        "all-testng.xml",
        "regression-testng.xml",
    ],
    "FinancialMovementsTest.SupplierBillOfExchangeTest": [
        "supplier-bill-of-exchange-testng.xml",
        "all-testng.xml",
        "regression-testng.xml",
    ],
    "Invoice.SalesCreateBalanceTest": [
        "sales-create-balance-testng.xml",
        "all-testng.xml",
        "regression-testng.xml",
    ],
    "Invoice.SalesCreateCostReadbackTest": [
        "sales-create-cost-readback-testng.xml",
        "all-testng.xml",
        "regression-testng.xml",
    ],
    "Invoice.SalesCreateCreditLimitTest": [
        "sales-create-credit-limit-testng.xml",
        "all-testng.xml",
        "regression-testng.xml",
    ],
    "Invoice.SalesCreatePricePolicyTest": [
        "sales-create-price-policy-testng.xml",
        "all-testng.xml",
        "regression-testng.xml",
    ],
    "Invoice.SalesCreateSheetTest": [
        "sales-create-sheet-testng.xml",
        "all-testng.xml",
        "regression-testng.xml",
    ],
    "Invoice.SalesCreateSourceTest": [
        "sales-create-source-testng.xml",
        "all-testng.xml",
        "regression-testng.xml",
    ],
    "Invoice.SalesCreateWarehouseTest": [
        "sales-create-warehouse-testng.xml",
        "all-testng.xml",
        "regression-testng.xml",
    ],
    "Invoice.SalesFinalRoundingTest": [
        "sales-invoice-testng.xml",
        "all-testng.xml",
        "regression-testng.xml",
    ],
    "Invoice.CustomerMonthlySalesContentTest": [
        "customer-monthly-sales-content-testng.xml",
        "all-testng.xml",
        "regression-testng.xml",
    ],
    "Invoice.FinancialStatementReportContentTest": [
        "financial-statement-report-content-testng.xml",
        "all-testng.xml",
        "regression-testng.xml",
    ],
    "Invoice.MainLedgerReportContentTest": [
        "main-ledger-report-content-testng.xml",
        "all-testng.xml",
        "regression-testng.xml",
    ],
    "Invoice.StockMovementReportContentTest": [
        "stock-movement-report-content-testng.xml",
        "all-testng.xml",
        "regression-testng.xml",
    ],
    "Invoice.SalesReportContentTest": [
        "sales-report-content-testng.xml",
        "all-testng.xml",
        "regression-testng.xml",
    ],
    "StoreTest.TransferAcceptanceCoverageTest": [
        "transfer-acceptance-testng.xml",
        "all-testng.xml",
        "regression-testng.xml",
    ],
    "StoreTest.TransferAcceptanceDecisionTest": [
        "transfer-acceptance-decision-testng.xml",
        "all-testng.xml",
        "regression-testng.xml",
    ],
    "SpecialSalesTest.BulkInvoicePreviewContentTest": [
        "bulk-invoice-preview-content-testng.xml",
        "all-testng.xml",
        "regression-testng.xml",
    ],
}


def descriptions():
    found = {}
    for name in ("master", "transactions", "remaining", "business", "supplement"):
        found.update(
            json.loads(
                (ROOT / f"src/main/resources/allure-case-descriptions-{name}.json").read_text(
                    encoding="utf-8"
                )
            )
        )
    return found


def numbered(steps):
    if isinstance(steps, list):
        return "\n".join(f"{i + 1}. {step}" for i, step in enumerate(steps))
    return steps


def restore_row(case_id, source, narrative):
    cls = source.split("#")[0]
    screen, group = SCREENS[cls]
    steps = numbered(narrative.get("steps", []))
    activity = "العام" if cls.startswith("Invoice.HomeDashboard") else "غير محدد"
    return dict(
        id=case_id,
        screen=screen,
        title=narrative.get("title") or source,
        group=group,
        type="حالة وظيفية",
        priority="غير محددة",
        pre=narrative.get("preconditions") or "فرع تجربة مصرّح به وصلاحية فتح الشاشة.",
        data=narrative.get("data") or "راجع وصف الحالة قبل التنفيذ.",
        steps=steps or "وصف الخطوات غير مكتمل؛ لا تنفذ الحالة اعتمادًا على اسمها فقط.",
        expected=narrative.get("expected") or "تحتاج النتيجة المتوقعة إلى استكمال قبل التنفيذ.",
        cleanup="نظّف بيانات التجربة المملوكة فقط، المستندات قبل مراجعها. احتفظ بالسجلات المقفولة في فرع المراجعة المخصص ولا تحذفها.",
        reason="سجّل رقم الخطوة والقيمة المتوقعة والفعلية وصورة الدليل. صنّف السبب بعد المراجعة: عيب تطبيق، عيب اختبار، مشكلة بيئة، أو حالة لم تنفذ.",
        scope="فحص النشاط العام 2026-12-25",
        status="لم يُنفذ",
        auto="مرتبطة بالأتمتة؛ راجع دليل الجولة المحددة. لا تعني نجاحًا آليًا أو تنفيذًا يدويًا.",
        source=source,
        reference=source,
        suites=SUITES.get(cls, []),
        descriptionStatus="موصوفة",
        section=group,
        activity=activity,
    )


def merge_rows(cases, ids, mapping, reserved):
    texts = descriptions()
    by_id = {c["id"]: c for c in cases}
    owners = {v: k for k, v in ids.items()}
    for case_id, source in mapping.items():
        if reserved and (
            owners.get(case_id, source) != source or ids.get(source, case_id) != case_id
        ):
            raise ValueError("Reserved Public scan case " + case_id)
        if not reserved and case_id in owners and owners[case_id] != source:
            raise ValueError("Occupied Public scan case " + case_id)
        if not reserved and source in ids and ids[source] != case_id:
            raise ValueError("Occupied Public scan source " + source)
        ids[source] = case_id
        if case_id in by_id:
            if by_id[case_id]["source"] != source:
                raise ValueError("Duplicate Public scan case " + case_id)
            continue
        narrative = texts.get(source)
        if not narrative:
            raise ValueError("Missing Public scan description " + source)
        row = restore_row(case_id, source, narrative)
        cases.append(row)
        by_id[case_id] = row


def map_existing(cases):
    by_id = {c["id"]: c for c in cases}
    for case_id, (auto, suites) in MAP.items():
        row = by_id.get(case_id)
        if row is None:
            raise ValueError("Missing mapped Public scan case " + case_id)
        row["auto"] = auto
        row["suites"] = suites


def merge_public_activity(cases, ids):
    merge_rows(cases, ids, RESTORE, True)
    merge_rows(cases, ids, FOLLOWUP, True)
    merge_rows(cases, ids, NEW, False)
    map_existing(cases)
    if len({c["id"] for c in cases}) != len(cases):
        raise ValueError("Duplicate case IDs")


def apply_current_catalog():
    payload = json.loads((OUT / "cases.json").read_text(encoding="utf-8"))
    ids = json.loads((OUT / "case-ids.json").read_text(encoding="utf-8"))
    before = {c["id"] for c in payload["cases"]}
    merge_public_activity(payload["cases"], ids)
    brief = payload.get("coverageBrief") or {}
    if brief.get("modules"):
        counts = {}
        for case in payload["cases"]:
            counts[case["group"]] = counts.get(case["group"], 0) + 1
        for module in brief["modules"]:
            if module["group"] in counts:
                module["count"] = counts[module["group"]]
    payload["generatedDate"] = "2026-12-25"
    payload["automated"] = sum(c.get("auto") != "يدوية فقط" for c in payload["cases"])
    (OUT / "case-ids.json").write_text(
        json.dumps(ids, ensure_ascii=False, indent=2) + "\n", encoding="utf-8"
    )
    (OUT / "cases.json").write_text(
        json.dumps(payload, ensure_ascii=False, indent=2) + "\n", encoding="utf-8"
    )
    added = [c["id"] for c in payload["cases"] if c["id"] not in before]
    print(json.dumps({"cases": len(payload["cases"]), "added": added}, ensure_ascii=False))


if __name__ == "__main__":
    apply_current_catalog()
