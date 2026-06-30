package custombinary.statestore

import java.time.Instant

data class DedupStoreCheckpoint(
  val version: Int,
  val checkpointTimestamp: Instant,
  val topic: String,
  val offsets: Map<Int, Long>
)
