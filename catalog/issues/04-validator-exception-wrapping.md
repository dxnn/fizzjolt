title: A validator's checked exception is not wrapped as "Invalid reference state"

`clojure.lang.ARef.validate` lets a `RuntimeException` from the validator pass
through, but wraps any other exception in
`IllegalStateException("Invalid reference state", cause)`. jolt propagates every
exception unchanged, so a `(catch IllegalStateException …)` around a `reset!` or
`swap!` misses a validator that throws a plain `Exception`.

```clojure
(let [ok (atom true)
      a  (atom 1 :validator (fn [_] (or @ok (throw (Exception. "x")))))]
  (reset! ok false)
  (try (reset! a 2) :no-throw
       (catch IllegalStateException e [(ex-message e) (ex-message (ex-cause e))])))
;; JVM:  ["Invalid reference state" "x"]
;; jolt: throws java.lang.Exception "x"
```

Where: `jolt-atom-validate` (`host/chez/atoms.ss:96`), and the same path for
refs, agents and vars if they share it. The fix needs jolt's notion of which
exception classes are unchecked (`RuntimeException` and its subclasses pass
through, everything else is wrapped). A small change, filed as an issue only
because that class test is a modelling question.

Red corpus row (expected value from JVM Clojure 1.12.4):

```clojure
{:suite "refs / validators" :label "a validator's checked exception is wrapped as Invalid reference state" :expected "[\"Invalid reference state\" \"x\"]" :actual "(let [ok (atom true) a (atom 1 :validator (fn [_] (or @ok (throw (Exception. \"x\")))))] (reset! ok false) (try (reset! a 2) :no-throw (catch IllegalStateException e [(ex-message e) (ex-message (ex-cause e))])))" :portability :common}
```
