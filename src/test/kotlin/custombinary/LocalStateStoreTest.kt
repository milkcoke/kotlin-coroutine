package custombinary

import custombinary.cache.DedupBitmapContainer
import custombinary.cache.DedupCache
import custombinary.cache.DedupLRUCache
import custombinary.cache.RangeBitmapContainer
import custombinary.statestore.LocalStateStore
import org.assertj.core.api.Assertions.assertThat
import org.assertj.core.api.Assertions.assertThatCode
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import java.nio.file.Files
import java.nio.file.Path
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicReference

class LocalStateStoreTest {

  @TempDir
  lateinit var tempDir: Path

  @DisplayName("Success to save snapshot")
  @Test
  fun saveSnapshot() {
    // given
    val dedupCache: DedupCache = DedupLRUCache()
    dedupCache.put("A", DedupBitmapContainer(RangeBitmapContainer(64)))
    dedupCache.put("B", DedupBitmapContainer(RangeBitmapContainer(64)))
    val stateStore = LocalStateStore(
      cache = dedupCache,
      baseDir = tempDir
    )

    // when
    stateStore.saveSnapshot()
    // then
    assertThat(Files.exists(tempDir.resolve(LocalStateStore.SNAPSHOT))).isTrue
    assertThat(Files.exists(tempDir.resolve(LocalStateStore.SNAPSHOT_TMP))).isFalse
    assertThat(Files.size(tempDir.resolve(LocalStateStore.SNAPSHOT))).isGreaterThan(0)
  }

  @DisplayName("saveSnapshot never throws while the cache is mutated concurrently")
  @Test
  fun saveSnapshotUnderConcurrentMutation() {
    // given: a cache whose bitmaps grow (reallocate) as bits are added
    val range = 1 shl 16
    val dedupCache: DedupCache = DedupLRUCache()
    repeat(200) { i -> dedupCache.put("key-$i", DedupBitmapContainer(RangeBitmapContainer(range))) }
    val stateStore = LocalStateStore(cache = dedupCache, baseDir = tempDir)

    val stop = AtomicBoolean(false)
    val mutatorError = AtomicReference<Throwable?>(null)
    val mutators = (0 until 4).map { t ->
      Thread {
        try {
          var seq = 0L
          while (!stop.get()) {
            // mutate an existing container's bitmap (races with serialize)
            dedupCache.getIfPresent("key-${(seq % 200).toInt()}")?.set(seq % range)
            // and grow the map (races with weakly-consistent iteration)
            dedupCache.put("new-$t-$seq", DedupBitmapContainer(RangeBitmapContainer(range)).set(seq % range))
            seq++
          }
        } catch (e: Throwable) {
          mutatorError.set(e)
        }
      }.apply { start() }
    }

    // when / then: repeated snapshots while writers hammer the cache
    try {
      repeat(50) {
        assertThatCode { stateStore.saveSnapshot() }.doesNotThrowAnyException()
      }
    } finally {
      stop.set(true)
      mutators.forEach { it.join() }
    }

    assertThat(mutatorError.get()).isNull()
    assertThat(Files.size(tempDir.resolve(LocalStateStore.SNAPSHOT))).isGreaterThan(0)
  }

  @Test
  fun loadSnapshot() {
  }

  @Test
  fun saveCheckPoint() {
  }

  @Test
  fun loadCheckPoint() {
  }

}
