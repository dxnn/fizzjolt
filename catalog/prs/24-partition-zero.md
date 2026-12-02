branch: fix/partition-zero
title: Answer an empty seq for each partition of size 0

A partition is `(doall (take n s))`, so at size 0 every one is an empty seq:

```clojure
[(take 3 (partition 0 [1 2])) (map seq? (partition 0 5 [1]))]
;; JVM: [(() () ()) (true)]
;; jolt main: [(nil nil nil) (false)]
```

jolt built each partition with `list->cseq`, which answers nil for no elements.

Tests: one corpus row with five cases (JVM-sourced), red on main. `make corpus` passes.
