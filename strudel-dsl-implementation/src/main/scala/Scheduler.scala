// Evaluate the parsed AST using the OPERATIONAL semantics.

object Scheduler:

    // One pending task (pattern to be evaluated & timing information)
    private case class Work(pattern: Pattern, start: Double, scale: Double)

    // Current state of the scheduler ((W, T) in Rocq)
    private case class Configuration(
        patPW: List[Work],    // Pending work (patterns that still need to be processed)
        schedule: List[Event] // Already processed sound events
    )

    private case class BeatWork(beat: Beat, start: Double, duration: Double)

    private case class BeatConfiguration(
        pendingWork: List[BeatWork],
        schedule: List[Event]
    )


    private def children(beats: List[Beat], start: Double, duration: Double): List[BeatWork] =
        beats match
            case Nil => Nil
            case b :: bs => BeatWork(b, start, duration) :: children(bs, start + duration, duration)


    private def merge_ev(a: List[Event], b: List[Event]): List[Event] =
        a match
            case Nil => b
            case head :: tail =>
                def loop(bs: List[Event]): List[Event] =
                    bs match
                        case Nil => a
                        case bHead :: bTail =>
                            if bHead.start <= head.start then
                                head :: merge_ev(tail, bs)
                            else
                                bHead :: loop(bTail)
                loop(b)


    private def step(state: BeatConfiguration): BeatConfiguration =
        // process the next first pending item
        val pw = state.pendingWork
        val schedule = state.schedule

        pw match
            // No pending work: final configuration
            case Nil => state

            // StepSilence
            case BeatWork(Beat.Silence, _, _) :: pws =>
                // just remove the silent beat from the pending work list
                BeatConfiguration(pws, schedule)

            // StepSound
            case BeatWork(Beat.Single(sound), start, duration) :: pws =>
                // single sound: add the corresponding Event to the schedule
                BeatConfiguration(pws, Event(sound, start, duration) :: schedule)

            // StepSub
            case BeatWork(Beat.Sublist(beats), start, duration) :: pws =>
                // sequence of sounds: add all children of sublist to worklist
                val workToPrepend = if beats.isEmpty then Nil else children(beats, start, duration / beats.length)
                BeatConfiguration(workToPrepend ++ pws, schedule)


    @annotation.tailrec
    private def step_star(state: BeatConfiguration): BeatConfiguration =
        state match
            case BeatConfiguration(Nil, _) => state
            case _ => step_star(step(state))


    // Do one pattern-level operational transition
    // (function corresponding to the step_p RELATION in Rocq)
    private def step_p(state: Configuration): Configuration =
        val patPW = state.patPW
        val schedule = state.schedule

        patPW match
            case Nil => state

            // PBeat
            case Work(Pattern.SoundPattern(beat), start, scale) :: pws =>
                val beat_val = step_star(BeatConfiguration(BeatWork(beat, start, scale) :: Nil, schedule)).schedule
                Configuration(pws, beat_val)

            // PFast
            case Work(Pattern.Fast(pattern, f), st, sc) :: pws => // f is the scaling factor
                Configuration(Work(pattern, st, sc / f) :: pws, schedule)

            // PDelay
            case Work(Pattern.Delay(pattern, d), st, sc) :: pws =>
                Configuration(Work(pattern, st + sc * d, sc) :: pws, schedule)

            // PCat
            case Work(Pattern.Cat(p1, p2), st, sc) :: pws =>
                Configuration(Work(p1, st, sc) :: Work(p2, st + sc * Utils.duration(p1), sc) :: pws, schedule)

            // PStack
            case Work(Pattern.Stack(p1, p2), start, scale) :: pws =>
                // eval both to termination, starting with an empty schedule
                val p1_val = step_p_star(Configuration(List(Work(p1, start, scale)), Nil)).schedule
                val p2_val = step_p_star(Configuration(List(Work(p2, start, scale)), Nil)).schedule
                // merge the resulting schedules
                Configuration(pws, merge_ev(p1_val, p2_val) ++ schedule)

            // PLoopNil
            case Work(Pattern.Loop(pattern, 0), start, scale) :: pws =>
                Configuration(pws, schedule)

            // PLoop
            case Work(Pattern.Loop(pattern, n), st, sc) :: pws =>
                Configuration(
                    Work(pattern, st, sc)
                        :: Work(Pattern.Loop(pattern, n - 1), st + sc * Utils.duration(pattern), sc)
                        :: pws,
                    schedule
                )

            // Slow: not in the previous Rocq formalization
            case Work(Pattern.Slow(pattern, factor), st, sc) :: pws =>
                Configuration(Work(pattern, st, sc * factor) :: pws, schedule)


    // Step until there is no more pending work (step_p*)
    @annotation.tailrec
    private def step_p_star(state: Configuration): Configuration =
        state match
            case Configuration(Nil, _) => state // no more pending work
            case _ => step_p_star(step_p(state))


    // Apply transitions until the worklist is empty
    def schedule(pattern: Pattern): List[Event] =
        val initial_config = Configuration(Work(pattern, 0.0, 1.0) :: Nil, Nil);
        step_p_star(initial_config).schedule
