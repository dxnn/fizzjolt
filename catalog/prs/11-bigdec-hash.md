branch: fix/bigdec-hash
title: Hash a BigDecimal as Clojure does, past scale 0 and for zero

`Numbers.hasheq` of a BigDecimal hashes `stripTrailingZeros()`, which strips below scale 0, and every zero hashes as `BigDecimal.ZERO`:

```clojure
[(hash 100.00M) (hash 1E+2M) (hash 10M) (hash 0E+1M) (hash 0.00M) (= (hash 100M) (hash 1E+2M))]
;; JVM: [29 29 30 0 0 true]
;; jolt main: [3100 29 310 -1 2 false]
```

jolt stopped stripping at scale 0, so `100M` and `1E+2M`, which are `=`, hashed differently and could land twice in a set or map. The hash now strips without a floor and answers 0 for any zero.

Tests: one corpus row (JVM-sourced), red on main. `make corpus` passes.
