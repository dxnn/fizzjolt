branch: fix/object-array-print
title: Quote an array's #object class name only when printing readably

Clojure's `print-object` writes an array's class name with `print-method`, so it is quoted only when `*print-readably*` is on, like the object's string after it:

```clojure
(let [a (into-array String ["a"])] [(print-str a) (binding [*print-readably* false] (pr-str a))])
;; JVM: ["#object[[Ljava.lang.String; 0x… [Ljava.lang.String;@…]" the same]
;; jolt main: ["#object[\"[Ljava.lang.String;\" 0x… [Ljava.lang.String;@…]" the same]
```

`pr`, `pr-str` and `str` of a collection holding an array keep the quotes.

Tests: one corpus row (JVM-sourced), red on main. `make corpus` passes.
