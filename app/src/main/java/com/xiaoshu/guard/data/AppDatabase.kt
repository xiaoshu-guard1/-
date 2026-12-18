package com.xiaoshu.guard.data

import android.content.Context
import androidx.room.ColumnInfo
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Delete
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "messages")
data class MessageEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val kind: String,            // "important" / "normal"
    @ColumnInfo(name = "package_name") val packageName: String,
    @ColumnInfo(name = "app_label") val appLabel: String,
    val title: String,
    val body: String,            // v0.1 正文只存摘要（截断）
    val timestamp: Long,
    val reason: String = ""
)

@Dao
interface MessageDao {
    @Query("SELECT * FROM messages ORDER BY timestamp DESC")
    fun all(): Flow<List<MessageEntity>>

    @Insert
    suspend fun insert(item: MessageEntity)

    @Delete
    suspend fun delete(item: MessageEntity)

    @Query("DELETE FROM messages WHERE kind = 'normal'")
    suspend fun clearNormal()

    @Query("SELECT COUNT(*) FROM messages WHERE kind = 'important' AND timestamp >= :since")
    fun importantCountSince(since: Long): Flow<Int>

    @Query("SELECT COUNT(*) FROM messages WHERE kind = 'normal'")
    fun normalCount(): Flow<Int>
}

@Database(entities = [MessageEntity::class], version = 1, exportSchema = false)
abstract class AppDatabase : RoomDatabase() {
    abstract fun dao(): MessageDao

    companion object {
        @Volatile
        private var instance: AppDatabase? = null

        fun get(context: Context): AppDatabase =
            instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "xiaoshu_guard.db"
                ).build().also { instance = it }
            }
    }
}
