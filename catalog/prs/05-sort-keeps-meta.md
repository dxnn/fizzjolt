branch: fix/sort-keeps-meta
title: Keep the collection's metadata on sort's result

`clojure.core/sort` answers `(with-meta (seq a) (meta coll))`, so `sort` and `sort-by` hand the input's metadata to the sorted seq:

```clojure
(meta (sort (with-meta [2 1] {:m 1})))
;; JVM: {:m 1}
;; jolt main: nil
```

The native sort now attaches it when there is any. The result is still an `ArraySeq`, `rest` of it carries no meta (as on the JVM), and an empty input still answers `()`.

Tests: one corpus row (JVM-sourced), red on main. `make corpus` passes.
