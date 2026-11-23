// Check that the AST matches our defined syntax

class ParserSuite extends munit.FunSuite:

  // Helper to parse a program and return its AST.
  def parseProgram(input: String): Pattern =
    fastparse.parse(input, Parser.root(using _)) match
      case fastparse.Parsed.Success(ast, _) => ast
      case failure: fastparse.Parsed.Failure =>
        fail(failure.trace().longMsg)

  test("Parse a single sound"):
    val result = parseProgram("sound(bd)")

    assertEquals(
      result,
      Pattern.SoundPattern(Beat.Single(Sound.BD))
    )

  test("Parse nested beat sequences"):
    val result = parseProgram("sound([bd [sn hh] ~])")

    val expected = Pattern.SoundPattern(
      Beat.Sublist(List(
        Beat.Single(Sound.BD),
        Beat.Sublist(List(
          Beat.Single(Sound.SN),
          Beat.Single(Sound.HH)
        )),
        Beat.Silence
      ))
    )

    assertEquals(result, expected)

  test("Reject invalid patterns"):
    val result =
      fastparse.parse("fast(sound(bd))", Parser.root(using _))

    assert(result.isInstanceOf[fastparse.Parsed.Failure])

  // TODO: Maybe add tests for every operator, including recursive combinations
  // TODO: Test that 'fast(sound(bd), 0)' is rejected
  // TODO: Test parsing // and /* ... */ comments
