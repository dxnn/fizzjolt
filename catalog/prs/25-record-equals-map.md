branch: fix/record-equals-map
title: Compare a record and a map by entries alone in .equals

A defrecord's `equals` is `APersistentMap.mapEquals`, as a map's is: any `java.util.Map` holding the same entries is equal, whatever its type. Only `=` (equiv) also compares a record's type:

```clojure
(defrecord R [a b]) (defrecord S [a b])
[(.equals (->R 1 2) {:a 1 :b 2}) (.equals {:a 1 :b 2} (->R 1 2)) (.equals (->R 1 2) (->S 1 2)) (= (->R 1 2) {:a 1 :b 2})]
;; JVM: [true true true false]
;; jolt main: [false false false false]
```

jolt's `.equals` was `=` for both receivers. A record or map now compares by entries when either side is a record and both are `java.util.Map`s; everything else is `=` as before, and a record that declares its own `equals` still answers through it.

Tests: one corpus row (JVM-sourced), red on main. `make corpus` and `make unit` pass. 13 combinations (sorted maps, `java.util.HashMap`, extension keys, nil fields, vectors) agree with the JVM.
