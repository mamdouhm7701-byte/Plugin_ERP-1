"""Refresh documented screen-to-class mapping from the current suite catalogue.

Live qualification, remaining review and historical evidence stay unchanged.
A class mapping is not a live pass.
"""
from __future__ import annotations

import json
from pathlib import Path

ROOT = Path(__file__).resolve().parents[1]
INVENTORY = ROOT / "docs/testing/evidence/cloud-demo-screen-inventory-2026-11-27.json"
CATALOG = ROOT / "src/test/resources/suites/catalog.json"
OUTPUT = ROOT / "docs/testing/evidence/screen-source-map-2026-12-16.json"

# Current source owners verified from catalogue class names and existing pages.
ROUTE_CLASSES = {
    "/point-of-sale": ["SpecialSalesTest.PosDraftTest"],
    "/bulk-invoices": ["SpecialSalesTest.BulkInvoiceRangeTest"],
    "/": ["Invoice.HomeDashboardContentTest"],
    "/invoice": [
        "Invoice.SalesInvoiceCoverageTest",
        "Invoice.SalesCreateSheetTest",
        "Invoice.SalesCreatePricePolicyTest",
        "Invoice.SalesCreateBalanceTest",
        "Invoice.SalesCreateCostReadbackTest",
        "Invoice.SalesCreateCreditLimitTest",
        "Invoice.SalesCreateSourceTest",
        "Invoice.SalesCreateWarehouseTest",
        "Invoice.ConstructionContractContentTest",
        "Invoice.ConstructionContractGuaranteeDiscountTest",
    ],
    "/invoice-list": [
        "Invoice.ConstructionContractContentTest",
    ],
    "/contracts": [
        "Invoice.ConstructionContractTest",
        "Invoice.ConstructionContractConversionTest",
        "Invoice.ConstructionContractLifecycleTest",
        "Invoice.ConstructionContractContentTest",
    ],
    "/sales-dashboard": [
        "Invoice.SalesDashboardContentTest",
        "Invoice.SalesDashboardReturnContentTest",
    ],
    "/purchase-dashboard": [
        "Purches.PurchaseDashboardContentTest",
        "Purches.PurchaseDashboardReturnContentTest",
    ],
    "/storage-transfer-acceptance": [
        "StoreTest.TransferAcceptanceCoverageTest",
        "StoreTest.TransferAcceptanceDecisionTest",
    ],
    "/branches-dashboard": ["Invoice.BranchesDashboardContentTest"],
    "/usersAndAgents-dashboard": ["CoverageTest.UsersAndAgentsDashboardContentTest"],
    "/concrete-dashboard": [
        "Invoice.ConcreteDashboardContentTest",
        "Invoice.ConcreteDashboardQuantityTest",
    ],
    "/concrete-sales-invoice": [
        "Invoice.ConcreteStockJourneyTest",
        "Invoice.ConcreteBlockSystemTest",
    ],
    "/concrete-under-review": [
        "Invoice.UnderReviewCoverageTest",
        "Invoice.ConcreteBlockSystemTest",
    ],
    "/exchange-order": [
        "StoreTest.ExchangeOrderTest",
        "Invoice.ConcreteBlockSystemTest",
    ],
    "/branches": [
        "CoverageTest.BranchSettingsReadbackTest",
        "Invoice.ConcreteBlockSystemTest",
    ],
    "/restaurant-orders": [
        "SpecialSalesTest.KitchenOrdersCoverageTest",
        "SpecialSalesTest.KitchenOrdersBoardTest",
        "SpecialSalesTest.KitchenOrdersBoardIdentityTest",
    ],
    "/cars-types": ["CoverageTest.CarTypesCoverageTest", "CoverageTest.CarTypesListValuesTest"],
    "/taxs": ["CoverageTest.TaxTypesCoverageTest", "CoverageTest.TaxTypesListValuesTest"],
    "/users": [
        "CoverageTest.UsersCoverageTest",
        "CoverageTest.UsersListValuesTest",
        "CoverageTest.PermissionsCoverageTest",
    ],
    "/customers": ["CoverageTest.PermissionsCoverageTest"],
}


