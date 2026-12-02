title: Support \G in regexes (now refused)

The `fix/regex-refuse-G` PR makes `re-pattern` refuse `\G` with a
PatternSyntaxException, as it refuses `\X` and `\N{...}`. Before that, `\G`
silently matched the letter G. This issue tracks real support.

`\G` matches at the end of the previous match, or at the region start for a
matcher's first find. It is mostly used for tokenizers that call `.find`
repeatedly and must not skip input:

```clojure
(re-seq #"\G\d" "12a3")                                   ; JVM ("1" "2")
(let [m (re-matcher #"\Ga" "aab")] [(re-find m) (re-find m) (re-find m)])  ; JVM ["a" "a" nil]
```

Why it is not a translation: an irregex anchor procedure gets
`(cnk init src str i end matches fail)`, where `init` is the region origin
(`matcher-src!`, `host/chez/regex.ss`) and not the position the current find
started from (`i` in `matcher-search!`). An anchor at the search start would need
that position threaded to it, for instance through a per-search parameter that
`matcher-search!` and the other `irregex-search` entry points set. vendor
irregex's own docs say `\G` is unsupported.

Red row: the `:restrictive` entry in `known-divergences.edn` added by the
refusal PR, which flips once support lands, plus this corpus row (JVM 1.12.4):

```clojure
{:suite "regex / anchors" :label "\\G anchors at the end of the previous match" :expected "[\"\" [\"1\" \"2\"] [\"a\" \"a\" nil]]" :actual "[(re-find #\"\\G\" \"G\") (re-seq #\"\\G\\d\" \"12a3\") (let [m (re-matcher #\"\\Ga\" \"aab\")] [(re-find m) (re-find m) (re-find m)])]" :portability :common}
```
