import fastparse.*
import java.nio.file.{Files, Path}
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

        println("Playing...")
        AudioPlayer.play(events)

      case failure: Parsed.Failure =>
        Console.err.println(s"Parsing failed: ${failure.trace().longMsg}")
        sys.exit(1)
