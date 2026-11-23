class InterpreterSuite extends munit.FunSuite:

  def sound(s: Sound): Pattern =
    Pattern.SoundPattern(Beat.Single(s))

  test("Fast divides event times and duration"):
    val p = Pattern.Fast(sound(Sound.BD), 2.0)

    assertEquals(
      Interpreter.eval(p),
      List(Event(Sound.BD, 0.0, 0.5))
    )

    assertEquals(Interpreter.duration(p), 0.5)

  test("Cat respects trailing silence"):
    val p = Pattern.Cat(
      Pattern.SoundPattern(
        Beat.Sublist(List(
          Beat.Single(Sound.BD),
          Beat.Silence
        ))
      ),
      sound(Sound.SN)
    )

    assertEquals(
      Interpreter.eval(p),
      List(
        Event(Sound.BD, 0.0, 0.5),
        Event(Sound.SN, 1.0, 1.0)
      )
    )

  test("Loop zero times produces no events"):
    val p = Pattern.Loop(sound(Sound.BD), 0)

    assertEquals(Interpreter.eval(p), List.empty[Event])
    assertEquals(Interpreter.duration(p), 0.0)

  test("Stack produces simultaneous events"):
    val p = Pattern.Stack(
      sound(Sound.BD),
      sound(Sound.SN)
    )

    assertEquals(
      Interpreter.eval(p),
      List(
        Event(Sound.BD, 0.0, 1.0),
        Event(Sound.SN, 0.0, 1.0)
      )
    )
