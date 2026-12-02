title: format checks a bad specifier in a different order than Formatter, so it throws a different exception class

When a format specifier is wrong in more than one way, `java.util.Formatter`
reports the first problem in a fixed per-conversion order, and that decides the
exception class a caller catches. jolt checks the flags first for every
conversion, so it often reports another problem:

```clojure
(mapv (fn [f] (try (format f 1) (catch Exception e (.getSimpleName (class e)))))
      ["%+%" "%#.2d" "%-#d" "%+2n" "%#.1n"])
;; JVM:  ["IllegalFormatFlagsException" "IllegalFormatPrecisionException" "MissingFormatWidthException"
;;        "IllegalFormatWidthException" "IllegalFormatPrecisionException"]
;; jolt: ["FormatFlagsConversionMismatchException" "FormatFlagsConversionMismatchException"
;;        "FormatFlagsConversionMismatchException" "IllegalFormatFlagsException" "IllegalFormatFlagsException"]
```

All of these are `IllegalFormatException`s, so a broad catch is unaffected; a
catch of the specific class, or a test of the message, is. The differential
fuzzer hit 745 such specifiers in about 75,000 forms; the most common pairs
were a precision on an integer or character conversion (JVM: precision
exception; jolt: flag mismatch) and `-` without a width (JVM: missing width).

The order, from the `Formatter.FormatSpecifier` constructor: date conversions
run `checkDateTime`; general (`b h s`) runs `checkGeneral` (`#` on `b`/`h`,
then missing width for `-`, then the bad flags `+ space 0 , (`); character
runs `checkCharacter` (precision, then the bad flags, then missing width);
integer runs `checkNumeric` (width, precision, missing width for `-`/`0`, the
`+ space` and `- 0` flag pairs), then precision, then its per-conversion bad
flags; float runs `checkNumeric`, then its per-conversion bad flags; `%` and
`n` run `checkText` (precision; for `%` any flag but `-` is
IllegalFormatFlagsException, then missing width; for `n` a width, then any
flag).

Where: `fmt-check-flags` (`host/chez/natives-format.ss:316`) runs one sequence
for every conversion. Reordering it per category is mechanical but touches
every format path, so it is filed rather than sent.

Red corpus row (expected value from JVM Clojure 1.12.4):

```clojure
{:suite "format / errors" :label "a specifier wrong in two ways throws what Formatter checks first" :expected "[\"IllegalFormatFlagsException\" \"IllegalFormatPrecisionException\" \"MissingFormatWidthException\" \"IllegalFormatWidthException\" \"IllegalFormatPrecisionException\"]" :actual "(mapv (fn [f] (try (format f 1) (catch Exception e (.getSimpleName (class e))))) [\"%+%\" \"%#.2d\" \"%-#d\" \"%+2n\" \"%#.1n\"])" :portability :jvm}
```
