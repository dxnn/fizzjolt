branch: fix/bigint-of-bigdec
title: Take a BigDecimal in bigint and biginteger

The native `bigint` knew no BigDecimal, so a BigDecimal reached Chez's `truncate` and the raw host error escaped:

```clojure
[(bigint 1M) (bigint -2.5M) (biginteger 9.99M) (bigint 1E+3M) (bigint 0.00M)]
;; JVM: [1N -2N 9 1000N 0N]
;; jolt main: ClassCastException "truncate: 1M is not a real number"
```

`bigdec.ss` now wraps `bigint` the way it wraps the other numeric natives: a BigDecimal truncates toward zero, as `BigDecimal.toBigInteger` does, and `biginteger` shares the path.

Tests: one corpus row (JVM-sourced), red on main. `make corpus` passes.
