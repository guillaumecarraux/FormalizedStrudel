# Strudel-like DSL

Implementation in **Scala 3**, using FastParse for parsing and Java Sound for audio playback.

## 1. Workflow

A source program is parsed into an Abstract Syntax Tree (AST), which is then evaluated by the interpreter to produce a set of sound events. Finally, the audio player schedules and plays the corresponding WAV samples.

```mermaid
flowchart LR
    A["Source program (.strudel)"] --> B["Parser (FastParse)"]
    B --> C["Abstract Syntax Tree (AST)"]
    C --> D["Interpreter"]
    D --> E["List of Events (sound, start, duration)"]
    E --> F["Audio Player (Java Sound)"]
    G["WAV samples (bd, sn, hh)"] --> F
    F --> H["Audio output"]
```

## 2. Language syntax

The language syntax of our DSL is as specified in Check-in 1. Additionally, comments can be included using `//` or `/* ... */`.

## 3. Requirements

The project uses the following:

- Java JDK 21
- sbt 1.12.11

Scala 3 and FastParse dependencies are downloaded automatically by sbt, according to `build.sbt`.

## 4. Running a program

From the project root directory, run:

```bash
sbt "run examples/basic-rock-beat.strudel"
```

Alternatively, start an interactive sbt session:

```bash
sbt
```

Then execute:

```text
run examples/basic-rock-beat.strudel
```

## 5. Interpreter

The interpreter implements the language's denotational semantics we defined in Check-in 1.

## 6. Audio playback

Audio playback is implemented using Java Sound (`javax.sound.sampled`).

Events are scheduled according to their starting times.

<!--
The player uses the WAV sample's given playback length
rather than cutting it down to the event's duration.
-->
<!--
TODO: Should we speed up the samples instead?
I think not because 1 sound isn't expected to take 1 whole time period...
-->

## 7. Testing

Automated tests can be run using:

```bash
sbt test
```
