package custombinary.cache

interface DedupCache {
  fun totalKeySize(): Long
  fun printStatus()

  fun getIfPresent(key: String): DedupBitmapContainer?
  fun exists(key: String, typeSeqNo: Long): Boolean
  fun entries(): Map<String, DedupBitmapContainer>

  fun mergeTarget(key: String, target: DedupBitmapContainer)

  fun put(key: String, container: DedupBitmapContainer)

  fun invalidate(key: String)
  fun invalidateAll()
}
