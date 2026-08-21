package com.example.data

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

// ==========================================
// 1. Entities
// ==========================================

@Entity(tableName = "users")
data class UserEntity(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val fullname: String,
    val email: String,
    val password: String,
    val profilePhoto: String = "avatar_1"
)

@Entity(tableName = "tasks")
data class TaskEntity(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val userId: Int,
    val title: String,
    val description: String,
    val category: String, // Work, Personal, Health, Shopping, Finance
    val priority: String, // High, Medium, Low
    val dueDate: String, // e.g., "2026-06-12"
    val reminderTime: String, // e.g., "09:00"
    val status: Int, // 0 = Pending, 1 = Completed
    val alertTone: String = "Default", // Default, Classic, Digital, Gentle, Silence
    val alertVibrate: Boolean = true,
    val alertSilence: Boolean = false,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "notifications")
data class NotificationEntity(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val userId: Int,
    val message: String,
    val status: Int = 0, // 0 = Unread, 1 = Read
    val createdAt: Long = System.currentTimeMillis()
)

// ==========================================
// 2. DAOs
// ==========================================

@Dao
interface UserDao {
    @Query("SELECT * FROM users WHERE email = :email LIMIT 1")
    suspend fun getUserByEmail(email: String): UserEntity?

    @Query("SELECT * FROM users WHERE id = :id LIMIT 1")
    suspend fun getUserById(id: Int): UserEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertUser(user: UserEntity): Long

    @Update
    suspend fun updateUser(user: UserEntity)
}

@Dao
interface TaskDao {
    @Query("SELECT * FROM tasks WHERE userId = :userId ORDER BY createdAt DESC")
    fun getTasksForUser(userId: Int): Flow<List<TaskEntity>>

    @Query("SELECT * FROM tasks WHERE userId = :userId ORDER BY createdAt DESC")
    suspend fun getTasksForUserOnce(userId: Int): List<TaskEntity>

    @Query("SELECT * FROM tasks WHERE id = :id LIMIT 1")
    suspend fun getTaskById(id: Int): TaskEntity?

    @Query("SELECT * FROM tasks WHERE status = 0")
    suspend fun getAllPendingTasks(): List<TaskEntity>

    @Query("UPDATE tasks SET status = :status WHERE id = :id")
    suspend fun updateTaskStatus(id: Int, status: Int)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTask(task: TaskEntity): Long

    @Update
    suspend fun updateTask(task: TaskEntity)

    @Query("DELETE FROM tasks WHERE id = :id")
    suspend fun deleteTaskById(id: Int)

    @Query("DELETE FROM tasks WHERE userId = :userId")
    suspend fun deleteAllTasksForUser(userId: Int)
}

@Dao
interface NotificationDao {
    @Query("SELECT * FROM notifications WHERE userId = :userId ORDER BY createdAt DESC")
    fun getNotificationsForUser(userId: Int): Flow<List<NotificationEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertNotification(notification: NotificationEntity)

    @Query("UPDATE notifications SET status = 1 WHERE userId = :userId")
    suspend fun markAllAsRead(userId: Int)

    @Query("DELETE FROM notifications WHERE id = :id")
    suspend fun deleteNotificationById(id: Int)
}

// ==========================================
// 2b. AdCampaign DAO
// ==========================================

@Entity(tableName = "ad_campaigns")
data class AdCampaignEntity(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val advertiserName: String,
    val title: String,
    val description: String,
    val type: String, // "Banner", "Card", "Featured"
    val targetUrl: String,
    val imageUrl: String, // e.g. "tech", "retail", "productivity" as styled presets, or asset links
    val status: String, // "Pending", "Approved", "Rejected"
    val isPaid: Boolean,
    val startDate: String,
    val endDate: String,
    val budget: Double,
    val viewsCount: Int = 0,
    val clicksCount: Int = 0,
    val createdAt: Long = System.currentTimeMillis()
)

@Dao
interface AdCampaignDao {
    @Query("SELECT * FROM ad_campaigns ORDER BY createdAt DESC")
    fun getAllAdCampaigns(): Flow<List<AdCampaignEntity>>

