# ERP Studio desktop UI — revision 2

Date: 2026-11-05. Scope: the local QA launcher only. The external ERP UI and its accounting rules are unchanged. No Story/review-first workflow was requested.

## Journey and hierarchy

The user chooses local or GitHub, selects a primary suite or searches an individual screen/module, checks environment/business/browser options in grouped cards, reviews the persistent summary and starts explicitly. Local credential overrides are collapsed by default. GitHub connection controls appear first in remote mode; server secrets and pushed-branch behavior are explained where the user makes the choice.

The right navigation rail has only implemented destinations: configuration, monitoring and a short guide. A navy summary card carries the selected scope, environment/tenant, business settings, requested workers and primary action. Four primary suite cards provide short plain-language descriptions; full existing catalogue descriptions remain accessible through the details action. Module search has a visible query field, section filter and explicit no-match message. Changing filters does not silently replace an existing selection.

## Visual implementation

Existing Swing/JDK controls use shared custom styling, white rounded cards on a light neutral surface, a restrained purple action color and a dark navigation/summary surface. Segoe UI uses a consistent hierarchy: 28px page heading, 16–17px card headings, 14px controls and 12–13px secondary copy. Shared `DesktopColumnPanel` tracks viewport width explicitly to prevent RTL scrolling from leaving a large unused side gap. Controls remain scrollable at the minimum supported window size; optional details do not compete with the initial setup.

RTL applies to Arabic navigation, labels, cards and summaries. URL/repository/branch/login identifiers are deliberately LTR. Buttons retain keyboard activation and visible focus feedback. Forms have associated labels; selected suite and destination use border/text state rather than color alone. This is local visual/interaction review, not a formal accessibility certification.

## States and recovery

- Opening or previewing never starts a suite. An existing local workspace lock leaves preparation available and disables a competing local start.
- Missing tenant/connection data keeps the primary action unavailable with a readable explanation. Local values are retained when switching destinations; remote workers have their own 3–6 range.
- Starting captures the current immutable request, switches to monitoring and disables duplicate submission. The selected remote run URL stays accessible during execution.
- Local counters come from the existing progress listener. GitHub shows its actual run status/current job step; remote test counts remain unknown rather than being fabricated.
- Network refresh errors preserve the remote identity and do not announce success. An uncertain dispatch is not automatically resent. Local closure is blocked during cleanup; remote closure leaves the server job running.

## Evidence

`target/desktop-studio-local.png` and `target/desktop-studio-github.png` are actual rendered UI previews populated with synthetic data. The initial render exposed excessive description height and an RTL viewport gap; both were corrected in the shared layout and scope description presentation. Read-only real GitHub connection checks and mock dispatch/status tests are functional evidence separate from these renders. No new local ERP run or GitHub workflow was launched for this redesign.
