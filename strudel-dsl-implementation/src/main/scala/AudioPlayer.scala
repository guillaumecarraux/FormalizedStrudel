import java.io.File
import scala.sys.process.*

object AudioPlayer:

  def sampleFile(sound: Sound): File =
    sound match
      case Sound.BD => new File("samples/bd.wav")
      case Sound.SN => new File("samples/sn.wav")
      case Sound.HH => new File("samples/hh.wav")

  def save(
    events: List[Event],
    output: File = new File("output.wav"),
    secondsPerUnit: Double = 1.0
  ): Unit =

    require(events.nonEmpty, "No events to render")
    require(secondsPerUnit > 0)

    val inputs = events.flatMap(e =>
      Seq("-i", sampleFile(e.sound).getPath)
    )

    val delays = events.zipWithIndex.map { (e, i) =>
      val ms = math.round(e.start * secondsPerUnit * 1000)
      // adelay adds silence before each sample so it starts at the correct event time
      s"[$i:a]adelay=${ms}:all=1[a$i]"
    }

    val tracks = events.indices.map(i => s"[a$i]").mkString
    val mix =
      // amix combines all the samples into a single audio stream, including overlapping sounds
      // alimiter limits excessive peaks when several samples overlap
      s"${tracks}amix=inputs=${events.length}:duration=longest:normalize=0,alimiter=limit=0.95[out]"

    val command =
      // ffmpeg writes the result to output.wav
      Seq("ffmpeg", "-y", "-loglevel", "error") ++
      inputs ++
      Seq("-filter_complex", (delays :+ mix).mkString(";"),
          "-map", "[out]", "-c:a", "pcm_s16le", output.getPath)

    require(Process(command).! == 0, "FFmpeg failed")
