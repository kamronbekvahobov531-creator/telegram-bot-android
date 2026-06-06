package com.example.data

import androidx.room.*
import kotlinx.coroutines.flow.Flow

// 1. Bots Table
@Entity(tableName = "bots")
data class BotEntity(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val token: String,
    val username: String,
    val name: String,
    val avatarUrl: String?,
    val isActive: Boolean = true,
    val targetType: String? = null, // e.g. "music", "video", "download", etc.
    val totalUsers: Int = 0,
    val activeUsers: Int = 0,
    val dailyUsers: Int = 0,
    val createdAt: Long = System.currentTimeMillis()
)

// 2. Bot Users List Table (Telegram users who start the bot)
@Entity(
    tableName = "bot_users",
    indices = [Index(value = ["botId", "telegramId"], unique = true)]
)
data class BotUserEntity(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val botId: Int,
    val telegramId: Long,
    val username: String?,
    val firstName: String?,
    val firstJoinTime: Long = System.currentTimeMillis()
)

// 3. Bot Buttons Table
@Entity(tableName = "bot_buttons")
data class BotButtonEntity(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val botId: Int,
    val buttonText: String,
    val buttonType: String, // "URL", "Reply", "Inline", "Callback"
    val actionValue: String, // Destination URL, or trigger callback data, or custom auto response text
    val row: Int = 0
)

// 4. Force Join Channels Table
@Entity(tableName = "channels")
data class ChannelEntity(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val botId: Int,
    val channelUsername: String, // e.g., @mychannel
    val name: String
)

// 5. Bot Interaction Log Table (For Real Statistics!)
@Entity(tableName = "bot_logs")
data class BotLogEntity(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val botId: Int,
    val telegramId: Long,
    val username: String?,
    val actionType: String, // "START", "BUTTON_CLICK", "MESSAGE_SENT"
    val detail: String, // Info about the action
    val timestamp: Long = System.currentTimeMillis()
)

// 6. Telegram Processed Updates Table (to prevent duplicate polling actions)
@Entity(
    tableName = "telegram_updates",
    primaryKeys = ["botId", "updateId"]
)
data class TelegramUpdateEntity(
    val botId: Int,
    val updateId: Long
)

// --- DAO Interface ---
@Dao
interface BotDao {
    // Bot Queries
    @Query("SELECT * FROM bots ORDER BY id DESC")
    fun getAllBotsFlow(): Flow<List<BotEntity>>

    @Query("SELECT * FROM bots WHERE isActive = 1")
    suspend fun getActiveBots(): List<BotEntity>

    @Query("SELECT * FROM bots WHERE id = :botId LIMIT 1")
    suspend fun getBotById(botId: Int): BotEntity?

    @Query("SELECT * FROM bots WHERE id = :botId LIMIT 1")
    fun getBotByIdFlow(botId: Int): Flow<BotEntity?>

    @Query("SELECT * FROM bots WHERE token = :token LIMIT 1")
    suspend fun getBotByToken(token: String): BotEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertBot(bot: BotEntity): Long

    @Update
    suspend fun updateBot(bot: BotEntity)

    @Delete
    suspend fun deleteBot(bot: BotEntity)

    @Query("DELETE FROM bots WHERE id = :botId")
    suspend fun deleteBotById(botId: Int)

    // Bot Users Queries
    @Query("SELECT * FROM bot_users WHERE botId = :botId ORDER BY firstJoinTime DESC")
    fun getBotUsersFlow(botId: Int): Flow<List<BotUserEntity>>

    @Query("SELECT * FROM bot_users WHERE botId = :botId AND (username LIKE :query OR firstName LIKE :query OR telegramId LIKE :query) ORDER BY firstJoinTime DESC")
    fun searchBotUsersFlow(botId: Int, query: String): Flow<List<BotUserEntity>>

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertBotUser(botUser: BotUserEntity): Long

    @Query("SELECT COUNT(*) FROM bot_users WHERE botId = :botId")
    suspend fun getBotUserCount(botId: Int): Int

    // Bot Buttons Queries
    @Query("SELECT * FROM bot_buttons WHERE botId = :botId ORDER BY row ASC, id ASC")
    fun getBotButtonsFlow(botId: Int): Flow<List<BotButtonEntity>>

    @Query("SELECT * FROM bot_buttons WHERE botId = :botId ORDER BY row ASC, id ASC")
    suspend fun getBotButtons(botId: Int): List<BotButtonEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertButton(button: BotButtonEntity)

    @Query("DELETE FROM bot_buttons WHERE id = :buttonId")
    suspend fun deleteButtonById(buttonId: Int)

    @Query("DELETE FROM bot_buttons WHERE botId = :botId")
    suspend fun deleteButtonsForBot(botId: Int)

    // Channels Queries
    @Query("SELECT * FROM channels WHERE botId = :botId ORDER BY id DESC")
    fun getChannelsFlow(botId: Int): Flow<List<ChannelEntity>>

    @Query("SELECT * FROM channels WHERE botId = :botId ORDER BY id DESC")
    suspend fun getChannels(botId: Int): List<ChannelEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertChannel(channel: ChannelEntity)

    @Query("DELETE FROM channels WHERE id = :channelId")
    suspend fun deleteChannelById(channelId: Int)

    // Bot Interaction Logs Queries (For Advanced Real Statistics)
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertLog(log: BotLogEntity)

    @Query("SELECT COUNT(DISTINCT telegramId) FROM bot_logs WHERE botId = :botId")
    suspend fun getTotalUsersCount(botId: Int): Int

    @Query("SELECT COUNT(DISTINCT telegramId) FROM bot_logs WHERE botId = :botId AND timestamp >= :since")
    suspend fun getActiveUsersCount(botId: Int, since: Long): Int

    @Query("SELECT * FROM bot_logs WHERE botId = :botId ORDER BY timestamp DESC LIMIT 50")
    fun getRecentLogsFlow(botId: Int): Flow<List<BotLogEntity>>

    // Updates processed
    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertUpdate(update: TelegramUpdateEntity): Long

    @Query("SELECT EXISTS(SELECT 1 FROM telegram_updates WHERE botId = :botId AND updateId = :updateId)")
    suspend fun isUpdateProcessed(botId: Int, updateId: Long): Boolean
}

// --- AppDatabase ---
@Database(
    entities = [
        BotEntity::class,
        BotUserEntity::class,
        BotButtonEntity::class,
        ChannelEntity::class,
        BotLogEntity::class,
        TelegramUpdateEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class BotDatabase : RoomDatabase() {
    abstract fun botDao(): BotDao
}
