branch: fix/regex-refuse-G
title: Refuse \G in a regex instead of matching the letter G

`\G` anchors at the end of the previous match. The syntax validator accepted it, but the translator had no arm for it, so it fell through to the literal letter:

```clojure
(re-find #"\G" "G")       ; JVM ""        jolt main "G"
(re-seq #"\G\d" "12a3")   ; JVM ("1" "2") jolt main nil
```

An irregex anchor sees the region origin, not where each find began, so there is no faithful translation. `re-pattern` now throws a PatternSyntaxException that says `\G` is unsupported, as it does for `\X` and `\N{...}`: the same mechanism, message shape and caret position. The divergence is recorded in `known-divergences.edn` as `:restrictive`. Nothing in the repo, the vendored libraries or the test suites uses `\G` in a pattern. A follow-up issue tracks real support.

Tests: two regex-syntax vectors and the registry entry's `:check`, all red on main. `make regexsyntax` (486/486), `make documented` (123/123), `make corpus` and the regex anchor, matcher, replace, backtrack and DFA gates pass.
