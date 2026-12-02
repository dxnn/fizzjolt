branch: fix/bit-index-mask
title: Mask the bit index of bit-set, bit-clear, bit-flip and bit-test

The JVM computes these with `1L << n`, which takes `n` mod 64:

```clojure
[(bit-set 0 64) (bit-test 1 64) (bit-set 0 -1)]
;; JVM: [1 true -9223372036854775808]
;; jolt main: [0 false] then bitwise-arithmetic-shift-left: -1 is not a nonnegative exact integer
```

`bit-mask` shifted by the raw index. It now uses `shift-mask`, which `bit-shift-left` and `bit-shift-right` already use for their counts. Operands are still limited to the signed 64-bit range, so this is the JVM's arithmetic exactly.

Tests: two corpus rows (JVM-sourced), red on main. `make corpus` passes.
