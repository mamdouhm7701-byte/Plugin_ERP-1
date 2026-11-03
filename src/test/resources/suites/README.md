# Organized suite catalogue

Use **ERP - Business run**, then **Choose screens / modules**, or **ERP - XML review**. The Arabic operator guide is [SUITE_SELECTION_AR.md](../../../../docs/testing/SUITE_SELECTION_AR.md).

- `levels/`: the four main levels; existing root entry paths remain compatible.
- `modules/<module>/`: complete currently implemented screen selections and a deduplicated `all-testng.xml`.
- `business/<activity>/`: activity-specific screens; request policy applicability is applied before execution.
- `hr/screens/`: HR-only selections, separate from ERP lifecycle and suites.
- `catalog.json`: generated method identities, labels, policy rules, explicit blocked/maintenance/compatibility exclusions.

The root regression contains all enabled functional ERP method families from compiled source, except documented compatibility entries, maintenance tools and four cleanup-blocked loyalty cases. Applicability omissions are recorded and never counted as passing. Source selection tests fail when a new enabled functional case is missing from regression.

Refresh after adding or moving tests:

```powershell
./scripts/Update-Test-Suites.ps1
```

Run this from the project root. It compiles locally, reflects enabled methods, and regenerates owned XML/catalogue files. It does not run ERP/HR suites or clean application data. Do not hand-edit generated XML: update source, generator grouping/rules, then regenerate. Existing root/review XML paths remain as compatibility inputs and are hidden from the daily picker unless advanced mode is enabled.
