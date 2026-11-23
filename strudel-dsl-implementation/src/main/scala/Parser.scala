// FastParse rules that transform text into an AST.

import fastparse.*
// So that .strudel files can contain comments using // or /* ... */ (like in Scala):
import fastparse.ScalaWhitespace.*

object Parser:

  // Atomic beats: bd, sn, hh, ~
  def atomicBeat[$: P]: P[Beat] =
    P(StringIn("bd", "sn", "hh", "~").!).map {
      case "bd" => Beat.Single(Sound.BD)
      case "sn" => Beat.Single(Sound.SN)
      case "hh" => Beat.Single(Sound.HH)
      case "~"  => Beat.Silence
    }

  // Beat sequences: [b1 b2 ... bk]
  def sublist[$: P]: P[Beat] =
    // TODO: accepts []. Should use 'beat.rep(1)' if we want to require at least one beat instead
    P("[" ~ beat.rep ~ "]")
      .map(beats => Beat.Sublist(beats.toList))

  // A beat is either atomic or a sequence
  def beat[$: P]: P[Beat] =
    P(sublist | atomicBeat)

  def sound[$: P]: P[Pattern] =
    P("sound(" ~ beat ~ ")")
      .map(b => Pattern.SoundPattern(b))
 
  // This recognizes positive decimal literals such as 2, 0.5, 12.75, and 0
  // (to parse the f argument of fast(p, f)).
  // It does not recognize negative numbers.
  def number[$: P]: P[Double] =
    P(
      (CharsWhileIn("0-9", 1) ~
        ("." ~ CharsWhileIn("0-9", 1)).?).!
    ).map(_.toDouble)

  def positiveNumber[$: P]: P[Double] =
    // If the condition of filter is false, parsing fails
    P(number.filter(_ > 0))

  // Recognizes integers
  // (to parse the n argument of loop(p, n)).
  // It does not recognize negative numbers.
  def natural[$: P]: P[Int] =
    P(CharsWhileIn("0-9", 1).!).map(_.toInt)

  def fast[$: P]: P[Pattern] =
    P("fast(" ~ pattern ~ "," ~ positiveNumber ~ ")")
      .map { case (p, f) => Pattern.Fast(p, f) }

  def slow[$: P]: P[Pattern] =
    P("slow(" ~ pattern ~ "," ~ positiveNumber ~ ")")
      .map { case (p, f) => Pattern.Slow(p, f) }

  def delay[$: P]: P[Pattern] =
    P("delay(" ~ pattern ~ "," ~ number ~ ")")
      .map { case (p, d) => Pattern.Delay(p, d) }

  def cat[$: P]: P[Pattern] =
    P("cat(" ~ pattern ~ "," ~ pattern ~ ")")
      .map { case (p1, p2) => Pattern.Cat(p1, p2) }

  def stack[$: P]: P[Pattern] =
    P("stack(" ~ pattern ~ "," ~ pattern ~ ")")
      .map { case (p1, p2) => Pattern.Stack(p1, p2) }

  def loop[$: P]: P[Pattern] =
    P("loop(" ~ pattern ~ "," ~ natural ~ ")")
      .map { case (p, n) => Pattern.Loop(p, n) }

  def pattern[$: P]: P[Pattern] =
    // "try to parse a fast expression or a sound expression or ..."
    P(fast | slow | delay | cat | stack | loop | sound)

  // Entry point of the parser.
  def root[$: P]: P[Pattern] =
    // What the parser should recognize.
    // ~ is FastParse's sequencing operator: parse 'Pass', then 'pattern', then 'End'.
    // (Added 'Pass' to skip comments at the beginning of a file)
    P(Pass ~ pattern ~ End)
