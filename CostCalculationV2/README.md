# Isolated Cost V2 workspace

Cost automation remains isolated from general ERP/HR Maven, Studio and CI selection. Integration is prohibited until the user explicitly instructs it. Ordinary Test target: http://test.plugin-erp.com:15055 in preparation mode; no V2 activation/fix qualification is claimed.

Use Start-CostV2-Studio.cmd for isolated Studio. `mvn -Pcost-v2-workspace test` selects offline local-contracts-testng.xml only. Canonical live suite: cost-stock-v2-testng.xml; compatibility adapter ID: suites/features/cost-stock-v2-testng.xml. Java package names preserve existing fixture access; sources live under java/.

Current source catalogue:76 contexts/62 method families,159 of248 checklist IDs mapped; mappings are not completed execution. Manual revisionr5 incorporates user-confirmed purchase discounts do not change inventory cost. Open MANUAL_TEST_CASES.html for searchable RTL review; canonical manual-cases.json retains null manual actuals. All historical evidence and revisions remain separate.

## Current interruption and preservation

A later interrupted run left null-byte content in its result, native-row evidence, two recovery journals, this README, the original execution queue and source-layout manifest. Cause is not established. Original damaged evidence/journals remain untouched; damaged README bytes were copied to evidence/ordinary-interrupted-null-evidence-20261202/ before rebuilding this documentation. Do not replay the affected scenario or clean its branch using inferred ownership. See that incident for hashes and independent branch-create evidence.

The original remaining-execution-queue.json and source-layout-20261202.json remain damaged and preserved. Use remaining-execution-queue-rebuilt-20261202.json for a clearly identified reconstruction from canonical current cases/results. New focused source hashes go to source-checkpoint-continuation-20261202.json; historical layout hashes are not reconstructed or treated as verified. Repository-wide baseline remains a033c5c843bbc8f592fe04cf4bc7ef3768cc9b1a; last observed HEAD6b70fe100c416bf90499616958cef8e3afb51045 was not reverified through Git.

Terminal numerical evidence excludes completed exact scenario/policy selections even when it records a product defect. Unreadable evidence blocks selection pending reconciliation; it is never treated as not executed. No Git, CI, broad recovery or integration action is included. See COST_V2_HANDOFF.md, results.json and the rebuilt queue for current limitations.


Independent continuation:9 new scenarios prepared and50 local contracts passed; no live execution. Covered IDs:CV2-023/109/110/178/181/182/186/212/228. Damaged execution/recovery files are unchanged and affected replay remains held.89 checklist IDs remain unmapped; no overall-completion claim.
