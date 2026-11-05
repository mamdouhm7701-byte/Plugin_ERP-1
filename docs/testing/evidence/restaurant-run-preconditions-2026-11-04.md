# Restaurant rerun preparation — 2026-11-04

Latest local evidence: five outcomes (one passed, two failed, two broken). Both restaurant policy/return methods threw Optional.orElseThrow with no selected branch profile, before evaluating the intended financial behavior. Added a restaurant-policy prerequisite in the existing SpecialSalesScenario fixture lifecycle: required selected Restaurant profile and explicit additional-tax setting are checked before creating class data. No automatic branch inference, business mutation or bypass of profile verification. These setup errors now carry TEST_CONFIGURATION and are classified as test execution defects. Direct failed-case reruns must use the Business runner and intended settings.

The POS credit test read stock immediately after successful invoice capture. Reused existing StockBalanceWait for a bounded exact 999 check; no retry of invoice creation and no relaxed quantity assertion. Live confirmation remains pending; stock remaining unchanged after waiting still fails.

Product save capture serialized errors using String(error), losing structured server details. Preserve structured response data/status in captured save errors. This improves diagnosis and does not claim the price-list save defect is fixed.

No live ERP rerun, no external cleanup, no commit/merge in this preparation. Existing unrelated edits preserved. Verification: target/restaurant-run-preconditions-final.log.
