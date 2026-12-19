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
import com.example.model.ColorGrade
import com.example.model.VideoProject
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

@Entity(tableName = "projects")
data class ProjectEntity(
    @PrimaryKey val id: String,
    val name: String,
    val aspectRatioId: String,
    val durationMs: Long,
    val clipCount: Int,
    val thumbnailUri: String?,
    val bundledSceneKey: String?,
    val projectJson: String,
    val updatedAtMs: Long
)

@Entity(tableName = "custom_color_presets")
data class CustomColorPresetEntity(
    @PrimaryKey val id: String,
    val name: String,
    val gradeJson: String,
    val createdAtMs: Long
)

@Dao
interface ProjectDao {
    @Query("SELECT * FROM projects ORDER BY updatedAtMs DESC")
    fun observeAllProjects(): Flow<List<ProjectEntity>>

    @Query("SELECT * FROM projects WHERE id = :id LIMIT 1")
    suspend fun getProjectById(id: String): ProjectEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertProject(entity: ProjectEntity)

    @Query("DELETE FROM projects WHERE id = :id")
    suspend fun deleteProjectById(id: String)
}

@Dao
interface ColorPresetDao {
    @Query("SELECT * FROM custom_color_presets ORDER BY createdAtMs DESC")
    fun observeAllPresets(): Flow<List<CustomColorPresetEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertPreset(preset: CustomColorPresetEntity)

    @Query("DELETE FROM custom_color_presets WHERE id = :id")
    suspend fun deletePresetById(id: String)
}

@Database(
    entities = [ProjectEntity::class, CustomColorPresetEntity::class],
    version = 1,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun projectDao(): ProjectDao
    abstract fun colorPresetDao(): ColorPresetDao

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        fun getInstance(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "kadr_studio.db"
                ).fallbackToDestructiveMigration(true)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}

data class SavedColorPreset(
    val id: String,
    val name: String,
    val grade: ColorGrade,
    val createdAtMs: Long
)

class KadrRepository(
    private val projectDao: ProjectDao,
    private val colorPresetDao: ColorPresetDao
) {
    private val moshi = Moshi.Builder()
        .addLast(KotlinJsonAdapterFactory())
        .build()

    private val projectAdapter = moshi.adapter(VideoProject::class.java)
    private val gradeAdapter = moshi.adapter(ColorGrade::class.java)

    val allProjects: Flow<List<ProjectEntity>> = projectDao.observeAllProjects()

    val customColorPresets: Flow<List<SavedColorPreset>> =
        colorPresetDao.observeAllPresets().map { list ->
            list.mapNotNull { entity ->
                val grade = runCatching { gradeAdapter.fromJson(entity.gradeJson) }.getOrNull()
                    ?: return@mapNotNull null
                SavedColorPreset(entity.id, entity.name, grade, entity.createdAtMs)
            }
        }

    suspend fun saveProject(project: VideoProject) {
        val now = System.currentTimeMillis()
        val updated = project.copy(updatedAtMs = now)
        val firstClip = updated.clips.firstOrNull()
        val entity = ProjectEntity(
            id = updated.id,
            name = updated.name,
            aspectRatioId = updated.aspectRatioId,
            durationMs = updated.totalDurationMs,
            clipCount = updated.clips.size,
            thumbnailUri = firstClip?.uriString,
            bundledSceneKey = firstClip?.bundledSceneKey,
            projectJson = projectAdapter.toJson(updated),
            updatedAtMs = now
        )
        projectDao.upsertProject(entity)
    }

    suspend fun loadProject(id: String): VideoProject? {
        val entity = projectDao.getProjectById(id) ?: return null
        return runCatching { projectAdapter.fromJson(entity.projectJson) }.getOrNull()
    }

    suspend fun deleteProject(id: String) {
        projectDao.deleteProjectById(id)
    }

    suspend fun duplicateProject(id: String): VideoProject? {
        val original = loadProject(id) ?: return null
        val copy = original.copy(
            id = java.util.UUID.randomUUID().toString(),
            name = "${original.name} (نسخة)",
            updatedAtMs = System.currentTimeMillis()
        )
        saveProject(copy)
        return copy
    }

    suspend fun saveColorPreset(name: String, grade: ColorGrade) {
        val entity = CustomColorPresetEntity(
            id = java.util.UUID.randomUUID().toString(),
            name = name.trim().ifEmpty { "تدرج مخصص" },
            gradeJson = gradeAdapter.toJson(grade),
            createdAtMs = System.currentTimeMillis()
        )
        colorPresetDao.upsertPreset(entity)
    }

    suspend fun deleteColorPreset(id: String) {
        colorPresetDao.deletePresetById(id)
    }
}
