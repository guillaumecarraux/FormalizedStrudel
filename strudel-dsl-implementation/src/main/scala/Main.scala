import fastparse.*
import java.nio.file.{Files, Path}
import java.io.File
import scala.util.control.NonFatal

object Main:
  private val SECONDS_PER_UNIT = 1.0

  def main(args: Array[String]): Unit =

    if args.length != 1 then
      Console.err.println("Usage: run <filename>\nExample: sbt \"run examples/demo.strudel\"")
      sys.exit(1)

    val input =
      try Files.readString(Path.of(args(0)))
      catch
        case NonFatal(e) =>
          Console.err.println(s"Cannot read file: ${e.getMessage}")
          sys.exit(1)

    parse(input, Parser.root(using _)) match
      case Parsed.Success(ast, _) =>
        println("Parsing successful!")
        println(s"AST: $ast")

        // Check that the schedules from the denotational interpreter and operational scheduler are the same
        val denotational = Interpreter.eval(ast)
        val operational = Scheduler.schedule(ast)
        val equivalent = sameSchedule(denotational, operational)
        println(s"Denotational and operational schedules agree: $equivalent")

        val events = denotational.sortBy(_.start)
        println(s"Duration: ${Utils.duration(ast) * SECONDS_PER_UNIT} seconds")
        println("Events:")
        events.foreach(println)

        // Make and save the mp3 sound file corresponding to the list of events
        if events.nonEmpty then
          // get the name of the .strudel file without the suffix (to name the output .wav file the same)
          val inputFile = new File(args(0))
          val name = inputFile.getName.stripSuffix(".strudel")

          val outputDir = new File("outputs")
          outputDir.mkdirs()

          AudioPlayer.save(events, new File(outputDir, s"$name.wav"), SECONDS_PER_UNIT)

      case failure: Parsed.Failure =>
        Console.err.println(s"Parsing failed: ${failure.trace().longMsg}")
        sys.exit(1)


  private def sameEvent(a: Event, b: Event): Boolean =
    val epsilon = 1e-9 // tolerance
    a.sound == b.sound &&
    math.abs(a.start - b.start) < epsilon &&
    math.abs(a.duration - b.duration) < epsilon

  private def sameSchedule(a: List[Event], b: List[Event]): Boolean =
    if a.length != b.length then false
    else
        val remaining = scala.collection.mutable.ListBuffer.from(b)
        a.forall { event =>
            val index = remaining.indexWhere(e => sameEvent(event, e))
            if index == -1 then false
            else
                remaining.remove(index)
                true
        }
