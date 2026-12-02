branch: fix/format-bigdec-zero
title: Give a BigDecimal zero its scale's exponent in format

`Formatter` derives a BigDecimal's exponent from its unscaled value and scale, so a zero keeps one, and `%g` tests the value against `BigDecimal.ZERO` with `equals`, which counts the scale:

```clojure
[(format "%e" 0E+1M) (format "%.2e" 0.00M) (format "%g" 0.000M) (format "%g" 0M)]
;; JVM: ["0.000000e+01" "0.00e-02" "0.00000e-03" "0.00000"]
;; jolt main: ["0.000000e+00" "0.00e+00" "0.00000" "0.00000"]
```

A BigDecimal zero's digits now carry the exponent its scale gives; `%f` still prints a plain zero, and a double zero is unchanged.

Tests: one corpus row with ten cases (JVM-sourced), red on main. `make corpus` passes. Touches the same file as `fix/format-float-flags`, in different functions.
