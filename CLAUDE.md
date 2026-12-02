## Git policy (overrides global)
You manage git directly in this project. The global "manual git" rule does
NOT apply here. `git push` remains denied at the permission layer; the user
handles pushing.

Workflow:
- Commit after each meaningful change passes its tests. One logical change
  per commit.
- Stage only the files relevant to the change. Use `git add <paths>`, not
  `git add .` or `git add -A`. Do not sweep up unrelated edits.
- Before committing, run `git diff --staged` and verify the diff is exactly
  what you intend. If something unintended is staged, `git restore --staged
  <path>` to unstage.
- Conventional commit messages: feat:, fix:, refactor:, docs:, test:, chore:.
  First line under 72 chars. Body if useful, omitted if not.
- Never commit on red. If a test was passing and now isn't, fix the test or
  the code before committing — do not commit broken state.
- Do not include AI attribution in commit messages.

## What this is
Differential fuzzer for jolt (../jolt, upstream jolt-lang/jolt) against JVM
Clojure 1.12.4. README.md has the design. Findings are triaged into catalog/
and fixed on branches in ../jolt (PRs) or written up as issues.

## Commands
- `bb test` — self-tests; runs both runtimes, so needs the JDK and a jolt binary.
- `bb fuzz :seed N :batches B :size S :out out/run-x`, then `bb reclassify`,
  `bb shrink`, `bb report` with the same `:out`.
- jolt binary: `FUZZ_JOLT`, default ../tmp/jolt-integ4/jolt (built from the
  local integration branch, which carries the fix branches, so the fuzzer finds
  new bugs rather than the ones already fixed).

## State (2026-12-02)
- catalog/ holds 27 PR descriptions (one per `fix/*` branch in ../jolt) and 11
  issues, published 2026-12-02 through the fork `dxnn/jolt`
  (`publish.sh --remote fork`): PRs jolt-lang/jolt#2008–#2034, issues
  #2035–#2045, in catalog order.
- The fix branches are rebased onto upstream main `e8afef70` (09, which
  carries seeds, is merged up to `67e7e169`), deduped against every upstream
  issue and PR. ../jolt `integration/all-fixes-4` is all 27 on
  that main, local only; its corpus passes, and the default binary is built
  from it. The CI gate sweep ran on the earlier `04710bed` base
  (`integration/all-fixes-3`).
- runs a, b, c (about 75,000 forms) are triaged. `scripts/recheck.clj`
  re-runs stored divergences on a new binary to see which a fix removed.

## Constraints
- The sandbox blocks `mktemp -d` (macOS ignores TMPDIR), so jolt gates that call
  it cannot run here; use TMPDIR-based dirs in anything new.
- Documented divergences belong in compare.clj `rules`, each citing its
  known-divergences.edn entry; filed findings in `known`.
