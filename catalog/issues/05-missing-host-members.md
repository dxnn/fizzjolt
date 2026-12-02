title: Missing java.* members found while probing

Each of these answers on the JVM (Clojure 1.12.4, JDK 27) and is "No matching
field or method" (or similar) on jolt main:

| Call | JVM | jolt main |
|------|-----|-----------|
| `(.getData (ex-info "m" {:a 1}))` | `{:a 1}` (`ex-data` works) | No matching field found: getData |
| `(defrecord R [a b])` then `(R/getBasis)` | `[a b]` | No matching field or method: R/getBasis |
| `(.getQuery (java.net.URL. "http://x.com/a?b=1#c"))` | `"b=1"` | No matching field found: getQuery |
| `(.formatted "%s!" (to-array ["x"]))` | `"x!"` (Java 15) | No matching method formatted |
| `(java.util.Arrays/deepToString (to-array-2d [[1] [2]]))` | `"[[1], [2]]"` | No matching field or method |
| `(java.util.Arrays/binarySearch (int-array [1 3 5]) 4)` | `-3` | No matching field or method |
| `(java.util.Collections/frequency [1 1 2] 1)` | `2` | No matching field or method |
| `(sort (.reversed compare) [1 3 2])` | `(3 2 1)` (`Comparator.reversed` on a fn) | No matching field found: reversed |
| `(str (.divideToIntegralValue 7.50M 2M))` | `"3.00"` | No matching method divideToIntegralValue |

`ExceptionInfo.getData` and `getBasis` are the ones library code reaches for.
`divideToIntegralValue` is what `quot` already computes for a BigDecimal, so the
member can share that path. No red rows: each is one call, listed above with
its JVM answer.
