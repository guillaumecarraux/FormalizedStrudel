## Compilation
From the repository root, run `make` to compile the proofs with Rocq Prover, version 9.3.0.

## Purpose
`Beat.v` formalizes the beat for our music-DSL. It defines it using a denotational semantics and an operational scheduler. They are proven to produce the same result by the `beatSound` theorem.
