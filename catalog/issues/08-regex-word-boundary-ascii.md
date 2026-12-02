title: \b and \B treat non-ASCII letters as word characters; Java's follow \w

Since JDK 19 (JDK-8264160), Java's `\b` is a boundary between a `\w` and a
`\W` character, and `\w` is `[a-zA-Z_0-9]` unless `UNICODE_CHARACTER_CLASS`
(`(?U)`) is on. jolt's `\w` is ASCII too, but its `\b` and `\B` count any
Unicode letter or digit as a word character, so the two disagree inside one
pattern and with the JVM:

```clojure
[(re-find #"\b\w" "İ007") (re-seq #"\b\w" "ßAbCdEf") (re-find #"\b\w" "ünïcödé")
 (re-find #"\B\w" "éa") (re-find #"\w\b" "aé")]
;; JVM 1.12.4 on JDK 21+: ["0" ("A") "n" nil "a"]
;; jolt main:             [nil nil nil "a" nil]
```

Text with accented letters is where it shows: a `\b`-delimited token search
finds different tokens, and `clojure.string/split` on a pattern with `\b`
splits differently (the `fix/split-trailing-empty` PR's comparison against the
JDK agreed everywhere except `\b` and `\B`).

Where: `parse-escape` (`host/chez/java/regex-translate.ss:1528`) translates
`\b` to irregex's `(or bow eow)` and `\B` to `nwb`, whose word test is
Unicode-aware. An ASCII boundary is expressible as lookarounds,
`(or (: (look-behind ascii-word) (neg-look-ahead ascii-word)) (: (neg-look-behind ascii-word) (look-ahead ascii-word)))`,
but lookbehind takes irregex off its DFA path for every pattern that uses
`\b`, which is common. A `%java-word-boundary` anchor primitive beside the
existing `%java-eol` ones (`jr-anchor-prims?`) would keep the matcher fast;
that is a design call, hence an issue. `(?U)` already has a documented entry in
`known-divergences.edn` and would keep the Unicode behaviour.

Red corpus row (expected value from JVM Clojure 1.12.4, JDK 27):

```clojure
{:suite "regex / word boundary" :label "\\b and \\B use the ASCII word characters \\w does" :expected "[\"0\" [\"A\"] \"n\" nil \"a\"]" :actual "[(re-find #\"\\b\\w\" \"İ007\") (re-seq #\"\\b\\w\" \"ßAbCdEf\") (re-find #\"\\b\\w\" \"ünïcödé\") (re-find #\"\\B\\w\" \"éa\") (re-find #\"\\w\\b\" \"aé\")]" :portability :common}
```
