title: ^[...] reads as :tag instead of Clojure 1.12's :param-tags

Clojure 1.12 reads a vector in metadata-shorthand position as `:param-tags`:
`^[String] x` is `x` with `{:param-tags [String]}`. jolt reads it as
`{:tag [String]}`.

```clojure
(meta (read-string "^[String] x"))       ; JVM {:param-tags [String]}       jolt {:tag [String]}
(meta (read-string "^[long String] x"))  ; JVM {:param-tags [long String]}  jolt {:tag [long String]}
```

jolt does implement the 1.12 behaviour itself: `(let [f ^[long] Math/abs] (f -3))`
picks the `long` overload. It finds the vector under `:tag`. So evaluation is
right and only the metadata differs, but it is visible: a macro or tool that
reads `:param-tags` finds nothing, and one that reads `:tag` expecting a symbol
or class (to resolve a type hint, say) is handed a vector.

Where: `rdr-meta-map` (`host/chez/reader.ss:767`, the `else` arm), plus every
consumer in the compiler that looks for the vector under `:tag`. The reader is
seed-embedded, so a change needs `make remint`.

Red corpus row (expected value from JVM Clojure 1.12.4):

```clojure
{:suite "reader / metadata" :label "^[...] reads as :param-tags" :expected "\"[{:param-tags [String]} {:param-tags [long String]}]\"" :actual "(pr-str [(meta (read-string \"^[String] x\")) (meta (read-string \"^[long String] x\"))])" :portability :common}
```
