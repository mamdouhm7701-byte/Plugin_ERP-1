"""Write a focused, traceable r6 checkpoint without Git or advancing the historical analysis baseline."""
from datetime import datetime, timezone
import hashlib
import json
from pathlib import Path

ROOT = Path(__file__).resolve().parent
PROJECT = ROOT.parent


def read(path):
    return json.loads(path.read_text(encoding="utf-8-sig"))


def write(path, data):
    path.write_text(json.dumps(data, ensure_ascii=False, indent=2) + "\n", encoding="utf-8")


def main():
    results = read(ROOT / "results.json")
    state = results["confirmedRulesContinuationR6"]
    previous_file = ROOT / "source-checkpoint-continuation-20261202.json"
    previous = read(previous_file)
    paths = set(previous["sourceSha256"])
    paths.update(p.relative_to(PROJECT).as_posix() for p in (ROOT / "java").rglob("*.java"))
    paths.update("CostCalculationV2/" + name for name in [
        "confirmed-rules-20261202.json", "manual-rule-overrides-r6.json", "manual_cases.py", "sync_rule_revision.py",
        "checkpoint_r6.py", "CONTINUATION_R6.md", "Start-CostV2-Preparation.ps1", "local-contracts-testng.xml", "target.json", "continuation-policy.json",
        "evidence/execution-exclusions-r6.json", "current_progress.py", "design_details.py",
        "preparation_audit.py", "preparation-readiness.json", "automation-deferrals.json", "test_fault_hook.cjs", "partial-coverage-review.json", "split_suites.py"])
    paths.update(p.relative_to(PROJECT).as_posix() for p in (ROOT / "suites").glob("*-testng.xml"))
    paths.update(["scripts/Prepare-CostStudioRuntime.ps1", "scripts/Start-ERPStudio.ps1",
                  "src/test/java/SuiteSupport/CostStudioRuntime.java", "src/test/java/SuiteSupport/DesktopRunProcess.java",
                  "src/test/java/SuiteSupport/BusinessStabilityChild.java", "src/test/java/SuiteSupport/StudioSelections.java",
                  "src/test/java/SuiteSupport/SuiteOrganization.java", "src/test/java/SuiteSupport/ReactStudioServer.java",
                  "src/test/java/SuiteSupport/XmlSuiteCatalog.java", "src/test/java/SuiteSupport/StudioRunHistory.java",
                  "src/test/java/SuiteSupport/CostV2OpeningSelection.java"])
    paths.update(["src/test/java/SuiteSupport/BusinessBranchPreparation.java",
                  "src/test/java/SuiteSupport/RunCodeFingerprint.java", "src/test/java/Invoice/SalesWorkflow.java",
                  "src/test/java/StoreTest/TransferWorkflow.java",
                  "src/test/java/StoreTest/StoreTestData.java",
                  "src/test/java/StoreTest/CostOwnedReferences.java",
                  "src/test/java/Purches/PurchaseTestData.java",
                  "src/main/java/Plugin_ERP/BranchProfiles/BranchSettingsPage.java",
                  "src/main/java/Plugin_ERP/System_Modules/Login/StoreModel/TransferAcceptancePage.java",
                  "docs/project/BUSINESS_RULES.md"])
    paths.update(['CostCalculationV2/generate_descriptions.py', 'CostCalculationV2/resources/allure-case-descriptions-cost-v2.json', 'src/main/java/Plugin_ERP/Util/RunEvidencePaths.java', 'src/main/java/Plugin_ERP/Util/Allur/ScenarioCaseDescriptions.java', 'src/main/java/Plugin_ERP/Util/Allur/ReportResultMetadata.java', 'src/test/java/TestSupport/FixtureCleanupTiming.java', 'src/test/java/TestSupport/BasicDataFixturesApi.java', 'src/test/java/Purches/PurchaseFixtureApi.java', 'src/test/java/SuiteSupport/GitHubRunProgress.java', 'studio/src/RunMonitor.tsx', 'pom.xml'])
    paths.update(["src/main/java/Plugin_ERP/Util/ApiLoginSession.java", "src/main/java/Plugin_ERP/Util/ApiLoginRequest.java"])
    paths.update(["src/test/java/TestSupport/FixtureCleanup.java", "src/test/java/TestSupport/FixtureRecordDeletion.java"])
    paths.update(["src/test/java/TestSupport/FixtureCleanupTest.java", "src/test/java/TestSupport/FixtureRecordDeletionTest.java"])
    paths.update(["src/test/java/SuiteSupport/CostV2Target.java", "src/test/java/Plugin_ERP/Tests/LoginTest/BaseTest.java"])
    paths.update(["src/test/java/SuiteSupport/BusinessRunListener.java", "src/test/java/SuiteSupport/BusinessBranchCleanup.java", "src/test/java/SuiteSupport/BusinessBranchCleanupTest.java", "src/test/java/SuiteSupport/BusinessSuiteScheduling.java", "src/test/java/SuiteSupport/BusinessSuiteSchedulingTest.java", "src/test/java/SuiteSupport/BusinessStabilityLauncherTest.java"])
    hashes = {name: hashlib.sha256((PROJECT / name).read_bytes()).hexdigest() for name in sorted(paths)
              if (PROJECT / name).is_file()}
    differences = [{"path": name, "oldSha256": previous["sourceSha256"].get(name), "currentSha256": sha}
                   for name, sha in hashes.items() if previous["sourceSha256"].get(name) != sha]
    preserved = []
    relocated = []
    archive_file=PROJECT / "target/recovery-preserved-corrupt-20261205/manifest.json"
    archive=read(archive_file) if archive_file.is_file() else {"files":[]}
    incident = ROOT / "evidence/ordinary-interrupted-null-evidence-20261202"
    for file in [incident / "result.json", incident / "affected-workspace-files.json"]:
        for row in read(file).get("files", []):
            if row["path"].endswith("README.md"):
                continue  # README reconstruction was already documented and archived before this continuation.
            original=PROJECT / row["path"]
            checked=original
            if not original.is_file():
                entries=[entry for entry in archive["files"] if Path(entry["original"]).as_posix()==Path(row["path"]).as_posix()]
                if len(entries)!=1 or entries[0]["sha256"]!=row["sha256"]:
                    raise AssertionError("Missing preserved incident file without exact archive proof: "+row["path"])
                entry=entries[0]
                checked=PROJECT / entry["preservedSibling"]
                backup=PROJECT / entry["backup"]
                if not checked.resolve().is_relative_to(PROJECT.resolve()) or not backup.resolve().is_relative_to(PROJECT.resolve()):
                    raise AssertionError("Preservation archive escaped project")
                if hashlib.sha256(backup.read_bytes()).hexdigest()!=row["sha256"]:
                    raise AssertionError("Preservation backup bytes differ: "+row["path"])
                relocated.append(entry)
            actual = hashlib.sha256(checked.read_bytes()).hexdigest()
            if actual != row["sha256"]:
                raise AssertionError("Preserved incident bytes changed: " + row["path"])
            preserved.append(row["path"])
    manual = read(ROOT / "manual-cases.json")
    assert len(manual["cases"]) == len({c["id"] for c in manual["cases"]}) == 248
    assert all(step["actual"] is None for case in manual["cases"] for step in case["steps"])
    assert state["mappedManualIds"] + state["remainingApplicableUnmappedCount"] + 9 == 248
    current = dict(createdAtUtc=datetime.now(timezone.utc).isoformat(), scope="User-confirmed r6 isolated cost execution at the explicitly configured deployment target",
                   baselineAdvanced=False, lastObservedHead=previous["lastObservedHead"], headReverified=False, gitOperationsUsed=False,
                   sourceSha256=hashes, changedSincePreviousFocusedSnapshot=differences,
                   previousFocusedSnapshot=previous_file.relative_to(PROJECT).as_posix(),
                   previousFocusedSnapshotSha256=hashlib.sha256(previous_file.read_bytes()).hexdigest(),
                   currentState=state, manualRevision=manual["revision"],
                   manualSha256=hashlib.sha256((ROOT / "manual-cases.json").read_bytes()).hexdigest(),
                   preservedIncidentFiles=sorted(set(preserved)), preservedIncidentRelocations=relocated, integrationAuthorized=False,
                   localContractsPassed=95, localContractsLog="target/cost-direct-original-delivery-local-20261205.log",
                   sharedContractsPassed=48, sharedContractsLog="target/cost-direct-original-shared-20261205.log",
                   branchConfigurationContractsPassed=8, branchConfigurationContractsLog="target/cost-r6-branch-config-offline-20261202.log")
    write(ROOT / "source-checkpoint-r6-20261202.json", current)
    sync_path = PROJECT / "docs/project/SYNC_STATE.json"
    sync = read(sync_path)
    sync["costRulesR6FocusedContinuation20261202"] = dict(
        focusedCheckpoint="CostCalculationV2/source-checkpoint-r6-20261202.json", baselineAdvanced=False,
        manualRevision=manual["revision"], executionTarget=state.get("executionTarget"), mappedManualIds=state["mappedManualIds"],
        remainingApplicableUnmappedCount=state["remainingApplicableUnmappedCount"],
        partialFinancialOracleIds=state["partialFinancialOracleIds"], integrationAuthorized=False,
        liveFinancialExecution=state["liveFinancialExecution"], runtimeResults=state["runtimeResults"],
        note="Current focused continuation only; earlier chronological entries remain dated evidence, not current status")
    write(sync_path, sync)
    print(json.dumps(dict(mapped=state["mappedManualIds"], pendingApplicable=state["remainingApplicableUnmappedCount"],
                          changedFiles=len(differences), damagedFilesPreserved=len(set(preserved)), baselineAdvanced=False)))


if __name__ == "__main__":
    main()
