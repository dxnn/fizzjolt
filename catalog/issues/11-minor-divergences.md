title: Thirteen minor divergences from JVM Clojure found by differential fuzzing

Small differences the differential fuzzer (about 75,000 generated forms against
JVM Clojure 1.12.4) and hand probing turned up, none of them in
`known-divergences.edn`. Each is low-impact on its own; listed together so each
can be fixed or documented. JVM results are from Clojure 1.12.4 on JDK 27,
jolt results from main.

| # | Form | JVM | jolt main |
|---|------|-----|-----------|
| 1 | `(sort (fn [a b] (- a b)) [88 -2 4294967296])` | `(-2 4294967296 88)` | `(-2 88 4294967296)` |
| 2 | `(counted? (drop 1 {:a 1 :b 2}))` | `true` | `false` |
| 3 | `(sequence (comp (halt-when #(> % 2)) (partition-by identity)) [1 1 2 3])` | `([1 1] [2])` | `([1 1])` |
| 4 | `(with-out-str (binding [*print-length* 0] (clojure.pprint/pprint #{})))` | `"#{...}\n"` | `"#{}\n"` |
| 5 | `(binding [*print-dup* true] (pr-str (first (sorted-map 1 2))))` | `"#=(clojure.lang.PersistentTreeMap$BlackVal/create [1 2])"` | `"#=(clojure.lang.MapEntry/create [1 2])"` |
| 6 | `(abs Long/MIN_VALUE)` | `-9223372036854775808` | `9223372036854775808N` |
| 7 | `(nth [] 3)` | IndexOutOfBoundsException, no message | IndexOutOfBoundsException "index out of bounds" |
| 8 | `(do (defonce x 1) (defonce x 2))` | `nil` | `#'user/x` |
| 9 | `(find-var 'nope/x)` | IllegalArgumentException "No such namespace: nope" | `nil` |
| 10 | `(let [a (int-array 1)] (aset a 0 3000000000) (aget a 0))` | ArithmeticException "integer overflow" | `-1294967296` |
| 11 | `(class (defrecord R [a]))` | `java.lang.Class` | `clojure.lang.Var` |
| 12 | `(clojure.string/split "a,b" #"," -3000000000)` | ArithmeticException "integer overflow" | `["a" "b"]` |
| 13 | `(clojure.pprint/pprint (into (sorted-set) (map #(str "item-number-" %) (range 12))))` | one element per line | lines filled: four elements a line |

Notes:

1. The JVM calls a fn used as a `Comparator` and takes `intValue()` of a
   numeric result, so a long difference past the int range wraps and sorts
   wrongly. jolt uses the sign of the full value. Probably best documented,
   since jolt's answer is what the code means.
2. `drop` on a map answers a counted seq on the JVM (1.12's `IDrop`).
3. `sequence` runs a transducer through `TransformerIterator`, which calls the
   completion arity with nil after a reduced step, so `halt-when` (which only
   short-circuits a map result holding its key) lets the downstream
   `partition-by` flush. An artifact of the JVM implementation.
4. `pprint`'s `print-length-loop` prints `...` before it checks for an empty
   collection. Vectors agree; the set printer does not.
5. Implementation class names leak into `*print-dup*` output on the JVM.
6. `Numbers.abs` of a long is `Math.abs`, which wraps for `Long/MIN_VALUE`.
   jolt promotes, as its documented overflow model does for `-`.
8, 9, 11. Return values of definition forms and a lookup in a missing namespace.
10. `aset` on an `int[]` with a long past the int range is the checked
    `RT.intCast` on the JVM. The registry documents narrowing for doubles
    (`(aset (int-array 1) 0 2.9)`) but not this.
12. Left over from the `fix/split-limit-int-cast` PR: `clojure.string/split`
    passes only a positive limit down, so a negative limit past the int range
    is never cast. Fixing it changes the seed-embedded `clojure.string`.
13. jolt's `pprint-set` is the reference's own format string,
    `"~<#{~;~@{~w~^ ~:_~}~;}~:>"`, so the difference is in how the pretty
    printer decides a fill newline (`~:_`): the reference's `emit-nl? :fill`
    also breaks once the block holds a newline (`intra-block-nl`). Vectors,
    lists and maps lay out alike on both.

Not included: overflow promotion, the BigInt/Long collapse, `str` of a lazy
seq, the last-digit differences of Math functions, and the other behaviours
`known-divergences.edn` already documents; the fuzzer's rules match those and
count them separately.
