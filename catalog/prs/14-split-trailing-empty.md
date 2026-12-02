branch: fix/split-trailing-empty
title: Follow Pattern.split for a zero-width match at the end of input

`Pattern.split` adds the text after its last match as the final part, even when it is empty, so a negative limit keeps it:

```clojure
[(clojure.string/split "abc" #"" -1) (clojure.string/split "a/b" #"x*" -1)]
;; JVM: [["a" "b" "c" ""] ["a" "/" "b" ""]]
;; jolt main: [["a" "b" "c"] ["a" "/" "b"]]
```

`re-split` returned when a zero-width match sat at the end of input, before adding that part, and a non-empty match ending there lost it the same way.

`re-split` is now `Pattern.split`'s loop: each find adds the text since the previous match's end, a zero-width match at the very start adds nothing, a find after an empty match starts one past it (#940), the limit-th part is the rest of the input, and no match at all answers the input whole. A limit of zero or below is no limit, and `clojure.string/split`'s trailing-empty trim for limit 0 is unchanged.

Checked against the JDK over 44 patterns, 22 strings and 7 limits; everything agrees except patterns using `\b` and `\B`, whose word definition differs (filed separately).

Tests: one corpus row with eight cases (JVM-sourced), red on main. `make corpus` and the regex matcher and replace gates pass.
