package custombinary.cache

/**
 * bitmap container for deduplication, with a modified timestamp to track changes.
 */
data class DedupBitmapContainer(
  val bitmap: RangeBitmapContainer,
  var modifiedTimestamp: Long = now()
) {

  fun isSet(typeSeqNo: Long): Boolean =
    bitmap.contains(typeSeqNo)

  fun set(typeSeqNo: Long) = apply {
    bitmap.add(typeSeqNo)
    touch()
  }

  fun merge(other: DedupBitmapContainer, updateModified: Boolean = true) = apply {
    bitmap.merge(other.bitmap)
    if (updateModified) touch()
  }

  fun bitmapCardinality(): Int =
    bitmap.cardinality()

  fun setBitmapFromBytes(bytes: ByteArray) = apply {
    bitmap.deserialize(bytes)
  }

  fun bitmapToBytes(): ByteArray {
    return bitmap.serialize()
  }

  private fun touch() {
    modifiedTimestamp = now()
  }

  private companion object {
    fun now() = System.currentTimeMillis()
  }

}
