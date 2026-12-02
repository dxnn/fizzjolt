# Catalog

Divergences between jolt (main `04710bed`) and JVM Clojure 1.12.4 (JDK 27),
found by about 3,000 hand probes and about 75,000 fuzzed forms (`out/run-a`,
`run-b`, `run-c`), triaged, and either fixed on a branch in `../jolt` or
written up as an issue. Every finding has at least one corpus row whose
`:expected` comes from the JVM and which is red on jolt main: in the branch for
a PR, in the body for an issue.

`prs/*.md` and `issues/*.md` are what `scripts/publish.sh` sends: a header
(`branch:` and `title:` for a PR, `title:` for an issue), a blank line, then the
body.

Published on 2026-12-02 from the fork `dxnn/jolt`, in catalog order: PR NN is
jolt-lang/jolt#(2007+NN), so #2008–#2034, and issue NN is #(2034+NN), so
#2035–#2045.

Checked on 2026-12-02 against every issue (370) and PR (1637) on
jolt-lang/jolt, open and closed: none covers a catalog item. Texts that build
on earlier work cite it: PR 14 cites #940, PR 20 #1839 and #1894, issue 02
#193 and #343, issue 10 #1839.

## Pull requests

Each branch is one or more commits off main `e8afef70`, with corpus rows and a
CHANGELOG entry. They were found and written on `04710bed` and rebased onto
`e8afef70` on 2026-12-02. Each branch's code, corpus rows and CHANGELOG
entries are unchanged by the rebase (09's seeds were re-minted at each of its
commits); the entries now sit below the two that upstream added. `make corpus`
passes on every branch, and on all 27 applied together (local branch
`integration/all-fixes-4`, which also passes `make numeric`, `unit` and
`mathfl`). Run on `e8afef70` without the fixes, all 56 corpus cases the
branches add fail (41 wrong values, 15 crashes), and nothing else changes.

