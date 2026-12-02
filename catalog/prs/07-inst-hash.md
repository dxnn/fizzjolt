branch: fix/inst-hash
title: Hash a Date as Date.hashCode does

Clojure's `hash` of a `java.util.Date` is its `hashCode`, `(int) t ^ (int) (t >> 32)` over `getTime()`. jolt hashed the epoch milliseconds as a long, and `.hashCode` had no member, so it fell through to an identity hash that differed between two equal dates:

```clojure
[(hash (java.util.Date. 1)) (= (.hashCode (java.util.Date. 5)) (.hashCode (java.util.Date. 5)))]
;; JVM: [1 true]
;; jolt main: [1392991556 false]
```

Every Date kind (`#inst`, `java.util.Date`, `java.sql.Date`, `Timestamp`) now hashes by the JDK's formula and answers `.hashCode` with it. They are `=` at the same instant, so they must hash alike. Mixed-kind sets and map lookups still collapse to one entry.

Tests: two corpus rows (JVM-sourced), red on main. `make corpus` and `make unit` (insttime 76/76) pass.
