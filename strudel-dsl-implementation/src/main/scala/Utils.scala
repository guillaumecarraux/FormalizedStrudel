// Function used in both semantics

object Utils:

    // Compute the total duration of a pattern
    def duration(pattern: Pattern): Double =
        pattern match
        case Pattern.SoundPattern(b) =>
            // 1 time unit
            // ( = 1 second in the generated .wav file because
            //   'secondsPerUnit = 1.0' in AudioPlayer.save())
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
