branch: fix/bigdec-preferred-scale
title: Give BigDecimal arithmetic the JVM's scale and MathContext rounding

Three commits, each with its own corpus rows; they touch the same functions in `host/chez/java/bigdec.ss`, so they share a PR.

**1. Division, `quot` and `rem` answer at the preferred scale.** `BigDecimal.divide` answers the exact quotient at its preferred scale, the dividend's scale less the divisor's: trailing zeros are dropped only down to it, and a shorter quotient is padded up to it. jolt answered the smallest scale.

```clojure
(mapv str [(/ 2.50M 0.5M) (with-precision 10 (/ 2.50M 0.5M)) (quot 7.5M 2) (rem 20M 2.0M) (/ 0M 0.5M)])
;; JVM:       ["5.0" "5.0"         "3.0" "0"   "0E+1"]
;; jolt main: ["5"   "5.000000000" "3"   "0.0" "0"]
```

`quot` is `divideToIntegralValue` and `rem` is `remainder`. The printer special-cased zero and printed every zero at scale ≤ 0 as `0` (and `0E-10` as ten zeros); zero now takes the same plain-or-scientific rule as every other value, as `BigDecimal.toString` does.

**2. `-`, unary `-`, `mod` and `quot` round as `Numbers` does under `with-precision`.** `Numbers.minus` is `add(x, negate(y))`, and `BigDecimalOps.negate` rounds under `*math-context*`, so the subtrahend rounds before the add. Unary minus is `negate`, not `0 - x`, so a BigDecimal keeps its scale. `mod`'s final add goes through the context, and `quot` under a context is `divideToIntegralValue(mc)`, which keeps at most the context's digits and throws "Division impossible" when the integer part does not fit.

```clojure
[(str (with-precision 3 (- 2.675M 2.675M))) (str (apply - [1E+2M])) (str (with-precision 3 (mod -0.0001M 3)))
 (try (with-precision 2 (quot 12345M 1M)) (catch ArithmeticException e (ex-message e)))]
;; JVM:       ["-0.005" "-1E+2" "3.00"   "Division impossible"]
;; jolt main: ["0.000"  "-100"  "2.9999" 12345M]
```

`seq.ss` gains a `negate-slow` hook, registered through `register-num-arm!` like the other numeric arms; anything that is not a BigDecimal still answers as `0 - x` did.

**3. `(with-precision 0 …)` is unlimited precision.** A `MathContext` of precision 0 is exact arithmetic, but jolt rounded every BigDecimal result to no digits: `(with-precision 0 (+ 1.5M 1))` was `0M` (the JVM's `2.5M`), and `(with-precision 0 (/ 1M 3))` was `0M` where the JVM throws "Non-terminating decimal expansion".

Tests: eleven corpus rows (JVM-sourced), each red before its commit. `make corpus`, `make numeric` (225/225) and `make unit` (bigdec-members, r3-bigdec) pass. Of 23 further edge forms (mixed long, ratio and double operands, value position, `-'`), all agree with the JVM except the wording of two exception messages (`(- nil)`, `(- "a")`) and `(- Long/MIN_VALUE)`, which is the documented overflow promotion.

Not changed: `.divide` with an explicit MathContext argument, which looks like it may throw on a non-terminating quotient instead of rounding. Not verified; out of scope here.
