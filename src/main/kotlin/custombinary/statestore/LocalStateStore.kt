package custombinary.statestore

import custombinary.cache.DedupCache
import java.io.BufferedOutputStream
import java.io.DataOutputStream
import java.nio.charset.StandardCharsets
import java.nio.file.Files
import java.nio.file.Path
import java.nio.file.StandardCopyOption

/**
 * Save snapshot and checkpoint files to local file system
 */
class LocalStateStore(
  private val cache: DedupCache,
  private val baseDir: Path
): StateStore {
  /**
   * Save the dedup cache as a custom binary snapshot under [baseDir]:
   *   ├── dedup.snapshot       - 비트맵 스냅샷 (바이너리)
   *   ├── dedup.snapshot.tmp   - 쓰기 중 임시파일
   *   └── checkpoint.json      - Dedup Store offset 메타데이터
   *
   * Binary format (big-endian):
   *   4 bytes : version
   *   8 bytes : entry count
   *   [per entry] 4: key len | N: key (UTF-8) | 8: modifiedTimestamp | 4: bitmap len | N: bitmap bytes
   *
   * Blocking I/O — the caller dispatches it onto a background (Dispatchers.IO) scope.
   * Iteration is weakly consistent and lock-free, so the dedup hot path is never blocked.
   */
  override fun saveSnapshot() {
    Files.createDirectories(baseDir)

    val tmp = baseDir.resolve(SNAPSHOT_TMP)
    val target = baseDir.resolve(SNAPSHOT)

    val entries = cache.entries()
    DataOutputStream(BufferedOutputStream(Files.newOutputStream(tmp), BUFFER_SIZE)).use { out ->
      out.writeInt(VERSION)
      out.writeLong(entries.size.toLong())
      entries.forEach { (key, container) ->
        val keyBytes = key.toByteArray(StandardCharsets.UTF_8)
        out.writeInt(keyBytes.size)
        out.write(keyBytes)
        out.writeLong(container.modifiedTimestamp)
        val bitmapBytes = container.bitmapToBytes()
        out.writeInt(bitmapBytes.size)
        out.write(bitmapBytes)
      }
    }

    // Atomic rename within the same dir: a reader sees either the old snapshot or the complete new one.
    // No fsync — the snapshot is a startup optimization, rebuildable from the Kafka dedup-store topic.
    Files.move(
      tmp,
      target,
      StandardCopyOption.ATOMIC_MOVE,
      StandardCopyOption.REPLACE_EXISTING
    )
  }

  override fun loadSnapshot() {
    TODO("Not yet implemented")
  }

  override fun saveCheckPoint(checkpoint: DedupStoreCheckpoint) {
    TODO("Not yet implemented")
  }

  override fun loadCheckPoint(): DedupStoreCheckpoint {
    TODO("Not yet implemented")
  }

  companion object {
    const val SNAPSHOT = "dedup.snapshot"
    const val SNAPSHOT_TMP = "dedup.snapshot.tmp"
    const val VERSION = 1
    const val BUFFER_SIZE = 1 shl 20 // 1 MiB: coalesce the many small writes into few syscalls
  }
}
