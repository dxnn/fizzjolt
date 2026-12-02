branch: fix/sorted-map-ns-maps
title: Print sorted maps and sets as the JVM does: namespace maps and readable str

Two commits on the sorted-collection printer in `host/chez/host-table.ss`.

**1. A sorted map lifts its shared namespace.** `print-map` applies `lift-ns` to every map, so under `*print-namespace-maps*` (bound by the REPL and by scripts) a sorted map whose keys share a namespace prints in namespace-map syntax:

```clojure
(binding [*print-namespace-maps* true] (pr-str (sorted-map :a/b 1 :a/c 2)))
;; JVM: "#:a{:b 1, :c 2}"
;; jolt main: "{:a/b 1, :a/c 2}"
```

Hash and array maps already did. `sorted-map-render` now asks the same `pr-seq-shared-ns` the hash-map printer uses. Checked against the JVM through `pr`, `print`, `str`, nested, under `*print-length*`, `*print-level*` and `*print-meta*`, `:_/` keys, and an unqualified key in the mix (14 forms, all equal).

**2. `str` of a sorted map or set is readable.** The JVM's collection `toString` is `RT.printString`, so the strings inside keep their quotes:

```clojure
[(str (sorted-map :a "b")) (str (sorted-set "a" "b"))]
;; JVM: ["{:a \"b\"}" "#{\"a\" \"b\"}"]
;; jolt main: ["{:a b}" "#{a b}"]
```

The sorted collections' `str` arm used the scalar renderer; `print-str` keeps the unquoted form, as on the JVM.

Tests: two corpus rows (JVM-sourced), each red before its commit. `make corpus` passes.
