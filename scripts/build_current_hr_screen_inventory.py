"""Build an HR screen inventory without treating source mappings as live passes."""
import csv
import json
from pathlib import Path

ROOT = Path(__file__).resolve().parents[1]
EVIDENCE = ROOT / "target/demo-screen-coverage-20261127"
OUTPUT = ROOT / "docs/testing/evidence/cloud-demo-hr-screen-inventory-2026-11-27.json"


def read(path):
    return json.loads(path.read_text(encoding="utf-8-sig"))


def build():
    catalogue = read(ROOT / "src/test/resources/suites/catalog.json")
    entries = {e["path"].split("/")[-1]: e for e in catalogue["entries"]
               if e["path"].startswith("suites/hr/screens/")}
    providers = read(EVIDENCE / "hr-master-provider-map.json")["methodsByRoute"]
    rendered = read(EVIDENCE / "hr-rendered-screens.json")
    with (ROOT / "docs/hr/SCREEN_COVERAGE.csv").open(encoding="utf-8-sig") as stream:
        historical = {r["route"]: r for r in csv.DictReader(stream)}
    direct = {
        "/employees": "employees", "/": "hr-home-navigation",
        "/employees-dashboard": "hr-dashboard",
        "/employeeAdvancePayment": "hr-advance-payment",
        "/benefitsAndDeductions": "hr-adjustment-lifecycle",
        "/vacationRequest": "hr-vacation-request",
    }
    screens = []
    for observation in rendered:
        route = observation["requestedRoute"]
        if route == "/host-access":
            continue
        methods = list(providers.get(route, []))
        suites = []
        if route in direct:
            entry = entries[direct[route] + "-testng.xml"]
            methods.extend(entry["methods"])
            suites.append(entry["path"])
        if route in providers:
            suites.append(entries["hr-master-lifecycle-testng.xml"]["path"])
        if route == "/salary-items":
            entry = entries["hr-salary-item-lifecycle-testng.xml"]
            methods.extend(entry["methods"])
            suites.append(entry["path"])
        related = []
        if route in ("/employeeAdvancePayment", "/benefitsAndDeductions", "/vacationRequest", "/salary"):
            related.append("hr-movement-documents-testng.xml")
        if route in ("/calculateSalary", "/salary"):
            related.append("hr-payroll-cases-testng.xml")
        if route in ("/employees-reports", "/salary"):
            related.append("hr-reports-testng.xml")
        screens.append({
            "route": route, "renderObservation": observation["screen"],
            "sourceMappedMethods": sorted(set(methods)), "sourceMappedSuites": suites,
            "relatedSuitesRequiringPerProviderReview": [entries[n]["path"] for n in related],
            "historicalEvidence": historical.get(route),
            "qualification": "CURRENT_FUNCTIONAL_REQUALIFICATION_OPEN",
            "remaining": "Review controls within the route component, provider-specific mappings, permissions and business boundaries; execute the assessed scope."
        })
    result = {
        "environment": "Cloud", "tenant": "Demo", "workspace": "HR",
        "completion": "IN_PROGRESS", "screenFamilies": len(screens),
        "technicalRoutes": ["/host-access"],
        "evidenceLimits": [
            "Authenticated mounted routes establish access, not functional passes.",
            "Original controls include global layout controls; scope fresh control observations to the route component.",
            "Shared movement, payroll and report suite methods are not blindly assigned to every related screen.",
            "Historical Arabic coverage notes are dated evidence and do not qualify the current source revision."
        ], "screens": screens
    }
    OUTPUT.write_text(json.dumps(result, ensure_ascii=False, indent=2) + "\n", encoding="utf-8")
    print(json.dumps({"screenFamilies": len(screens), "sourceMappedScreens": sum(bool(s["sourceMappedMethods"]) for s in screens)}))


if __name__ == "__main__":
    build()
