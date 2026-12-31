package com.tdvorak.nothingmodes.data.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import com.tdvorak.nothingmodes.data.entities.NotificationLogEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface NotificationLogDao {
    @Insert
    suspend fun insert(entity: NotificationLogEntity): Long

    /**
     * Coalesces a burst of updates from the same notification into its newest
     * row. Blank titles fall back to matching the body so unrelated
     * title-less notifications are not merged.
     */
    @Query(
        """
        UPDATE notification_log
        SET text = :text, postTime = :postTime
        WHERE id = (
            SELECT id FROM notification_log
            WHERE packageName = :packageName
              AND title = :title
              AND (title != '' OR text = :text)
              AND postTime >= :sinceMillis
            ORDER BY postTime DESC
            LIMIT 1
        )
        """,
    )
    suspend fun updateRecent(
        packageName: String,
        title: String,
        text: String,
        postTime: Long,
        sinceMillis: Long,
    ): Int

    @Query("SELECT * FROM notification_log ORDER BY postTime DESC LIMIT :limit")
    suspend fun getRecent(limit: Int = 100): List<NotificationLogEntity>

    @Query("SELECT * FROM notification_log ORDER BY postTime DESC LIMIT :limit")
    fun getRecentAsFlow(limit: Int = 100): Flow<List<NotificationLogEntity>>

    @Query("DELETE FROM notification_log WHERE postTime < :beforeMillis")
    suspend fun pruneBefore(beforeMillis: Long): Int
}
