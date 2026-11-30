# Cost V2 local execution notes

The isolated source is compiled against the project's resolved Java dependency classpath. Live credentials are read from ERP_TEST_USER and ERP_TEST_PASS in memory. Login uses native controls and does not call credential-reporting hooks.

CostV2PurchaseSmoke is callable through its TestNG method or its command-line entry point. The initial TestNG XML selects exactly that method, with sequential execution. It is an early smoke runner, not completion of the requested 22 Studio subdivisions.

Set costv2.evidence to a new attempt directory before each run. Set costv2.zero.initial.cost for the zero-initial-cost parameter. Set costv2.refresh.before.sale only for the documented diagnostic variant. All assertions remain unchanged for that variant.

Explicit purchase recovery uses the same runner with arguments recover and the exact journal suffix. It resumes only COST_V2_TEST- records under the original origin/branch guard. Inspect recovery result.json and the retained journal. Never infer successful cleanup from process exit status alone for old runner revisions.

Retained journals 729cf193-d44, a43f719e-45d and 5dd35695-ed5 contain owned records rejected by normal deletion. Preserve them. The latest diagnostic run is tracked in COST_V2_HANDOFF.md. No ledger correction or production application change is authorized by this work.
