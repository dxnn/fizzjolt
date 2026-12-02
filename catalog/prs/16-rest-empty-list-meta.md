branch: fix/rest-empty-list-meta
title: Answer the empty list itself from rest of an empty list

`PersistentList.EmptyList.more()` returns `this`, so `rest` of an empty list keeps its metadata:

```clojure
[(meta (rest (with-meta () {:m 1}))) (meta (rest (with-meta '(1) {:m 1})))]
;; JVM: [{:m 1} nil]
;; jolt main: [nil nil]
```

`jolt-rest` answered the shared empty list for any empty seq. It now answers the receiver when the receiver is the empty list.

Tests: one corpus row (JVM-sourced), red on main. `make corpus` passes.
