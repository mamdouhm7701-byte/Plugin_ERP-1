"""Summarize exact current-deployment evidence without turning mappings or cleanup failures into passes."""
import json
from collections import Counter
from pathlib import Path

ROOT = Path(__file__).resolve().parent


def read(path):
    return json.loads(path.read_text(encoding="utf-8-sig"))


def main():
    target = read(ROOT / "target.json")
    rows = []
    for file in sorted((ROOT / "evidence").glob("remaining-*/result.json")):
        try:
            case = read(file)
        except (ValueError, UnicodeError):
            continue  # Old damaged evidence remains outside this current-target summary.
        if case.get("executionTarget") != target:
            continue
        runtime = case.get("isolatedRuntimeRoot")
        if not runtime:
            raise ValueError("Current-deployment case lacks original runtime: " + str(file))
        outcome_file = ROOT / "evidence" / ("isolated-runtime-" + Path(runtime).name) / "result.json"
        if not outcome_file.is_file():
            rows.append(dict(evidence=file.relative_to(ROOT).as_posix(), scenario=case["scenario"],
                             policy=case["costPolicy"], classification="RUNNING_OR_UNCONFIRMED"))
            continue
        outcome = read(outcome_file)
        if outcome["origin"] != target["origin"] or outcome["runtimeRoot"] != runtime:
            raise ValueError("Runtime/case context differs: " + str(file))
        differences = list(case.get("differences", []))
        child_file = file.parent / "transfer-result.json"
        if child_file.is_file():
            child = read(child_file)
            if child.get("executionTarget") != target:
                raise ValueError("Child target differs: " + str(child_file))
            differences += child.get("differences", [])
        steps = case.get("steps", [])
        partial = any(s.get("status") == "Blocked" for s in steps)
        numerical = [s for s in steps if s.get("numericalStatus") in {"Matched", "Mismatch"}]
        if differences or any(s.get("numericalStatus") == "Mismatch" for s in steps):
            classification = "PRESERVED_NUMERICAL_MISMATCH"
        elif outcome["status"] == "SCOPED_CHECKS_PASSED":
            classification = "SCOPED_PASS_CLEANUP_CONFIRMED"
        elif partial:
            classification = "PARTIAL_NATIVE_PATH_BLOCKED"
        elif numerical and outcome.get("cleanupIncomplete"):
            classification = "NUMERICAL_MATCH_CLEANUP_RETAINED"
        else:
            classification = "BLOCKED_OR_INCOMPLETE"
        rows.append(dict(evidence=file.relative_to(ROOT).as_posix(), runtimeEvidence=outcome_file.relative_to(ROOT).as_posix(),
                         scenario=case["scenario"], policy=case["costPolicy"], caseIds=case.get("caseIds", []),
                         classification=classification, numericalDifferences=differences,
                         cleanupIncomplete=outcome.get("cleanupIncomplete"), fullManualCasePassClaim=False))
    state = read(ROOT / "results.json")["confirmedRulesContinuationR6"]
    report = dict(executionTarget=target, sourceMappedIds=state["mappedManualIds"],
                  sourceApplicableIds=state["applicableManualIds"],
                  applicableUnmappedIds=state["remainingApplicableUnmappedIds"],
                  sourceMappingIsNotExecutionCoverage=True,
                  currentDeploymentScenarioPolicyContexts=len(rows),
                  outcomeCounts=dict(Counter(r["classification"] for r in rows)),
                  overallTaskComplete=False, integrationAuthorized=False, entries=rows)
    output = ROOT / "current-deployment-progress.json"
    output.write_text(json.dumps(report, ensure_ascii=False, indent=2) + "\n", encoding="utf-8")
    print(json.dumps(dict(contexts=len(rows), counts=report["outcomeCounts"],
                          applicableUnmapped=len(report["applicableUnmappedIds"]))))


if __name__ == "__main__":
    main()
