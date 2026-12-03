# fizzjolt

Differential fuzzing of [jolt](https://github.com/jolt-lang/jolt) against JVM
Clojure. Forms are generated from a seed, evaluated on both runtimes, and every
form whose results differ is recorded, classified, and shrunk to a small
reproduction.

## How it works

1. **Generate** (`src/fizzjolt/gen.clj`). A form is built as data from a kind
   (`:num`, `:str`, `:coll`, `:xform`, …): a literal from the kind's pool, or a
   call from a catalog of about 400 signatures whose result has that kind, so
   most forms are well typed. The pools hold the awkward values: `-0.0`, NaN,
   the long and fixnum boundaries, BigDecimals at several scales, ratios,
   floats, quoted and Unicode strings, metadata, sorted collections, records.
   Templates cover what random composition rarely lands on: transducers that
   stop early, `format` and `cl-format` directives, regexes, printing under the
   print vars, read round trips, destructuring, sorted collections, metadata
   through collection ops, equality and hashing of related values, BigDecimal
   under `with-precision`, hash iteration order, transients, arrays,
   exceptions, reference types, hierarchies and protocols. No form can
   allocate without bound or hang on its own: infinite sources only appear
   under `take`.
2. **Run** (`runner/runner.clj`, `src/fizzjolt/exec.clj`). The same runner file
   runs on both runtimes. It evaluates each form and prints one canonical
   rendering per line, flushed as it goes. The rendering keeps what a program
   can observe and drops what is incidental (identity hashes, which integer
   class holds a value). A watchdog kills a process that stalls, records the
   form as a hang, and resumes after it.
3. **Compare** (`src/fizzjolt/compare.clj`). Results are normalized and
   bucketed: `value` (both answered, differently), `jolt-throws`, `jolt-hang`,
   `jolt-crash` (high severity), and `jvm-throws` (jolt's documented
   permissive superset), `throw-class`, `ulp`, `jvm-hang` (low). Divergences
   jolt documents in `test/conformance/known-divergences.edn` are matched by
   rules that cite the entry, and counted rather than reported. Divergences
   already filed are matched by `known` rules.
4. **Shrink** (`src/fizzjolt/shrink.clj`). Each round proposes every one-step
   reduction (hoist a subform, replace one with a child or a literal, drop an
   argument or element, simplify a number or string), runs them as one batch,
   and keeps the smallest that still diverges the same way.

## Use

Needs babashka, a JDK with Clojure 1.12 jars in `~/.m2`, and a jolt binary.

```sh
bb fuzz :seed 1 :batches 40 :size 500 :parallel 4 :out out/run-1
bb reclassify :out out/run-1    # re-apply edited rules without re-running
bb shrink :out out/run-1        # minimal forms for undocumented divergences
bb report :out out/run-1        # out/run-1/catalog.md
bb scripts/show.clj out/run-1   # high-severity divergences, shortest first
bb -cp src scripts/recheck.clj out/recheck out/run-1   # re-run them on a new FUZZ_JOLT
bb test                         # self-tests (runs both runtimes)
```

Paths come from the environment: `FUZZ_JOLT` (default `../tmp/jolt-integ4/jolt`),
`FUZZ_JAVA`, `FUZZ_CLOJURE_CP`, `FUZZ_STALL_MS` (default 10000).

The findings, triaged, are in `catalog/`, and `scripts/publish.sh` pushes the
fix branches and files the PRs and issues upstream.

## License

[Eclipse Public License 2.0](https://www.eclipse.org/legal/epl-2.0/), the
license jolt uses. The text is in `LICENSE`.
