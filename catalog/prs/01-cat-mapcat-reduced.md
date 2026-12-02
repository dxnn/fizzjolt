branch: fix/cat-mapcat-reduced
title: Stop cat and the mapcat transducer at reduced

`cat` folded each inner collection to its end without looking for `reduced`, so the most common way to cut a concatenation short returned the wrong type:

```clojure
(into [] (comp cat (take 2)) [[1 2 3] [4]])
;; JVM: [1 2]
;; jolt main: #object[clojure.lang.Reduced … {:val [1 2]}]
```

Over a 50-element inner vector the Reduced boxes nest 48 deep, because `take` keeps being called after it is done. The `mapcat` transducer checked for `reduced` but realized each inner collection whole first, so `(into [] (comp (mapcat repeat) (take 3)) [7])` never returns.

Both now use `clojure.core/cat`'s step: reduce the inner collection through a `preserving-reduced` wrapper, so the inner reduce stops at a Reduced and hands it to the outer reduction. A vector, the usual mapcat result, goes straight to the vector fold.

Timings through `bin/jolt` (best of 3, 20 iterations each), main → branch:
- `(into [] cat (repeat 20000 [1 2 3]))`: 64 → 48 ms
- `(into [] (mapcat (fn [x] [x x])) (range 50000))`: 88 → 81 ms
- `(into [] cat (repeat 2000 (range 30)))`: 46 → 33 ms

Tests: four corpus rows (expected values from JVM Clojure 1.12.4), red on main. Two of them count realizations rather than using an infinite seq, so a regression fails instead of hanging the corpus run. `make corpus` and `make unit` pass.
