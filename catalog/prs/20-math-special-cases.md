branch: fix/math-special-cases
title: Give value-position pow and log1p Java's special cases

`clojure.math/pow`, and `Math/pow` off the proven-double path, went through the generic `expt`, whose answer for a negative base with a fractional exponent is complex and so became NaN:

```clojure
(mapv (fn [[a b]] (clojure.math/pow a b)) [[##-Inf 2.5] [##-Inf -0.3] [-0.0 -0.3]])
;; JVM: [##Inf 0.0 ##Inf]
;; jolt main: [##NaN ##NaN ##Inf]
```

The compiled double path (`jolt-fl-pow`) already used `flexpt`, whose special cases are Java's apart from the two that function checks first; `jolt-math-pow` now takes doubles and does the same. `Math/pow` in value position converts its arguments first, as `hypot` beside it does. This finishes #1839, which gave both functions those two checks (`(pow 1.0 ##NaN)`, `(pow -1.0 ##Inf)`), and #1894, which made a power of 2.0 `a*a`; the generic `expt` arm they kept is the one replaced here.

`(Math/log1p -0.0)` is `-0.0` on the JVM; jolt's series summed it into `0.0`. A zero now answers itself.

Tests: two corpus rows (JVM-sourced), red on main. `make corpus`, `make mathfl` (20/20) and `make numeric` (225/225) pass.
