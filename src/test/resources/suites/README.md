# Organized suite catalogue

Use **ERP - Business run**, then **Choose screens / modules**, or **ERP - XML review**. The Arabic operator guide is [SUITE_SELECTION_AR.md](../../../../docs/testing/SUITE_SELECTION_AR.md).

- `levels/`: the four main levels; the existing four root level entry points remain compatible.
- `modules/<module>/`: one suite per screen and one deduplicated `all-testng.xml` per module.
- `business/<activity>/`: activity-specific screens; request policy applicability is applied before execution.
- `hr/screens/`: HR-only selections, separate from ERP lifecycle and suites.
- `catalog.json`: generated method identities, labels, policy rules, explicit blocked/maintenance/compatibility exclusions.

The root regression contains all enabled functional ERP method families from compiled source, except documented compatibility entries, maintenance tools and four cleanup-blocked loyalty cases. Applicability omissions are recorded and never counted as passing. Source selection tests fail when a new enabled functional case is missing from regression.

Refresh after adding or moving tests:

```powershell
./scripts/Update-Test-Suites.ps1
```

Run this from the project root. It compiles locally, reflects enabled methods, and regenerates owned XML/catalogue files. It does not run ERP/HR suites or clean application data. Do not hand-edit generated XML: update source, generator grouping/rules, then regenerate.

The public catalogue contains only screens, modules and the four levels. Supporting tax, rounding, list, export and printing families share their screen suite. Multi-screen journeys and infrastructure selections are included in module aggregates and the main levels. Internal compatibility inputs needed by existing launchers and focused planner contracts live under `additional/internal/reviews/`; they are excluded from the public picker. `path-aliases.json` resolves moved file names for internal planning. An old Studio selection that no longer names a public screen or module requires a new public selection.
