title: cl-format lacks ~P, ~E, ~G and English ~R

`clojure.pprint/cl-format` has no `~P` (plural), `~E` (exponential) or `~G`
(general float) directive, and the cardinal and ordinal English forms of `~R`
throw "not implemented". Each works on the JVM.

```clojure
(clojure.pprint/cl-format nil "~d item~:p" 2)   ; JVM "2 items"   jolt: Directive "p" is undefined
(clojure.pprint/cl-format nil "~@p" 2)          ; JVM "ies"       jolt: Directive "p" is undefined
(clojure.pprint/cl-format nil "~,3e" 12345.6789); JVM "1.235E+4"  jolt: Directive "e" is undefined
(clojure.pprint/cl-format nil "~g" 12345.6789)  ; JVM "12345.6789    "  jolt: Directive "g" is undefined
(clojure.pprint/cl-format nil "~r" 42)          ; JVM "forty-two" jolt: cardinal-English ~R is not implemented
(clojure.pprint/cl-format nil "~:r" 3)          ; JVM "third"     jolt: ordinal-English ~:R is not implemented
```

`~:p` is the common one: it is how cl-format users pluralize a count. The
differential fuzzer hit these 256 times in about 75,000 generated forms.

Where: the directive table in `stdlib/clojure/pprint.clj` (`defdirectives`,
around line 1533) has no `\P`, `\E` or `\G` entry, and
`format-cardinal-english` / `format-ordinal-english` (around line 1195) are
stubs. The code comment calls English `~R` a documented residual, but
`known-divergences.edn` has no entry for any of these. They can be ported from
Clojure's `src/clj/clojure/pprint/cl_format.clj` (EPL, like the rest of this
file's port). `~P` alone is about fifteen lines. `clojure.pprint` is one of the
seed-embedded namespaces, so a fix needs `make remint`.

History: #193 ported cl-format without `~R`, `~P`, `~E` or `~G`; #343 added
`~R`'s radix and roman forms and left English as the residual.

Red corpus row (expected value from JVM Clojure 1.12.4):

```clojure
{:suite "pprint / cl-format" :label "~P, ~E, ~G and English ~R" :expected "[\"2 items\" \"1.235E+4\" \"forty-two\" \"third\"]" :actual "(do (require 'clojure.pprint) [(clojure.pprint/cl-format nil \"~d item~:p\" 2) (clojure.pprint/cl-format nil \"~,3e\" 12345.6789) (clojure.pprint/cl-format nil \"~r\" 42) (clojure.pprint/cl-format nil \"~:r\" 3)])" :portability :common}
```
