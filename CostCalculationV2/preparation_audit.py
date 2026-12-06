"""Offline completeness/reference audit. Never opens ERP or upgrades live coverage claims."""
import hashlib
import json
import re
from pathlib import Path
from design_details import DETAILS

ROOT = Path(__file__).resolve().parent
PROJECT = ROOT.parent
OFFLINE = {19: "consumedLine", 222: "interruptedCreate", 223: "concurrentPurchases",
           224: "concurrentSales", 225: "editVersusDelete"}


def read(name):
    return json.loads((ROOT / name).read_text(encoding="utf-8-sig"))


def audit():
    manual = read("manual-cases.json")
    source = read("results.json")["baseChecklist"]["cases"]
    canonical = {c["id"]: c for c in source}
    cases = manual["cases"]
    if len(cases) != 248 or len({c["id"] for c in cases}) != 248:
        raise AssertionError("Missing or duplicate source IDs")
    if set(canonical) != {c["id"] for c in cases}:
        raise AssertionError("Manual and canonical checklist differ")
    deferred = set(read("automation-deferrals.json")["caseIds"])
    allowed = set(read("catalog.json")["entries"][0]["methods"])
    plans = []
    unbound = set()
    for case in cases:
        identity = case["id"]
        number = int(identity[-3:])
        if not case["testData"].strip() or not case["expectedResult"].strip():
            raise AssertionError("Missing setup/expectation: " + identity)
        steps = case["steps"]
        if len(steps) < 5 or [s["number"] for s in steps] != list(range(1, len(steps) + 1)):
            raise AssertionError("Incomplete or misnumbered steps: " + identity)
        if any(s["actual"] is not None or not s["action"].strip() or not s["expected"].strip() for s in steps):
            raise AssertionError("Missing step contract or invented manual actual: " + identity)
        methods = case["automationMethods"]
        if methods != canonical[identity].get("suiteMethods", []):
            raise AssertionError("Stale generated method mapping: " + identity)
        for method in methods:
            class_path, method_name = method.replace("#", ".").rsplit(".", 1)
            if "." in class_path:
                relative = Path(*class_path.split(".")).with_suffix(".java")
                candidates = [ROOT / "java" / relative, PROJECT / "src/test/java" / relative]
                files = [p for p in candidates if p.is_file()]
            else:
                files = list((ROOT / "java").rglob(class_path + ".java"))
                files += list((PROJECT / "src/test/java").rglob(class_path + ".java"))
            if len(files) != 1:
                raise AssertionError("Missing/ambiguous source: " + method)
            text = files[0].read_text(encoding="utf-8-sig")
            declared_package = re.search(r"^package\s+([\w.]+)\s*;", text, re.MULTILINE)
            if not declared_package:
                raise AssertionError("Missing declared package: " + method)
            normalized = declared_package.group(1) + "." + files[0].stem + "#" + method_name
            if normalized not in allowed:
                raise AssertionError("Mapped method escaped isolated catalogue: " + normalized)
            if not re.search(r"\bvoid\s+" + re.escape(method_name) + r"\s*\(", text):
                raise AssertionError("Mapped method absent: " + method)
        if case["scopeStatus"] != "IN_SCOPE":
            continue
        if not methods:
            unbound.add(number)
        detailed = DETAILS.get(number)
        if detailed and (len(detailed["steps"]) < 3 or not detailed["gates"]):
            raise AssertionError("Incomplete remaining-case design: " + identity)
        compact = lambda step: tuple(re.sub(r"\s+", "", step[key]) for key in ("action", "expected"))
        if detailed and any(compact(step) not in [compact(s) for s in steps] for step in detailed["steps"]):
            raise AssertionError("Detailed steps were lost by generation: " + identity)
        verifier = OFFLINE.get(number)
        plans.append(dict(id=identity, title=case["title"], nativeMethods=methods,
                          detailedPreparation=bool(detailed),
                          nativeQualificationGates=detailed["gates"] if detailed else case["openQuestions"],
                          offlineVerifier=("CostCalculationV2.CostIntegrityOracle." + verifier) if verifier else None,
                          automationReadiness=case.get("automationReadiness"),
                          remainingFinancialOracle=case.get("remainingFinancialOracle"),
                          nativeBound=bool(methods), deferredByUser=identity in deferred, liveQualifiedByThisAudit=False,
                          fullCasePassClaim=False))
    if not unbound <= set(DETAILS):
        raise AssertionError("Every applicable unbound ID needs detailed preparation")
    if len(plans) != 239:
        raise AssertionError("Applicable scope changed without review")
    target = read("target.json")
    stop = PROJECT / "target/cost-v2-isolated-runtime/stop-after-cleanup.flag"
    if target["integrationAuthorized"] or not stop.is_file():
        raise AssertionError("Preparation-only boundary is not in place")
    report = dict(mode="OFFLINE_PREPARATION_ONLY", serverAccessed=False, integrationAuthorized=False,
                  sourceCases=248, applicableCases=len(plans), nativeMappedCases=239-len(unbound),
                  detailedRemainingCases=len(DETAILS), offlineTraceVerifierCases=len(OFFLINE),
                  deferredNativeUnboundIds=sorted(c["id"] for c in plans if not c["nativeBound"] and c["deferredByUser"]),
                  activeNativeUnboundIds=sorted(c["id"] for c in plans if not c["nativeBound"] and not c["deferredByUser"]),
                  liveExecutionAuthorized=False, allManualActualsRemainNull=True,
                  fullNativeAutomationComplete=False, overallTaskComplete=False,
                  manualSha256=hashlib.sha256((ROOT / "manual-cases.json").read_bytes()).hexdigest(),
                  cases=plans)
    (ROOT / "preparation-readiness.json").write_text(json.dumps(report, ensure_ascii=False, indent=2)+"\n", encoding="utf-8")
    print(json.dumps({key: value for key, value in report.items() if key != "cases"}))
    return report


if __name__ == "__main__":
    audit()
