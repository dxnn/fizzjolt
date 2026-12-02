branch: fix/double-tostring
title: Spell a double's toString as Double.toString does

Two commits on the `toString` members of doubles.

**1. An infinite or NaN double's `.toString` is `Infinity`/`NaN`.** The number `toString` method rendered through the reader's spelling:

```clojure
[(.toString ##Inf) (.toString ##NaN) (clojure.pprint/cl-format nil "~f" ##Inf)]
;; JVM: ["Infinity" "NaN" "infinity.0"]
;; jolt main: ["##Inf" "##NaN" "##inf.0"]
```

`cl-format`'s `~f` reads its digits off `toString`, so it printed `##inf.0`.

**2. `Double/toString` of a Float prints the double it widens to.** `Double.toString(double)` widens the Float first:

```clojure
[(Double/toString (float 0.1)) (Double/toString (float 1.0E-40))]
;; JVM: ["0.10000000149011612" "9.99994610111476E-41"]
;; jolt main: ["0.1" "1.0E-40"]
```

The static went through `->double`, which reads a Float as the decimal it prints; it now unboxes, as `Double/isNaN` beside it already does.

Tests: two corpus rows (JVM-sourced), each red before its commit. `make corpus` passes.
