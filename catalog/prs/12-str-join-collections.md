branch: fix/str-join-collections
title: Render join's elements and separator with str's renderer

`clojure.string/join` calls `str` on each element and on the separator, so a collection element renders readably:

```clojure
[(clojure.string/join [["a"]]) (clojure.string/join ", " [(first {"k" "v"})])]
;; JVM: ["[\"a\"]" "[\"k\" \"v\"]"]
;; jolt main: ["[a]" "[k v]"]
```

jolt's native join used the scalar renderer, which drops the quotes of the strings inside a collection; joining a map's entries showed it. Strings, chars and numbers as elements are unchanged (`(join "-" ["plain" \c 1])` is still `"plain-c-1"`).

Tests: one corpus row (JVM-sourced), red on main. `make corpus` passes.
