branch: fix/format-s-collections
title: Render a collection in format's %s the way str does

`%s` and `%S` used the scalar renderer, so strings and characters inside a collection lost their quotes:

```clojure
(format "%s" {:k "v"})
;; JVM and jolt's own (str {:k "v"}): "{:k \"v\"}"
;; jolt main: "{:k v}"
```

The JVM's `%s` is the argument's `toString`, which for a collection is its readable form. This is the common `(format "unexpected %s" data)` shape in error and log messages. Both conversions now use `str`'s renderer (`jolt-str-one`). Records, deftypes with their own `toString`, ex-info, map entries and java.util collections were checked to render the same through `format` and `str`, as on the JVM.

Tests: two corpus rows (JVM-sourced), red on main. `make corpus`, `make unit` and the error-report golden files (57 cases) pass.
