title: (- 0 0.0) is -0.0: + and - with an exact zero skip the double conversion

On the JVM a long meeting a double is double arithmetic: the long is converted
first, so `0 - 0.0` is `0.0 - 0.0`, which IEEE makes `+0.0`. jolt hands the
mixed pair to Chez's generic `+` and `-`, where an exact `0` is a true identity:
`(+ 0 x)` is `x` and `(- 0 x)` is `(- x)`. So a zero sign leaks:

```clojure
[(str (- 0 0.0)) (str (+ 0 -0.0)) (str (+ -0.0 0)) (str (apply - [0 0.0]))]
;; JVM:  ["0.0" "0.0" "0.0" "0.0"]
;; jolt: ["-0.0" "-0.0" "-0.0" "-0.0"]

(Math/atan2 (- 0 0.0) -1.0)   ; JVM 3.141592653589793   jolt -3.141592653589793
(str (quot 0 -1.5))           ; JVM "0.0"               jolt "-0.0"
```

`=` cannot see it (`(= 0.0 -0.0)` is true), but anything sign-sensitive can:
printing, `atan2`, `1/x` on the primitive path, `Math/copySign`.

Where: `jolt-add2` / `jolt-sub2` and the inline `jolt-n+` / `jolt-n-` macros in
`host/chez/seq.ss` (around lines 1177 and 1428), and the exact-dividend arm of
`jolt-quot`. Their both-numbers branch is Chez's `+` / `-`. Multiplication
already has the right shape: `jolt-mul2` and `jolt-n*` convert both operands
with `real->flonum` when either is a flonum, which is needed for the same
reason (Chez 10.4.1 answers an exact `0` for `(* 0 1.5)`, and `-0.0` for both
`(+ 0 -0.0)` and `(- 0 0.0)`). The same branch on `+` and `-` fixes it.
Unary minus no longer goes through `(jolt-sub2 0 x)` once the
`fix/bigdec-preferred-scale` PR lands (it adds `jolt-negate`), so `(- 0.0)`
stays `-0.0` either way. `unchecked-add` and `unchecked-subtract` already
answer `0.0`.

Not sent as a PR because it sits on the generic arithmetic path every untyped
`+` takes, so it needs a benchmark run (`bench/run.sh`) to show the extra
flonum test is affordable there.

Red corpus rows (expected values from JVM Clojure 1.12.4):

```clojure
{:suite "numbers / arithmetic" :label "an exact zero meeting a double zero is double arithmetic, so the sum is +0.0" :expected "[\"0.0\" \"0.0\" \"0.0\" \"0.0\" \"-0.0\" 3.141592653589793]" :actual "[(str (- 0 0.0)) (str (+ 0 -0.0)) (str (+ -0.0 0)) (str (apply - [0 0.0])) (str (- 0.0)) (Math/atan2 (- 0 0.0) -1.0)]" :portability :common}
{:suite "numbers / arithmetic" :label "quot of zero by a negative double is +0.0" :expected "\"0.0\"" :actual "(str (quot 0 -1.5))" :portability :common}
```
