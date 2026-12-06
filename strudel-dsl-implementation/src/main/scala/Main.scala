import fastparse.*
import java.nio.file.{Files, Path}
import java.io.File
import scala.util.control.NonFatal

object Main:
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

        // TODO: just sorted events by start time here
        val events = Interpreter.eval(ast).sortBy(_.start)

        println(s"Duration: ${Interpreter.duration(ast)}")
        println("Events:")
        events.foreach(println)

        // Make and save the mp3 sound file corresponding to the list of events
        if events.nonEmpty then
          // get the name of the .strudel file without the suffix (to name the output .wav file the same)
          val inputFile = new File(args(0))
          val name = inputFile.getName.stripSuffix(".strudel")

          val outputDir = new File("outputs")
          outputDir.mkdirs()

          AudioPlayer.save(events, new File(outputDir, s"$name.wav"))

      case failure: Parsed.Failure =>
        Console.err.println(s"Parsing failed: ${failure.trace().longMsg}")
        sys.exit(1)