def class_exists(name: str) -> bool:
    return (ROOT / "src/test/java" / (name.replace(".", "/") + ".java")).is_file()


def catalogue_methods(catalogue: dict) -> dict[str, list[str]]:
    found: dict[str, list[str]] = {}
    for entry in catalogue.get("entries", []):
        for method in entry.get("methods", []):
            class_name, _, method_name = method.partition("#")
            found.setdefault(class_name, [])
            if method_name and method_name not in found[class_name]:
                found[class_name].append(method_name)
    return found


def main() -> None:
    inventory_date = "2026-12-19"
    inventory = json.loads(INVENTORY.read_text(encoding="utf-8"))
    catalogue = json.loads(CATALOG.read_text(encoding="utf-8"))
    methods = catalogue_methods(catalogue)
    # The approved draft scenarios navigate to underReview/new, not the Concrete screen.
    sales_drafts = {
        entry["method"] for entry in json.loads(
            (ROOT / "docs/sales/automation-v2.json").read_text(encoding="utf-8")
        )["cases"] if entry["method"].startswith("Invoice.UnderReviewCoverageTest#")
    }
    screens = []
    missing_classes = []
    for screen in inventory["screens"]:
        route = screen["route"]
        documented = list(screen.get("documentedTestClasses") or [])
        for extra in ROUTE_CLASSES.get(route, []):
            if extra not in documented:
                documented.append(extra)
        present = [name for name in documented if class_exists(name)]
        absent = [name for name in documented if not class_exists(name)]
        missing_classes.extend(absent)
        selected = []
        for name in present:
            selected.extend(f"{name}#{method}" for method in methods.get(name, []))
        if route == "/concrete-under-review":
            selected = [entry for entry in selected if entry not in sales_drafts]
        changed = screen.get("selectedMethodFamilies") != selected
        screen["documentedTestClasses"] = present
        screen["selectedMethodFamilies"] = selected
        screen["sourceMappingUpdatedAt"] = inventory_date if changed else screen.get("sourceMappingUpdatedAt", inventory_date)
        screen["sourceMappingNote"] = (
            "Current catalogue/source mapping only; live qualification is unchanged."
        )
        if present and screen.get("historicalStatus") == "NO_HISTORICAL_MAPPING":
            screen["historicalStatus"] = "دليل مصدر حالي"
        screens.append(
            {
                "route": route,
                "label": screen.get("label"),
                "documentedTestClasses": present,
                "missingDocumentedClasses": absent,
                "selectedMethodFamilies": len(selected),
                "functionalCoverage": screen.get("functionalCoverage"),
                "qualificationStatus": (screen.get("qualification") or {}).get("status"),
                "remainingReview": screen.get("remainingReview"),
            }
        )
    inventory["sourceMappingUpdatedAt"] = inventory_date
    inventory["sourceMappingScope"] = (
        "Documented classes and catalogue methods refreshed from current source. "
        "Live results, remaining review and blocked endpoints were not rewritten."
    )
    INVENTORY.write_text(json.dumps(inventory, ensure_ascii=False, indent=2) + "\n", encoding="utf-8")
    summary = {
        "updatedAt": inventory_date,
        "head": "9cc0ad07239538086520e1f1885582ecf5f8eb39",
        "catalogueErpMethods": catalogue.get("erpMethods"),
        "screens": len(screens),
        "screensWithDocumentedClasses": sum(1 for row in screens if row["documentedTestClasses"]),
        "missingDocumentedClasses": sorted(set(missing_classes)),
        "openFunctionalCoverage": [
            row["route"]
            for row in screens
            if row["functionalCoverage"]
            in {
                "FUNCTIONAL_COVERAGE_OPEN",
                "BLOCKED_ENDPOINT_IN_CAR_SHOWROOM",
                "REQUIRES_FUNCTIONAL_REVIEW",
            }
        ],
        "screens": screens,
    }
    OUTPUT.write_text(json.dumps(summary, ensure_ascii=False, indent=2) + "\n", encoding="utf-8")
    print(
        f"screens={summary['screens']} mapped={summary['screensWithDocumentedClasses']} "
        f"missing={len(summary['missingDocumentedClasses'])}"
    )


if __name__ == "__main__":
    main()
