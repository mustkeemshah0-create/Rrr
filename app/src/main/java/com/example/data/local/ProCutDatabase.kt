package com.example.data.local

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
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "projects")
data class ProjectEntity(
    @PrimaryKey val id: String,
    val name: String,
    val aspectRatio: String,
    val payloadJson: String,
    val thumbnailUri: String,
    val pinHash: String,
    val durationMs: Long,
    val clipCount: Int,
    val isDraftRecovered: Boolean,
    val createdAtMs: Long,
    val updatedAtMs: Long
)

@Entity(tableName = "installed_assets")
data class InstalledAssetEntity(
    @PrimaryKey val assetId: String,
    val title: String,
    val category: String,
    val installedAtMs: Long = System.currentTimeMillis()
)

@Entity(tableName = "export_history")
data class ExportRecordEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val projectName: String,
    val outputPath: String,
    val formatLabel: String,
    val resolutionLabel: String,
    val fileSizeBytes: Long,
    val exportedAtMs: Long = System.currentTimeMillis()
)

@Dao
interface ProjectDao {
    @Query("SELECT * FROM projects ORDER BY updatedAtMs DESC")
    fun observeAllProjects(): Flow<List<ProjectEntity>>

    @Query("SELECT * FROM projects WHERE id = :id LIMIT 1")
    suspend fun getById(id: String): ProjectEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: ProjectEntity)

    @Query("DELETE FROM projects WHERE id = :id")
    suspend fun deleteById(id: String)

    @Query("UPDATE projects SET name = :newName, updatedAtMs = :updatedAt WHERE id = :id")
    suspend fun rename(id: String, newName: String, updatedAt: Long)

    @Query("UPDATE projects SET pinHash = :pinHash, updatedAtMs = :updatedAt WHERE id = :id")
    suspend fun updatePin(id: String, pinHash: String, updatedAt: Long)
}

@Dao
interface InstalledAssetDao {
    @Query("SELECT * FROM installed_assets ORDER BY installedAtMs DESC")
    fun observeInstalled(): Flow<List<InstalledAssetEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun install(asset: InstalledAssetEntity)

    @Query("DELETE FROM installed_assets WHERE assetId = :assetId")
    suspend fun uninstall(assetId: String)
}

@Dao
interface ExportRecordDao {
    @Query("SELECT * FROM export_history ORDER BY exportedAtMs DESC LIMIT 30")
    fun observeRecentExports(): Flow<List<ExportRecordEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(record: ExportRecordEntity)
}

@Database(
    entities = [ProjectEntity::class, InstalledAssetEntity::class, ExportRecordEntity::class],
    version = 1,
    exportSchema = false
)
abstract class ProCutDatabase : RoomDatabase() {
    abstract fun projectDao(): ProjectDao
    abstract fun installedAssetDao(): InstalledAssetDao
    abstract fun exportRecordDao(): ExportRecordDao

    companion object {
        @Volatile
        private var INSTANCE: ProCutDatabase? = null

        fun getInstance(context: Context): ProCutDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    ProCutDatabase::class.java,
                    "procut_studio.db"
                ).fallbackToDestructiveMigration(dropAllTables = false).build().also { INSTANCE = it }
            }
        }
    }
}
