branch: fix/print-level-lazy-seq
title: Print # for a lazy seq past *print-level* before forcing it

`print-sequential` checks the level before it walks a collection, so a lazy seq past `*print-level*` prints `#` unrealized:

```clojure
[(binding [*print-level* 0] (pr-str (map inc [])))
 (binding [*print-level* 1] (pr-str [(map (fn [x] (/ 1 x)) [0])]))]
;; JVM: ["#" "[#]"]
;; jolt main: ["()" ArithmeticException Divide by zero]
```

jolt's three lazy-seq printer arms (`pr-str`, readable, stream) forced the seq first: an empty one printed `()`, and one whose elements throw threw. Each now checks the level first.

Tests: one corpus row with five cases (JVM-sourced), red on main. `make corpus` passes.
