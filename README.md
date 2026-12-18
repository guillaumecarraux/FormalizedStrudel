# Formalized Strudel

Formalized Strudel is a small music DSL inspired by Strudel. The project combines a Scala implementation and a formalization in Rocq.

## Proofs

The Rocq proofs compare a pattern's denotational meaning with the events produced by an operational scheduler.

- `Beat.v` defines Beats and proves that nested beats and sublists produce the same events through the denotational and operational definitions.
- `Pattern.v` proves the same correspondence for patterns, including fast, delay, concatenation, stacking, and looping.

From the repository root, compile the proofs with:

```bash
make compile
```

## Scala implementation

More information about the Scala DSL, parser, interpreter, audio generation, and running the project is available in the [Scala implementation README](strudel-dsl-implementation/README.md).

