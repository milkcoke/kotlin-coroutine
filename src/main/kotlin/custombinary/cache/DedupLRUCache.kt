package custombinary.cache

import io.github.oshai.kotlinlogging.KotlinLogging
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.ConcurrentMap

class DedupLRUCache: DedupCache {
  private val cache : ConcurrentMap<String, DedupBitmapContainer> = ConcurrentHashMap()

  override fun totalKeySize(): Long = cache.size.toLong()

  override fun printStatus() {
    var valueCount = 0L
    cache.values.forEach { valueCount += it.bitmapCardinality() }
    log.info { "${"DedupCacheStatus"} ${"Total key: ${cache.size}, values: $valueCount"}" }
  }

  override fun getIfPresent(key: String): DedupBitmapContainer? =
    cache[key]?.let {
      return it
    }

  override fun exists(key: String, typeSeqNo: Long): Boolean =
    cache[key]?.isSet(typeSeqNo) ?: false

  override fun entries(): Map<String, DedupBitmapContainer> =  cache

  override fun mergeTarget(key: String, target: DedupBitmapContainer) {
    getIfPresent(key)?.run {
      target.merge(this)
    }
  }

  override fun put(key: String, container: DedupBitmapContainer) {
    cache[key] = container
  }

  override fun invalidate(key: String) {
    cache.remove(key)
  }

  override fun invalidateAll() {
    cache.clear()
  }

  companion object {
    private val log = KotlinLogging.logger {}
  }
}