09 is the one branch that carries seeds, so every upstream merge that re-mints
them conflicts with it, and GitHub runs no workflows on a PR that conflicts
(#1997 and #2003 had re-minted them before the PRs went up). It was rebased
onto `a1341761`, then merged up to `67e7e169` with a fresh remint (`f49db62a`),
as upstream updates its own branches. Its code and rows are unchanged, and
`make corpus` passes. The next re-mint on main will conflict with it again,
and the merge will need another remint then.

| # | Branch | Fixes |
|---|--------|-------|
| 01 | fix/cat-mapcat-reduced | `cat` and the `mapcat` transducer ignore `reduced` |
| 02 | fix/format-s-collections | `format "%s"` drops the quotes inside a collection |
| 03 | fix/bit-index-mask | `bit-set` and kin do not mask the index mod 64 |
| 04 | fix/bigdec-preferred-scale | BigDecimal `/`, `quot`, `rem` scale; `-`, negate, `mod`, `quot` under `with-precision`; precision 0 (3 commits) |
| 05 | fix/sort-keeps-meta | `sort` drops the collection's metadata |
| 06 | fix/sorted-map-ns-maps | sorted maps ignore `*print-namespace-maps*`; `str` of a sorted coll is not readable (2 commits) |
| 07 | fix/inst-hash | Date `hash` and `.hashCode` |
| 08 | fix/regex-refuse-G | `\G` silently matches the letter G (now refused) |
| 09 | fix/core-overlay-parity | `reductions`, `update-vals` meta, char tables, `abs`, `dotimes`, `take-last` (6 commits, re-minted) |
| 10 | fix/bigint-of-bigdec | `bigint` of a BigDecimal throws |
| 11 | fix/bigdec-hash | BigDecimal hash past scale 0 and of zero |
| 12 | fix/str-join-collections | `clojure.string/join` drops quotes inside a collection |
| 13 | fix/double-tostring | `.toString` of a non-finite double; `Double/toString` of a Float (2 commits) |
| 14 | fix/split-trailing-empty | `split` loses the trailing empty part after a zero-width match |
| 15 | fix/print-level-lazy-seq | a lazy seq past `*print-level*` is forced |
| 16 | fix/rest-empty-list-meta | `rest` of an empty list drops its metadata |
| 17 | fix/reduce-kv-object-fallback | `reduce-kv` throws on a seq of entries, `()`, `(update-vals () f)` |
| 18 | fix/regroups-no-match | `re-groups` with no match is an ex-info, not IllegalStateException |
| 19 | fix/format-float-flags | `#` at precision 0; upper-case conversions, `%C`, nil (2 commits) |
| 20 | fix/math-special-cases | value-position `pow` special cases; `log1p` of -0.0 |
| 21 | fix/nth-negative-and-queue | `nth` with a negative index and a default; `nth` of a queue |
| 22 | fix/nan-long-coercion | NaN and infinities leak Chez's `exact:` error from long casts (2 commits) |
| 23 | fix/object-array-print | an array's `#object` class name is always quoted |
| 24 | fix/partition-zero | `(partition 0 …)` yields nils |
| 25 | fix/record-equals-map | `.equals` of a record and a map |
| 26 | fix/format-bigdec-zero | `%e` and `%g` of a BigDecimal zero ignore its scale |
| 27 | fix/split-limit-int-cast | a split limit past the int range leaks Chez's `fx-:` error |

Merging: every branch adds its CHANGELOG entry at the top of Unreleased /
Fixed, so the branches conflict there with each other (keep both sides), and
several add corpus rows beside each other (same). Branch 09 regenerates the
seed files, so rebase it last and run `make remint` after rebasing. One code
conflict: 19 and 26 both edit the end of `fmt-general` in
`natives-format.ss`; keep 26's zero test and 19's `#f` arguments. The other
shared files (`bigdec.ss` for 04, 10, 11; `seq.ss` for 04, 16, 17, 22) merge
without conflict.

On the `04710bed` base, every CI gate was run one by one on main and on the 27
applied together (`integration/all-fixes-3`): 163
pass on both, and the same 51 fail on both: 49 hit the sandbox (`mktemp -d`,
writes outside the tree), `lazyretain` needs GNU `timeout`, and
`scifunctional` needs the network to fetch from Clojars. The Gambit gates are
among the 49, so Gambit is unchecked. No gate that can run here regressed.
The sweep was not repeated after the rebase. The remaining check is upstream
CI on each PR, which builds Gambit 4.9.8 and runs every gate.

## Issues

| # | File | Divergence | Why not a PR |
|---|------|-----------|--------------|
| 01 | macroexpand-dot-forms | `macroexpand` leaves `.foo`, `.-f`, `Foo.` sugar | where desugaring belongs is a design call |
| 02 | cl-format-directives | no `~P`, `~E`, `~G`, English `~R` | a port of ~250 lines into seeded pprint |
| 03 | param-tags-metadata | `^[...]` reads as `:tag` | reader plus every compiler consumer |
| 04 | validator-exception-wrapping | a checked exception from a validator is not wrapped | needs the checked/unchecked class model |
| 05 | missing-host-members | `getData`, `getBasis`, `getQuery`, `formatted`, `Arrays/…`, `divideToIntegralValue`, … | long tail of shims |
| 06 | exact-zero-plus-double-zero | `(- 0 0.0)` is `-0.0` | hot arithmetic path; wants a benchmark |
| 07 | regex-G-support | real `\G` support | needs the find start threaded to irregex |
| 08 | regex-word-boundary-ascii | `\b`/`\B` are Unicode, Java's follow ASCII `\w` | lookbehind leaves the DFA path; wants a primitive |
| 09 | format-check-order | a doubly-wrong specifier throws another class | validator rewrite per conversion category |
| 10 | double-returning-calls-division | `(/ (Math/sqrt 4) 0)` throws | compiler typing; a wrong claim is a miscompile |
| 11 | minor-divergences | twelve small ones | each needs a fix-or-document call |

Issue 05 of the earlier hand-probing round (`reduce-kv` over a seq of entries)
became PR 17.

## Not reported

The fuzzer's `rules` (`src/fizzjolt/compare.clj`) match divergences that
`known-divergences.edn` documents and count them instead: overflow promotion,
the BigInt/Long collapse, `str` of a lazy seq, `%x` width, `(?U)`, characters
past U+FFFF, Ratio to double, numeric `.equals`, compile errors as ExceptionInfo,
digit separators, `print-dup` of ints, throwing a non-Throwable, transients of
lists, and the last digit of Math functions.
