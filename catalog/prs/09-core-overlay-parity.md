branch: fix/core-overlay-parity
title: Six clojure.core overlay fixes for JVM parity

Six small divergences in `jolt-core/clojure/core`, one commit each, each re-minted (`host/chez/seed` and `host/gambit/seed`). They share one PR so the generated seed files change once rather than conflicting across six PRs. Each commit stands alone and can be dropped.

1. **reductions stops at a reduced step.** `(reductions (fn [a b] (if (= b 2) (reduced a) (+ a b))) [1 2 3])`: JVM `(1 1)`, jolt main ClassCastException. The 3-arity now answers `(list @init)` for a reduced init, as the reference does.
2. **update-vals and update-keys keep the map's meta.** Both reference definitions wrap the result in `(with-meta … (meta m))`. The inner `reduce-kv` form is unchanged, and `with-meta` on a map is about 10 ns whatever its size.
3. **char-escape-string and char-name-string are the maps themselves.** They were fns over private maps, so `get`, `keys`, `count`, `contains?` and `map?` on them failed. The `:doc` and `:tag String` from 90-docs still attach; `fn?` is false, as on the JVM.
4. **abs of a double or float is `Math/abs` of its double.** `(abs -0.0)` was `-0.0` and `(abs (float 2.5))` a Float. The JVM answers `0.0` and a Double.
5. **dotimes coerces its count with `long`.** `(dotimes [i 2.5] …)` ran 3 times (JVM 2), and a char count threw. The loop timed slightly faster afterwards (16.7 → 15.6 ms on a 3M-iteration loop), presumably because `n` is now known to be a long.
6. **take-last of a negative count is nil.** `(take-last -1 [1 2])` threw "subvec index out of range"; the reference walks `(drop n coll)` as a lead, so a count of zero or less leaves nothing.

Tests: one or two corpus rows per commit (JVM-sourced), each red before its commit. After each commit `make corpus` passes, and `make documented` after the last. Each re-mint converged and a second pass is a no-op. Re-minting unmodified main with the same Chez (10.4.1, jolt patches) reproduces its seed byte-for-byte, so the seed diffs are only what the source changes cause. They are large because line metadata and gensym counters shift for every form after the change.
