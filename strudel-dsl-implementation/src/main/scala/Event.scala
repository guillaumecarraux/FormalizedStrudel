case class Event(
  sound: Sound,
  start: Double,
  duration: Double
):
  override def toString: String = f"Event($sound, $start%.3f, $duration%.3f)"
