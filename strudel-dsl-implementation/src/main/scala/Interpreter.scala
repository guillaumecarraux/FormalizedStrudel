// Evaluate the parsed AST using the denotational semantics.

object Interpreter:

  // Shift and scale a list of events
  def linearTransform(events: List[Event], shift: Double, scale: Double): List[Event] =
    events.map { event =>
      Event(
        event.sound,
        shift + scale * event.start,
        scale * event.duration
      )
    }

  // Evaluate a Beat into a list of events using the denotational semantics
  def evalBeat(beat: Beat): List[Event] =
    beat match
      case Beat.Silence =>
        List.empty

      case Beat.Single(sound) =>
        List(Event(sound, 0.0, 1.0))

      // Recursively evaluate the children
      case Beat.Sublist(beats) =>
        val n = beats.length

        // If beats is empty, 'flatMap' returns an empty list without dividing by zero
        beats.zipWithIndex.flatMap { case (b, i) =>
          linearTransform(evalBeat(b), i.toDouble / n, 1.0 / n)
        }

  // Compute the total duration of a pattern
  def duration(pattern: Pattern): Double =
    pattern match
      case Pattern.SoundPattern(b) =>
        1.0

      case Pattern.Fast(p, f) =>
        duration(p) / f

      case Pattern.Slow(p, f) =>
        duration(p) * f

      case Pattern.Delay(p, d) =>
        duration(p) + d

      case Pattern.Cat(p1, p2) =>
        duration(p1) + duration(p2)

      case Pattern.Stack(p1, p2) =>
        math.max(duration(p1), duration(p2))

      case Pattern.Loop(p, n) =>
        n * duration(p)

  // Evaluate a Pattern into a list of events using the denotational semantics
  def eval(pattern: Pattern): List[Event] =
    pattern match
      case Pattern.SoundPattern(b) =>
        evalBeat(b)

      case Pattern.Fast(p, f) =>
        linearTransform(eval(p), 0.0, 1.0 / f)

      case Pattern.Slow(p, f) =>
        linearTransform(eval(p), 0.0, f)

      case Pattern.Delay(p, d) =>
        linearTransform(eval(p), d, 1.0)

      case Pattern.Cat(p1, p2) =>
        eval(p1) ++ linearTransform(eval(p2), duration(p1), 1.0)

      case Pattern.Stack(p1, p2) =>
        eval(p1) ++ eval(p2)

      case Pattern.Loop(p, n) =>
        val events = eval(p)
        val period = duration(p)

        (0 until n).toList.flatMap { i =>
          linearTransform(events, i * period, 1.0)
        }
