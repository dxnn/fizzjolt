branch: fix/reduce-kv-object-fallback
title: Reduce any other collection's map entries in reduce-kv

`clojure.core` extends `IKVReduce` to `Object` with a plain reduce that casts each element to `Map$Entry`. jolt threw instead:

```clojure
[(reduce-kv (fn [a k v] (conj a k v)) [] (seq {:a 1 :b 2})) (reduce-kv (fn [a k v] a) 0 ()) (update-vals () str)]
;; JVM: [[:a 1 :b 2] 0 {}]
;; jolt main: No implementation of method: :kv-reduce of protocol: #'clojure.core.protocols/IKVReduce found for class: clojure.lang.PersistentArrayMap$Seq
```

The fallback now reduces the collection's elements: a map entry (or a host `Map$Entry`) supplies the key and value, a `reduced` step stops the walk, and any other element is the JVM's ClassCastException for the cast. An empty collection answers `init`, so `update-vals` and `update-keys` of `()` are `{}`.

Tests: one corpus row with six cases (JVM-sourced), red on main. `make corpus` passes.
