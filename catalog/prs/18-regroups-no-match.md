branch: fix/regroups-no-match
title: Throw IllegalStateException from re-groups with no match

`re-groups` reads the match through `.group`, which throws IllegalStateException "No match found" when the last find failed. jolt threw a bare ex-info with that message, so the JVM's catch clause missed it:

```clojure
(let [m (re-matcher #"a" "b")] (re-find m) (try (re-groups m) (catch IllegalStateException e :ise)))
;; JVM: :ise
;; jolt main: uncaught ExceptionInfo "No match found"
```

`.group` on the same matcher already threw the JVM's class; `re-groups` now shares that throw.

Tests: one corpus row (JVM-sourced), red on main. `make corpus` and `make regexmatcher` (12/12) pass.
