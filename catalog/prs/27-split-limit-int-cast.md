branch: fix/split-limit-int-cast
title: Cast a split limit through int

`Pattern.split` and `String.split` take an `int` limit, so the JVM casts it with `RT.intCast`: a long past the int range is ArithmeticException "integer overflow":

```clojure
[(try (clojure.string/split "a,b,c" #"," 1152921504606846976) (catch ArithmeticException e :ovf))
 (try (clojure.string/split "a,b,c" #"," 3000000000) (catch ArithmeticException e :ovf))]
;; JVM: [:ovf :ovf]
;; jolt main: ClassCastException "fx-: 1152921504606846976 is not a fixnum", then ["a" "b" "c"]
```

The three places that read a split limit (`clojure.string/split`'s native, `String.split` and `Pattern.split`) now take it through `jolt-int-cast`, so a double limit still truncates (`2.5` is 2) and an out-of-range one is the JVM's overflow.

Left as is: `clojure.string/split` passes only a positive limit down to the native, so a limit below the int range still splits fully where the JVM throws. Changing that wrapper means a seed re-mint, which would conflict with `fix/core-overlay-parity`'s.

Tests: one corpus row with six cases (JVM-sourced), red on main. `make corpus` and `make regexsyntax` pass.
