"""Join an observed ERP router inventory to documented screen/test mappings.

Exact historical mappings are retained as source references. Literal-route matches
are review candidates only. Neither a registered route nor a selected method is
counted as completed functional coverage.
"""
import argparse
import csv
import hashlib
import json
import re
from collections import Counter
from pathlib import Path

ROOT = Path(__file__).resolve().parents[1]
VERIFIED_ROUTE_CLASSES = {
    "/": ["Invoice.HomeDashboardContentTest"],
    "/restaurant-dashboard": ["SpecialSalesTest.RestaurantDashboardContentTest"],
    "/snaPos-payment-methods": ["CoverageTest.SnaPosConfigurationReadbackTest"],
    "/subscription-data": ["CoverageTest.SubscriptionDataReadbackTest"],
    "/storage-transfer-acceptance": ["StoreTest.TransferAcceptanceCoverageTest"],
    "/mediatorSystem": ["CoverageTest.MediatorSystemCoverageTest", "CoverageTest.MediatorSystemListValuesTest"],
    "/vouchers/closedVoucher": ["GenralAccountantTest.ClosedVoucherPreviewTest"],
    "/analytical-customers-and-suppliers": ["FinancialMovementsTest.AnalyticalCustomerReportSelectionTest"],
    "/analytical-accounts-reports": ["GenralAccountantTest.AnalyticalAccountReportSelectionTest"],
    "/sendInvoiceToZatca": ["CoverageTest.ZatcaSendDraftCoverageTest"],
    "/support-tickets": ["CoverageTest.SupportTicketDraftCoverageTest"],
    "/bulk-invoices": ["SpecialSalesTest.BulkInvoicePreviewContentTest", "SpecialSalesTest.RestaurantBulkInvoicePreviewContentTest"],
    "/branches": ["CoverageTest.BranchSettingsReadbackTest"],
    "/analytical-items-reports": ["Invoice.AnalyticalStockMovementReportContentTest"],
    "/purchase-dashboard": ["Purches.PurchaseDashboardContentTest"],
    "/sales-dashboard": ["Invoice.SalesDashboardContentTest"],
    "/loyalty-points": ["CoverageTest.LoyaltySettingsReadbackTest"],
    "/company": ["CoverageTest.CompanySettingsReadbackTest"],
    "/cars-types": ["CoverageTest.CarTypesCoverageTest", "CoverageTest.CarTypesListValuesTest"],
    "/taxs": ["CoverageTest.TaxTypesCoverageTest", "CoverageTest.TaxTypesListValuesTest"],
}


def read_json(path):
    return json.loads(path.read_text(encoding="utf-8-sig"))


def route_path(value):
    return "/" + value.split("#", 1)[-1].split("?", 1)[0].strip("/")


def source_path(class_name):
    return ROOT / "src/test/java" / (class_name.replace(".", "/") + ".java")


