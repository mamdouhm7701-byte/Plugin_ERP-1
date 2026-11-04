# Portable GitHub report correction — 2026-11-04

The downloaded conventional Allure report depends on separately loaded data and is not a reliable direct file-open artifact. Reused AllureBinaryManger.generateSingleFileReport in the GitHub entry after execution/cleanup. Output: target/github-run/<run>-<attempt>/report-open-directly/index.html, already included in the artifact. Generation failure remains unsuccessful and preserves raw results. Existing cleanup and test failure outcomes remain unchanged.

Generated the standalone HTML from the unchanged results of run 41792390709: outputs/github-41792390709/report-open-directly/index.html (7,487,407 bytes). Focused Maven CI verify passed; see target/github-portable-report-verify.log. No live ERP rerun. Browser rendering has not been independently inspected in this verification.

After downloading the GitHub artifact ZIP, extract it and open report-open-directly/index.html. This file contains its report data; no local shell/server is required.
