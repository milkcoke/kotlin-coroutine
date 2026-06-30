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
