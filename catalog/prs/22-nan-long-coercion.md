branch: fix/nan-long-coercion
title: Cast doubles to long as RT.longCast does in clojure.math and host calls

Two commits. Both replace a `truncate` + `exact` that raised Chez's own condition, "exact: no exact representation for ##NaN", with jolt's existing `jolt-long-cast`.

**1. `clojure.math`'s `^long` parameters.** `floor-div`, `floor-mod` and the `-exact` fns take `^long` arguments, so a double goes through `RT.longCast`: NaN is 0, and a value past the long range throws "Value out of range for long".

```clojure
(clojure.math/floor-div ##NaN 2)   ; JVM 0         jolt main RuntimeException "exact: no exact representation for ##NaN"
(clojure.math/floor-div ##Inf 2)   ; JVM IllegalArgumentException "Value out of range for long: Infinity"
                                   ;           jolt main RuntimeException "exact: no exact representation for ##Inf"
(clojure.math/floor-div 1e20 2)    ; JVM IllegalArgumentException "Value out of range for long: 1.0E20"
                                   ;           jolt main 50000000000000000000N
```

**2. A double passed to a host method's int or long parameter.** The reflector converts it with `RT.longCast` (its `intCast` starts there too). `jnum->exact`, which every host shim uses for an integer parameter, now casts a double that way:

```clojure
(Integer/toHexString ##NaN)   ; JVM "0"   jolt main RuntimeException "exact: no exact representation for ##NaN"
(Long/toHexString ##-Inf)     ; JVM IllegalArgumentException "Value out of range for long: -Infinity"
                              ;           jolt main RuntimeException "exact: no exact representation for ##-Inf"
```

A finite double inside the long range truncates exactly as before. Out of scope: an int parameter given a double between the int and long ranges, where the JVM throws "integer overflow" and jolt still narrows; telling int from long parameters would need each shim to say which it has.

Tests: two corpus rows (JVM-sourced), each red before its commit. `make corpus`, `make unit`, `make numeric` (225/225) and `make mathfl` (20/20) pass. `jnum->exact` is in the shared tier; `jolt-long-cast` is defined on both hosts, but the Gambit gates were not run here.