    @Query("SELECT * FROM ad_campaigns WHERE status = 'Approved' ORDER BY createdAt DESC")
    fun getActiveAdCampaigns(): Flow<List<AdCampaignEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAdCampaign(campaign: AdCampaignEntity): Long

    @Update
    suspend fun updateAdCampaign(campaign: AdCampaignEntity)

    @Query("DELETE FROM ad_campaigns WHERE id = :id")
    suspend fun deleteAdCampaignById(id: Int)

    @Query("UPDATE ad_campaigns SET viewsCount = viewsCount + 1 WHERE id = :id")
    suspend fun incrementViews(id: Int)

    @Query("UPDATE ad_campaigns SET clicksCount = clicksCount + 1 WHERE id = :id")
    suspend fun incrementClicks(id: Int)
}

// ==========================================
// 3. Database
// ==========================================

@Database(entities = [UserEntity::class, TaskEntity::class, NotificationEntity::class, AdCampaignEntity::class], version = 3, exportSchema = false)
abstract class TaskFlowDatabase : RoomDatabase() {
    abstract fun userDao(): UserDao
    abstract fun taskDao(): TaskDao
    abstract fun notificationDao(): NotificationDao
    abstract fun adCampaignDao(): AdCampaignDao

    companion object {
        @Volatile
        private var INSTANCE: TaskFlowDatabase? = null

        fun getDatabase(context: Context): TaskFlowDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    TaskFlowDatabase::class.java,
                    "taskflow_database"
                )
                    .fallbackToDestructiveMigration(dropAllTables = true)
                    .build()
                INSTANCE = instance
                instance
            }
        }
    }
}

// ==========================================
// 4. Repository
// ==========================================

class TaskFlowRepository(private val db: TaskFlowDatabase) {
    val userDao = db.userDao()
    val taskDao = db.taskDao()
    val notificationDao = db.notificationDao()
    val adCampaignDao = db.adCampaignDao()

    suspend fun getUserByEmail(email: String) = userDao.getUserByEmail(email)
    suspend fun getUserById(id: Int) = userDao.getUserById(id)
    suspend fun insertUser(user: UserEntity) = userDao.insertUser(user)
    suspend fun updateUser(user: UserEntity) = userDao.updateUser(user)

    fun getTasks(userId: Int): Flow<List<TaskEntity>> = taskDao.getTasksForUser(userId)
    suspend fun getTasksOnce(userId: Int): List<TaskEntity> = taskDao.getTasksForUserOnce(userId)
    suspend fun getTaskById(id: Int) = taskDao.getTaskById(id)
    suspend fun insertTask(task: TaskEntity) = taskDao.insertTask(task)
    suspend fun updateTask(task: TaskEntity) = taskDao.updateTask(task)
    suspend fun deleteTask(id: Int) = taskDao.deleteTaskById(id)
    suspend fun deleteAllTasks(userId: Int) = taskDao.deleteAllTasksForUser(userId)

    fun getNotifications(userId: Int): Flow<List<NotificationEntity>> = notificationDao.getNotificationsForUser(userId)
    suspend fun insertNotification(notification: NotificationEntity) = notificationDao.insertNotification(notification)
    suspend fun markAllNotificationsAsRead(userId: Int) = notificationDao.markAllAsRead(userId)
    suspend fun deleteNotification(id: Int) = notificationDao.deleteNotificationById(id)

    fun getAllAdCampaigns(): Flow<List<AdCampaignEntity>> = adCampaignDao.getAllAdCampaigns()
    fun getActiveAdCampaigns(): Flow<List<AdCampaignEntity>> = adCampaignDao.getActiveAdCampaigns()
    suspend fun insertAdCampaign(campaign: AdCampaignEntity) = adCampaignDao.insertAdCampaign(campaign)
    suspend fun updateAdCampaign(campaign: AdCampaignEntity) = adCampaignDao.updateAdCampaign(campaign)
    suspend fun deleteAdCampaign(id: Int) = adCampaignDao.deleteAdCampaignById(id)
    suspend fun incrementAdViews(id: Int) = adCampaignDao.incrementViews(id)
    suspend fun incrementAdClicks(id: Int) = adCampaignDao.incrementClicks(id)
}
