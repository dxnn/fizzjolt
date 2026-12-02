title: macroexpand leaves member and constructor sugar unexpanded

On the JVM, `macroexpand-1` desugars the interop shorthands: `(.foo x 1)` becomes
`(. x foo 1)`, `(.-f x)` becomes `(. x -f)` and `(Foo. 1 2)` becomes
`(new Foo 1 2)`. On jolt all three come back unchanged, so does
`clojure.walk/macroexpand-all`.

```clojure
(pr-str [(macroexpand '(.foo bar 1)) (macroexpand '(.-foo bar)) (macroexpand '(Foo. 1 2))])
;; JVM 1.12.4: "[(. bar foo 1) (. bar -foo) (new Foo 1 2)]"
;; jolt main:  "[(.foo bar 1) (.-foo bar) (Foo. 1 2)]"

(clojure.walk/macroexpand-all '(when x (Foo. 1)))
;; JVM:  (if x (do (new Foo 1)))
;; jolt: (if x (do (Foo. 1)))
```

Code that walks fully expanded forms only ever sees `.` and `new` on the JVM,
so a walker written against that (a go-style state machine, a tracing or
instrumenting macro, riddley-style code) misses the sugared spellings on jolt.
`(macroexpand-1 '(.a))`, which the JVM refuses with "Malformed member
expression", also comes back unchanged.

Where: `nr-macroexpand-1` (`host/chez/natives-reader.ss:141`). The analyzer
handles the sugar itself, so the question is whether `macroexpand-1` should
desugar the way `Compiler.macroexpand1` does, and whether anything in jolt relies
on seeing the sugared form after expansion.

Red corpus row (expected value from JVM Clojure 1.12.4):

```clojure
{:suite "macros / macroexpand" :label "macroexpand desugars member and constructor forms" :expected "\"[(. bar foo 1) (. bar -foo) (new Foo 1 2)]\"" :actual "(pr-str [(macroexpand (quote (.foo bar 1))) (macroexpand (quote (.-foo bar))) (macroexpand (quote (Foo. 1 2)))])" :portability :common}
```
