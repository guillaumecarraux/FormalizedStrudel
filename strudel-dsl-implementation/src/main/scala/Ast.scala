// Abstract syntax tree (AST) that represents valid programs.

enum Sound:
  case BD
  case SN
  case HH

enum Beat:
  case Silence // ~
  case Single(sound: Sound)
  case Sublist(beats: List[Beat])

enum Pattern:
  case SoundPattern(beat: Beat)                 // sound(b)
  case Fast(pattern: Pattern, factor: Double)   // fast(p,f)
  case Slow(pattern: Pattern, factor: Double)   // slow(p,f)
  case Delay(pattern: Pattern, offset: Double)  // delay(p,d)
  case Cat(left: Pattern, right: Pattern)       // cat(p1,p2)
  case Stack(left: Pattern, right: Pattern)     // stack(p1,p2)
  case Loop(pattern: Pattern, repetitions: Int) // loop(p,n)
