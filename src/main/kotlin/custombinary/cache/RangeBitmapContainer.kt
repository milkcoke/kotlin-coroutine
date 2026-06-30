package custombinary.cache

import io.github.oshai.kotlinlogging.KotlinLogging
import java.nio.ByteBuffer
import java.nio.ByteOrder

class RangeBitmapContainer(private val bucketRange: Int) {

  private var cardinality: Int = 0
  private var bitmap: LongArray = LongArray(1)

  private fun bitmapIndex(typeSeqNo: Long): Int =
    (typeSeqNo % bucketRange / Long.SIZE_BITS).toInt()

  private fun bitPosition(typeSeqNo: Long): Int =
    (typeSeqNo % bucketRange % Long.SIZE_BITS).toInt()

  private fun ensureCapacity(requiredIndex: Int) {
    val requiredSize = requiredIndex + 1
    if (requiredSize <= bitmap.size) return

    val maxBitmapSize = maxBitmapSize()
    var newSize = bitmap.size
    while (newSize < requiredSize && newSize < maxBitmapSize) {
      newSize = (newSize shl 1).coerceAtMost(maxBitmapSize) // 2배씩 확대
    }
    if (newSize > bitmap.size) {
      bitmap = bitmap.copyOf(newSize)
    }
  }

  private fun Long.hasBit(pos: Int): Boolean = (this ushr pos and 1L) == 1L
  private fun maxBitmapSize(): Int = (bucketRange + Long.SIZE_BITS - 1) / Long.SIZE_BITS

  fun contains(typeSeqNo: Long): Boolean {
    if (typeSeqNo < 0) {
      log.error { "BitmapContainerContains: invalid negative typeSeqNo: $typeSeqNo" }
      return false
    }
    val i = bitmapIndex(typeSeqNo)
    val pos = bitPosition(typeSeqNo)
    return i < bitmap.size && bitmap[i].hasBit(pos)
  }

  fun add(typeSeqNo: Long) {
    if (typeSeqNo < 0) {
      log.error { "BitmapContainerAdd: invalid negative index: $typeSeqNo" }
      return
    }
    val i = bitmapIndex(typeSeqNo)
    ensureCapacity(i)

    val before = bitmap[i]
    val after = before or (1L shl bitPosition(typeSeqNo))
    bitmap[i] = after
    if (before != after) cardinality++
  }

  fun merge(other: RangeBitmapContainer) {
    ensureCapacity(other.bitmap.size - 1)

    for (i in other.bitmap.indices) {
      val before = bitmap[i]
      val after = before or other.bitmap[i]
      bitmap[i] = after
      cardinality += (after xor before).countOneBits()
    }
  }

  fun cardinality(): Int {
    return cardinality
  }

  fun sizeInBytes(): Int {
    return bitmap.size * Long.SIZE_BYTES
  }

  fun serialize(): ByteArray {
    val snap = bitmap // capture the reference once: a concurrent ensureCapacity reallocation must not tear size vs. contents
    val bytes = ByteArray(snap.size * Long.SIZE_BYTES)
    ByteBuffer.wrap(bytes)
      .order(ByteOrder.BIG_ENDIAN)
      .asLongBuffer()
      .put(snap)
    return bytes
  }

  fun deserialize(bytes: ByteArray) {
    if (bytes.size % Long.SIZE_BYTES != 0) {
      log.error { "BitmapContainerDeserialize: invalid byte array size: ${bytes.size}, expected multiple of ${Long.SIZE_BYTES}" }
      return
    }
    val inputBitmapSize = bytes.size / Long.SIZE_BYTES
    val maxBitmapSize = maxBitmapSize()
    if (inputBitmapSize > maxBitmapSize) {
      log.error { "BitmapContainerDeserialize: size exceeds maximum bitmap size: $inputBitmapSize, max: $maxBitmapSize" }
      return
    }

    if (bitmap.size != inputBitmapSize) {
      bitmap = LongArray(inputBitmapSize)
    }

    ByteBuffer.wrap(bytes)
      .order(ByteOrder.BIG_ENDIAN)
      .asLongBuffer()
      .get(bitmap)
    cardinality = bitmap.sumOf { it.countOneBits() }
  }

  override fun equals(other: Any?): Boolean =
    other is RangeBitmapContainer && bitmap.contentEquals(other.bitmap)

  override fun hashCode(): Int = bitmap.contentHashCode()

  companion object {
    private val log = KotlinLogging.logger {}
  }

}
