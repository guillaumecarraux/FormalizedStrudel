# Formalized Strudel

Formalized Strudel is a small music DSL inspired by Strudel. The project combines a Scala implementation and a formalization in Rocq.

## Proofs

The Rocq proofs compare a pattern's denotational meaning with the events produced by an operational scheduler.

- `Beat.v` defines Beats and proves that nested beats and sublists produce the same events through the denotational and operational definitions.

The main result from this file is `beatSound`: it proves that operational and denotational semantics are equivalent

- `Pattern.v` proves the same correspondence for patterns, including fast, delay, concatenation, stacking, and looping of patterns, including beats.

Building on the previous file, `patternSound` proves equivalence of the operational and denotational semantics on patterns. This is the main result of this Rocq proof.

From the repository root, compile the proofs with:

```bash
make compile
```

The project was built with Rocq 9.3.0.

## Scala implementation

More information about the Scala DSL, parser, interpreter, audio generation, and running the project is available in the [Scala implementation README](strudel-dsl-implementation/README.md).

