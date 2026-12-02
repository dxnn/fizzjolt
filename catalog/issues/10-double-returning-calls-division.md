title: (/ (Math/sqrt 4) 0) throws Divide by zero; a double-returning call is not typed double

On the JVM, `Math/sqrt`, `Math/pow` and the `clojure.math` fns return a
primitive `double` whatever their argument, so dividing the result by zero
picks `Numbers.divide(double, long)` and answers an infinity or NaN. jolt
types the call `:double` only when it can lower it to a flonum op, which needs
proven-double operands; with an integer argument it stays a generic host call,
the division takes the Object path, and that path throws:

```clojure
(/ (Math/sqrt 4) 0)                           ; JVM ##Inf   jolt ArithmeticException "Divide by zero"
(/ (Math/sqrt 4.0) 0)                         ; JVM ##Inf   jolt ##Inf
(let [x (Math/sqrt 4)] (/ x 0))               ; JVM ##Inf   jolt ArithmeticException "Divide by zero"
(/ (Math/pow 2 2) 0)                          ; JVM ##Inf   jolt ArithmeticException "Divide by zero"
(/ (clojure.math/IEEE-remainder 1 0.5) 0)     ; JVM ##NaN   jolt ArithmeticException "Divide by zero"
```

`known-divergences.edn` documents why division depends on the overload the
compiler picks, but not this case, where the JVM's static type is known from
the method alone. #1839 made the division-by-zero messages follow the
overload the JVM picks; this is the case where that overload follows from a
call's return type.

Where: `math-fl-ops` in `jolt-core/jolt/passes/numeric.clj` types a Math call
only on the lowering branch. Typing the result `:double` regardless needs each
untyped Math and `clojure.math` implementation to answer a flonum (most do,
through `->dbl` or `real-or-nan`), which is why it is filed rather than sent:
a wrong `:double` claim is a silent miscompile (`make rettype` exists for
exactly that). `clojure.math`'s fns carry `^double` return hints on the JVM,
which jolt could read the same way.

Red corpus row (expected value from JVM Clojure 1.12.4):

```clojure
{:suite "numbers / division" :label "a double-returning call divides as a primitive double" :expected "[\"Infinity\" \"Infinity\" \"Infinity\" \"NaN\"]" :actual "(do (require 'clojure.math) (mapv str [(/ (Math/sqrt 4) 0) (let [x (Math/sqrt 4)] (/ x 0)) (/ (Math/pow 2 2) 0) (/ (clojure.math/IEEE-remainder 1 0.5) 0)]))" :portability :common}
```
