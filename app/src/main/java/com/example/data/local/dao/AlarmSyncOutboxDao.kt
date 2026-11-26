package com.example.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.example.data.local.entity.AlarmSyncOutboxEntity
import com.example.data.local.entity.OutboxStatus
import kotlinx.coroutines.flow.Flow

@Dao
interface AlarmSyncOutboxDao {
  @Query("SELECT * FROM alarm_sync_outbox ORDER BY seq ASC")
  fun observeAllOrdered(): Flow<List<AlarmSyncOutboxEntity>>

  @Query("SELECT * FROM alarm_sync_outbox WHERE status IN ('PENDING', 'CLAIMED') ORDER BY seq ASC")
  fun observeActiveQueue(): Flow<List<AlarmSyncOutboxEntity>>

  @Query("SELECT * FROM alarm_sync_outbox WHERE status IN ('PENDING', 'CLAIMED') ORDER BY seq ASC")
  suspend fun getActiveQueueOrdered(): List<AlarmSyncOutboxEntity>

  @Query("SELECT * FROM alarm_sync_outbox ORDER BY seq ASC")
  suspend fun getAllOrdered(): List<AlarmSyncOutboxEntity>

  @Query("SELECT * FROM alarm_sync_outbox WHERE id = :id")
  suspend fun getById(id: String): AlarmSyncOutboxEntity?

  @Query("SELECT MAX(seq) FROM alarm_sync_outbox")
  suspend fun getMaxSeq(): Long?

  @Query("SELECT MAX(requestCode) FROM alarm_sync_outbox")
  suspend fun getMaxRequestCode(): Int?

  @Query("SELECT EXISTS(SELECT 1 FROM alarm_sync_outbox WHERE requestCode = :requestCode)")
  suspend fun isRequestCodeReservedInOutbox(requestCode: Int): Boolean

  @Insert(onConflict = OnConflictStrategy.ABORT)
  suspend fun insert(entry: AlarmSyncOutboxEntity)

  @Query(
    """
    UPDATE alarm_sync_outbox
    SET status = :status,
        claimedLeaseGeneration = :claimedLeaseGeneration,
        claimedAtEpochMs = :claimedAtEpochMs,
        attemptCount = :attemptCount,
        lastAttemptAtEpochMs = :lastAttemptAtEpochMs,
        failureReason = :failureReason
    WHERE id = :id
    """
  )
  suspend fun updateLifecycle(
    id: String,
    status: OutboxStatus,
    claimedLeaseGeneration: Long?,
    claimedAtEpochMs: Long?,
    attemptCount: Int,
    lastAttemptAtEpochMs: Long?,
    failureReason: String?,
  ): Int

  @Query(
    """
    UPDATE alarm_sync_outbox
    SET status = 'SUPERSEDED'
    WHERE status = 'PENDING'
      AND systemTarget = 'ALARM_MANAGER'
      AND pendingIntentIdentityKey = :pendingIntentIdentityKey
      AND seq < :newerSeq
    """
  )
  suspend fun supersedePendingAlarmByIdentityBeforeSeq(
    pendingIntentIdentityKey: String,
    newerSeq: Long,
  ): Int

  @Query(
    """
    UPDATE alarm_sync_outbox
    SET status = 'SUPERSEDED'
    WHERE status = 'PENDING'
      AND systemTarget = 'NOTIFICATION_MANAGER'
      AND notificationTag = :notificationTag
      AND notificationId = :notificationId
      AND seq < :newerSeq
    """
  )
  suspend fun supersedePendingNotificationByTagIdBeforeSeq(
    notificationTag: String,
    notificationId: Int,
    newerSeq: Long,
  ): Int

  @Query("SELECT * FROM alarm_sync_outbox WHERE status = 'PENDING' ORDER BY seq ASC LIMIT :limit")
  suspend fun getPendingOrdered(limit: Int = 50): List<AlarmSyncOutboxEntity>

  @Query(
    """
    UPDATE alarm_sync_outbox
    SET status = 'PENDING',
        claimedLeaseGeneration = NULL,
        claimedAtEpochMs = NULL
    WHERE status = 'CLAIMED'
      AND (
        claimedLeaseGeneration IS NULL
        OR claimedLeaseGeneration < :activeGeneration
        OR claimedAtEpochMs IS NULL
        OR claimedAtEpochMs <= :staleBeforeEpochMs
      )
    """
  )
  suspend fun recoverExpiredClaims(
    activeGeneration: Long,
    staleBeforeEpochMs: Long,
  ): Int

  @Query(
    """
    UPDATE alarm_sync_outbox
    SET status = 'CLAIMED',
        claimedLeaseGeneration = :leaseGeneration,
        claimedAtEpochMs = :claimedAtEpochMs
    WHERE id = :id
      AND status = 'PENDING'
    """
  )
  suspend fun claimPendingEntry(
    id: String,
    leaseGeneration: Long,
    claimedAtEpochMs: Long,
  ): Int

  @Query(
    """
    UPDATE alarm_sync_outbox
    SET status = :newStatus,
        attemptCount = :attemptCount,
        lastAttemptAtEpochMs = :lastAttemptAtEpochMs,
        failureReason = :failureReason,
        claimedLeaseGeneration = CASE WHEN :clearClaim = 1 THEN NULL ELSE claimedLeaseGeneration END,
        claimedAtEpochMs = CASE WHEN :clearClaim = 1 THEN NULL ELSE claimedAtEpochMs END
    WHERE id = :id
      AND status = 'CLAIMED'
      AND claimedLeaseGeneration = :expectedLeaseGeneration
    """
  )
  suspend fun commitClaimedWithFence(
    id: String,
    expectedLeaseGeneration: Long,
    newStatus: OutboxStatus,
    attemptCount: Int,
    lastAttemptAtEpochMs: Long,
    failureReason: String?,
    clearClaim: Int,
  ): Int

  @Query(
    """
    SELECT EXISTS(
      SELECT 1 FROM alarm_sync_outbox
      WHERE reminderId = :reminderId
        AND ownerType = :ownerType
        AND action = 'SCHEDULE_ALARM'
        AND status IN ('PENDING', 'CLAIMED')
        AND targetScheduleRevision = :targetScheduleRevision
    )
    """
  )
  suspend fun hasActiveScheduleCommandForRevision(
    reminderId: String,
    ownerType: com.example.data.local.entity.ReminderOwnerType,
    targetScheduleRevision: Long,
  ): Boolean
}