def build(live_path, output):
    live = read_json(live_path)
    catalogue = read_json(ROOT / "src/test/resources/suites/catalog.json")
    source_methods = read_json(ROOT / "target/documentation-source-methods.json")
    methods = {row["class"]: row["methods"] for row in source_methods}
    documented = {}
    with (ROOT / "docs/testing/SCREEN_DEPTH_AUDIT.csv").open(encoding="utf-8-sig") as stream:
        for row in csv.DictReader(stream):
            documented[route_path(row["route"])] = row
    menu = {route_path(link["href"]): link["text"] for link in live["links"] if link["text"]}
    rendered_path = live_path.with_name("rendered-screens.json")
    rendered = {row["requestedRoute"]: row for row in read_json(rendered_path)} if rendered_path.exists() else {}
    scoped_path = live_path.with_name("scoped-rendered-screens.json")
    scoped = {row["requestedRoute"]: row for row in read_json(scoped_path)} if scoped_path.exists() else {}
    retry_path = live_path.with_name("scoped-retry-screens.json")
    if retry_path.exists():
        for row in read_json(retry_path):
            if row.get("screen") and not scoped.get(row["requestedRoute"], {}).get("screen"):
                scoped[row["requestedRoute"]] = row
    forms_path = live_path.with_name("form-rendered-screens.json")
    forms = {row["requestedRoute"]: row for row in read_json(forms_path)} if forms_path.exists() else {}
    remaining_path = live_path.with_name("remaining-rendered-screens.json")
    if remaining_path.exists():
        for row in read_json(remaining_path):
            if row.get("screen") and row.get("profileVerified"):
                scoped[row["requestedRoute"]] = row
    qualification_path = ROOT / "docs/testing/evidence/cloud-demo-qualification-2026-11-27.json"
    qualifications = read_json(qualification_path) if qualification_path.exists() else {}
    registered = {}
    for route in live["routes"]:
        registered.setdefault(route["path"], []).append(route)
    screens = []
    technical = []
    for path, definitions in registered.items():
        if path == "*" or re.search(r"(?i)(login|password|error-404|second-page)", path):
            technical.append(path)
            continue
        if ":" in path or path.endswith("/new"):
            continue
        history = documented.get(path, documented.get(path + "/new", {}))
        mapped = [c.strip() for c in history.get("classes_found", "").split(";") if c.strip() and source_path(c.strip()).exists()]
        mapped = sorted(set(mapped + VERIFIED_ROUTE_CLASSES.get(path, [])))
        selected = sorted({c + "#" + m for c in mapped for m in methods.get(c, [])})
        candidates = []
        for class_name in methods:
            if class_name in mapped:
                continue
            text = source_path(class_name).read_text(encoding="utf-8-sig")
            literal = path.strip("/")
            if literal and ('"' + literal + '"' in text or '"' + path + '"' in text):
                candidates.append(class_name)
        children = sorted(p for p in registered if p.startswith(path.rstrip("/") + "/") and p != path) if path != "/" else []
        own_page = any(r.get("meta", {}).get("pageTitle") for r in definitions)
        navigation_route = path + "/new" if not own_page and path + "/new" in children else path
        observation = rendered.get(path)
        scoped_observation = forms.get(path) or scoped.get(path, {})
        rendered_screen = scoped_observation.get("screen") or (observation.get("screen", {}) if observation else {})
        qualification = qualifications.get(path, {})
        name = rendered_screen.get("metaTitle") or menu.get(path) or history.get("screen")
        if not name:
            name = next((r.get("meta", {}).get("pageTitle") for r in definitions if r.get("meta", {}).get("pageTitle")), path)
        screens.append({
            "route": path, "label": name, "registeredForms": children,
            "navigationRoute": navigation_route,
            "routeKind": "FORM_FAMILY_WITH_EMPTY_PARENT" if navigation_route != path else "DIRECT_ROUTE",
            "routeDisposition": {
                "/point-of-sale-v2": "SOURCE_CONFIRMED_ALIAS",
                "/analytical-reports": "REDIRECT_CONTAINER_REQUIRING_REVIEW",
                "/logs": "USER_CONFIRMED_REMOVED",
            }.get(path, "FUNCTIONAL_SCREEN_CANDIDATE"),
            "observedActivity": scoped_observation.get("observedActivity", live.get("activity")),
            "menuObserved": path in menu,
            "renderObservation": observation,
            "scopedRenderObservation": scoped_observation or None,
            "controlEvidenceScope": rendered_screen.get("controlsScope", "DOCUMENT_INCLUDES_GLOBAL_LAYOUT"),
            "controlContextVerified": scoped_observation.get("profileVerified", False),
            "requiredActivity": "CarShowroom" if path in {"/cars-types", "/taxs", "/car-colors"} else "REQUIRES_ACTIVITY_REVIEW",
            "menuEvidenceLimit": "Collapsed or lazy menu absence does not establish screen unavailability.",
            "observedFunctions": {
                "titles": rendered_screen.get("titles", []),
                "tableHeaders": rendered_screen.get("tableHeaders", []),
                "buttons": sorted({button["text"] for button in rendered_screen.get("buttons", []) if button.get("text")}),
                "inputs": [field for field in rendered_screen.get("inputs", [])
                           if field.get("name") not in {"skin", "layout-type", "is-vertical-menu-collapsed", "is-menu-visible", "navbar-type", "footer-type"}],
            },
            "documentedTestClasses": sorted(mapped),
            "candidateTestClassesRequiringReview": sorted(candidates),
            "selectedMethodFamilies": selected,
            "suitePaths": sorted({entry["path"] for entry in catalogue["entries"] if set(entry.get("methods", [])) & set(selected)}),
            "historicalStatus": history.get("status", "NO_HISTORICAL_MAPPING"),
            "historicalQualification": history.get("qualification", ""),
            "functionalCoverage": qualification.get("status", "REQUIRES_FUNCTIONAL_REVIEW"),
            "qualification": qualification,
            "remainingReview": qualification.get("remaining", "Confirm rendered functions, map their cases and verify live outcomes on the selected activity.")
        })
    baseline = read_json(ROOT / "docs/project/SOURCE_BASELINE.json")
    changed = []
    missing = []
    for entry in baseline["files"]:
        path = ROOT / entry["path"]
        if not path.is_file():
            missing.append(entry["path"])
        elif hashlib.sha256(path.read_bytes()).hexdigest() != entry["sha256"]:
            changed.append(entry["path"])
    result = {
        "observedAt": live["observedAt"], "environment": live["environment"], "tenant": live["tenant"],
        "liveEvidence": live_path.relative_to(ROOT).as_posix(),
        "registeredDefinitions": len(live["routes"]),
        "screenFamilies": len(screens), "technicalRoutes": technical,
        "functionalScreenCandidates": sum(s["routeDisposition"] == "FUNCTIONAL_SCREEN_CANDIDATE" for s in screens),
        "elementScopedObservations": sum(s["controlEvidenceScope"] == "mounted-route-component" for s in screens),
        "orphanRegisteredFormsRequiringReview": sorted(
            path for path in registered if (":" in path or path.endswith("/new"))
            and not any(path in screen["registeredForms"] for screen in screens)),
        "historicalStatusCounts": dict(Counter(s["historicalStatus"] for s in screens)),
        "baselineComparison": {"baseline": baseline["head"], "changedFiles": changed, "missingFiles": missing, "baselineAdvanced": False},
        "completion": "IN_PROGRESS", "screens": screens
    }
    output.parent.mkdir(parents=True, exist_ok=True)
    output.write_text(json.dumps(result, ensure_ascii=False, indent=2) + "\n", encoding="utf-8")
    print(json.dumps({"screenFamilies": len(screens), "registeredDefinitions": len(live["routes"]),
        "withoutDocumentedTestMapping": sum(not s["documentedTestClasses"] for s in screens),
        "renderedObservations": len(rendered)}, ensure_ascii=True))


if __name__ == "__main__":
    parser = argparse.ArgumentParser()
    parser.add_argument("--live", type=Path, required=True)
    parser.add_argument("--output", type=Path, required=True)
    args = parser.parse_args()
    build(args.live.resolve(), args.output.resolve())
