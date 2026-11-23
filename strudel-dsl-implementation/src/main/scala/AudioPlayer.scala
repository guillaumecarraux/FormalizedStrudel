import javax.sound.sampled.AudioSystem
import java.io.File
import java.util.concurrent.TimeUnit

object AudioPlayer:

  def sampleFile(sound: Sound): File =
    sound match
      case Sound.BD => new File("samples/bd.wav")
      case Sound.SN => new File("samples/sn.wav")
      case Sound.HH => new File("samples/hh.wav")

  def play(
    events: List[Event],
    secondsPerUnit: Double = 1.0
  ): Unit =

    // Load the audio before starting the clock.
    // One clip per event allows overlapping sounds.
    val prepared = events.sortBy(_.start).map { event =>
      val stream =
        AudioSystem.getAudioInputStream(sampleFile(event.sound))

      try
        val clip = AudioSystem.getClip()
        clip.open(stream)
        (event, clip)
      finally
        stream.close()
    }

    try
      // Thread.sleep(300)
      val startTime = System.nanoTime()

      for (event, clip) <- prepared do
        val targetTime =
          startTime +
          (event.start * secondsPerUnit * 1e9).toLong

        val waitNanos = targetTime - System.nanoTime()

        if waitNanos > 0 then
          TimeUnit.NANOSECONDS.sleep(waitNanos)

        clip.start()

      // Allow the last samples to finish playing.
      val endTime = prepared.map { (event, clip) =>
        startTime +
        (event.start * secondsPerUnit * 1e9).toLong +
        clip.getMicrosecondLength * 1000L
      }.maxOption.getOrElse(startTime)

      val remaining = endTime + TimeUnit.MILLISECONDS.toNanos(500) - System.nanoTime()
      if remaining > 0 then
        TimeUnit.NANOSECONDS.sleep(remaining)

    finally
      prepared.foreach { (_, clip) => clip.close() }
