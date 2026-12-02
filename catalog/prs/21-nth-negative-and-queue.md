branch: fix/nth-negative-and-queue
title: Answer nth's not-found for a negative index and walk a queue

`RT.nthFrom` returns `notFound` for a negative index before it looks at the collection's type, and its `Sequential` arm walks the seq of any sequential collection:

```clojure
[(nth {:a 1} -1 :nf) (nth (map (fn [_] (throw (Exception. "forced"))) [1]) -1 :nf)
 (nth (conj clojure.lang.PersistentQueue/EMPTY 1 2) 1)]
;; JVM: [:nf :nf 2]
;; jolt main: "nth not supported on this type: PersistentArrayMap", then Exception "forced", then "nth not supported on this type: PersistentQueue"
```

The base `nth` now answers `notFound` for a negative index on anything but an `Indexed` type (a deftype implementing `Indexed` still gets the call, as on the JVM), the lazy-seq wrapper skips realizing for one, and any other sequential collection is walked to the index. A positive index on a map still throws "nth not supported", and an empty queue is IndexOutOfBoundsException.

Tests: one corpus row with seven cases (JVM-sourced), red on main. `make corpus` and `make unit` pass.
