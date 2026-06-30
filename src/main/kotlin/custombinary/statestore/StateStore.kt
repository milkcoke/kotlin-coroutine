package custombinary.statestore

/**
 * Durability for Cache and Recovery consistency
 */
interface StateStore {

  /**
   * Save current Cache snapshot
   */
  fun saveSnapshot()

  /**
   * Initialize the cache from state store
   */
  fun loadSnapshot()

  /**
   * Save current checkpoint of Cache
   */
  fun saveCheckPoint(checkpoint: DedupStoreCheckpoint)

  /**
   * Get the checkpoint
   */
  fun loadCheckPoint(): DedupStoreCheckpoint
}
