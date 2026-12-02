branch: fix/format-float-flags
title: Match Formatter's # flag and upper-case conversions in format

Two commits in `host/chez/natives-format.ss`.

**1. `#` keeps the decimal point at precision 0.** The alternate form on `%f`, `%e` and `%E` always prints the decimal separator:

```clojure
[(format "%#.0f" 3.0) (format "%#.0e" 1.0) (format "%#,.0f" 1234.0)]
;; JVM: ["3." "1.e+00" "1,234."]
;; jolt main: ["3" "1e+00" "1,234"]
```

**2. An upper-case conversion upcases everything it prints.** `Formatter` applies its UPPERCASE flag to the whole rendering, and a nil argument prints through the general path, where a precision truncates it:

```clojure
[(format "%E" ##Inf) (format "%G" ##NaN) (format "%E" nil) (format "%.2e" nil) (format "%C" \a)
 (try (format "%,E" 1.0) (catch Exception e (ex-message e)))]
;; JVM: ["INFINITY" "NAN" "NULL" "nu" "A" "Conversion = e, Flags = ,"]
;; jolt main: ["Infinity" "NaN" "null" "null" UnknownFormatConversionException "Conversion = E, Flags = ,"]
```

`%C` is now supported, and a flag or argument an upper-case conversion refuses names the lower-case one, as `Formatter` stores `%E` as `e` plus the flag. Date conversions keep their own messages.

Tests: three corpus rows (JVM-sourced), each red before its commit. `make corpus` passes. 40 further probes (padding, signs, `%A`, `%X` of nil, error messages) agree with the JVM. The shared file is also part of the Gambit boot; the procedures it now uses are standard R7RS, but the Gambit gates were not run here (no Gambit installed).
