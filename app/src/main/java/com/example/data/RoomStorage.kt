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
import com.example.model.DawProject
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

@Entity(tableName = "daw_projects")
data class DawProjectEntity(
    @PrimaryKey val id: String,
    val name: String,
    val bpm: Float,
    val trackCount: Int,
    val payloadJson: String,
    val updatedAtMs: Long
)

@Dao
interface DawProjectDao {
    @Query("SELECT * FROM daw_projects ORDER BY updatedAtMs DESC")
    fun observeAllProjects(): Flow<List<DawProjectEntity>>

    @Query("SELECT * FROM daw_projects ORDER BY updatedAtMs DESC LIMIT 1")
    suspend fun getLatestProject(): DawProjectEntity?

    @Query("SELECT * FROM daw_projects WHERE id = :id LIMIT 1")
    suspend fun getProjectById(id: String): DawProjectEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertProject(entity: DawProjectEntity)

    @Query("DELETE FROM daw_projects WHERE id = :id")
    suspend fun deleteProject(id: String)
}

@Database(entities = [DawProjectEntity::class], version = 1, exportSchema = false)
abstract class AppDatabase : RoomDatabase() {
    abstract fun dawProjectDao(): DawProjectDao

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        fun getInstance(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "pulsedaw_studio.db"
                )
                    .fallbackToDestructiveMigration(dropAllTables = true)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}

class ProjectRepository(
    private val dao: DawProjectDao,
    private val projectsDir: java.io.File? = null,
    private val externalProjectsDir: java.io.File? = null
) {
    val savedProjects: Flow<List<DawProjectEntity>> = dao.observeAllProjects()

    fun projectFileName(projectName: String): String {
        val safeName = projectName.replace(Regex("[^a-zA-Z0-9_-]"), "_").ifBlank { "Untitled" }
        return "$safeName.inst"
    }

    private fun targetDirectories(): List<java.io.File> =
        listOfNotNull(projectsDir, externalProjectsDir)

    suspend fun saveProject(project: DawProject) {
        val now = System.currentTimeMillis()
        val existing = dao.getProjectById(project.id)
        val updated = project.copy(lastSavedMs = now)
        val payload = ProjectJsonSerializer.toJson(updated)
        dao.upsertProject(
            DawProjectEntity(
                id = updated.id,
                name = updated.name,
                bpm = updated.bpm,
                trackCount = updated.tracks.size,
                payloadJson = payload,
                updatedAtMs = now
            )
        )
        val newFileName = projectFileName(updated.name)
        val oldFileName = existing?.let { projectFileName(it.name) }
        targetDirectories().forEach { dir ->
            runCatching {
                dir.mkdirs()
                if (oldFileName != null && oldFileName != newFileName) {
                    java.io.File(dir, oldFileName).delete()
                }
                java.io.File(dir, newFileName).writeText(payload)
            }
        }
    }

    suspend fun syncLocalInstFilesToDb() {
        targetDirectories().forEach { dir ->
            val files = dir.listFiles { file ->
                file.isFile && file.name.lowercase().endsWith(".inst")
            } ?: return@forEach
            files.forEach { file ->
                runCatching {
                    val text = file.readText().trim()
                    if (!text.startsWith("{")) return@forEach
                    val parsed = ProjectJsonSerializer.fromJson(text)
                    val existing = dao.getProjectById(parsed.id)
                    val fileModified = file.lastModified().coerceAtLeast(parsed.lastSavedMs)
                    if (existing == null || fileModified > existing.updatedAtMs) {
                        dao.upsertProject(
                            DawProjectEntity(
                                id = parsed.id,
                                name = parsed.name,
                                bpm = parsed.bpm,
                                trackCount = parsed.tracks.size,
                                payloadJson = text,
                                updatedAtMs = fileModified
                            )
                        )
                    }
                }
            }
        }
    }

    suspend fun loadLatestProject(): DawProject? {
        val entity = dao.getLatestProject() ?: return null
        return runCatching { ProjectJsonSerializer.fromJson(entity.payloadJson) }.getOrNull()
    }

    suspend fun loadProject(id: String): DawProject? {
        val entity = dao.getProjectById(id) ?: return null
        return ProjectJsonSerializer.fromJson(entity.payloadJson)
    }

    suspend fun deleteProject(id: String) {
        val existing = dao.getProjectById(id)
        dao.deleteProject(id)
        if (existing != null) {
            val fileName = projectFileName(existing.name)
            targetDirectories().forEach { dir ->
                runCatching {
                    java.io.File(dir, fileName).delete()
                }
            }
        }
    }
}
