package com.husni.paperlessmobile.data.db

import androidx.room.*

@Entity(tableName = "documents")
data class CachedDocument(
    @PrimaryKey val id: Long,
    val title: String,
    val content: String?,
    val tags: List<Long>,
    val correspondent: Long?,
    val documentType: Long?,
    val storagePath: Long?,
    val created: String,
    val modified: String?,
    val added: String?
)

@Entity(tableName = "tags")
data class CachedTag(
    @PrimaryKey val id: Long,
    val slug: String,
    val name: String,
    val color: String,
    val isInbox: Boolean
)

@Entity(tableName = "correspondents")
data class CachedCorrespondent(
    @PrimaryKey val id: Long,
    val slug: String,
    val name: String
)

@Entity(tableName = "document_types")
data class CachedDocumentType(
    @PrimaryKey val id: Long,
    val slug: String,
    val name: String
)

@Entity(tableName = "storage_paths")
data class CachedStoragePath(
    @PrimaryKey val id: Long,
    val slug: String,
    val name: String,
    val path: String?
)

@Entity(tableName = "upload_queue")
data class UploadQueueItem(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val filePath: String,
    val title: String?,
    val tags: List<Long>?,
    val correspondent: Long?,
    val documentType: Long?,
    val storagePath: Long?,
    val status: String, // "PENDING", "FAILED", "SUCCESS"
    val errorMessage: String?,
    val createdAt: Long = System.currentTimeMillis()
)

class RoomConverters {
    @TypeConverter
    fun fromLongList(value: List<Long>?): String? {
        return value?.joinToString(",")
    }

    @TypeConverter
    fun toLongList(value: String?): List<Long>? {
        if (value.isNullOrEmpty()) return emptyList()
        return value.split(",").mapNotNull { it.toLongOrNull() }
    }
}

@Dao
interface DocumentDao {
    @Query("SELECT * FROM documents ORDER BY created DESC")
    suspend fun getAllDocuments(): List<CachedDocument>

    @Query("SELECT * FROM documents WHERE id = :id")
    suspend fun getDocumentById(id: Long): CachedDocument?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertDocuments(documents: List<CachedDocument>)

    @Query("DELETE FROM documents WHERE id = :id")
    suspend fun deleteDocumentById(id: Long)

    @Query("DELETE FROM documents")
    suspend fun clearAll()
}

@Dao
interface MetadataDao {
    @Query("SELECT * FROM tags ORDER BY name ASC")
    suspend fun getAllTags(): List<CachedTag>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTags(tags: List<CachedTag>)

    @Query("SELECT * FROM correspondents ORDER BY name ASC")
    suspend fun getAllCorrespondents(): List<CachedCorrespondent>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCorrespondents(correspondents: List<CachedCorrespondent>)

    @Query("SELECT * FROM document_types ORDER BY name ASC")
    suspend fun getAllDocumentTypes(): List<CachedDocumentType>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertDocumentTypes(types: List<CachedDocumentType>)

    @Query("SELECT * FROM storage_paths ORDER BY name ASC")
    suspend fun getAllStoragePaths(): List<CachedStoragePath>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertStoragePaths(paths: List<CachedStoragePath>)

    @Query("DELETE FROM tags")
    suspend fun clearTags()

    @Query("DELETE FROM tags WHERE id = :id")
    suspend fun deleteTagById(id: Long)

    @Query("DELETE FROM correspondents")
    suspend fun clearCorrespondents()

    @Query("DELETE FROM correspondents WHERE id = :id")
    suspend fun deleteCorrespondentById(id: Long)

    @Query("DELETE FROM document_types")
    suspend fun clearDocumentTypes()

    @Query("DELETE FROM document_types WHERE id = :id")
    suspend fun deleteDocumentTypeById(id: Long)

    @Query("DELETE FROM storage_paths")
    suspend fun clearStoragePaths()

    @Query("DELETE FROM storage_paths WHERE id = :id")
    suspend fun deleteStoragePathById(id: Long)
}

@Dao
interface UploadQueueDao {
    @Query("SELECT * FROM upload_queue ORDER BY createdAt ASC")
    suspend fun getQueue(): List<UploadQueueItem>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertItem(item: UploadQueueItem): Long

    @Update
    suspend fun updateItem(item: UploadQueueItem)

    @Query("DELETE FROM upload_queue WHERE id = :id")
    suspend fun deleteById(id: Int)
}

@Database(
    entities = [
        CachedDocument::class,
        CachedTag::class,
        CachedCorrespondent::class,
        CachedDocumentType::class,
        CachedStoragePath::class,
        UploadQueueItem::class
    ],
    version = 1,
    exportSchema = false
)
@TypeConverters(RoomConverters::class)
abstract class AppDatabase : RoomDatabase() {
    abstract fun documentDao(): DocumentDao
    abstract fun metadataDao(): MetadataDao
    abstract fun uploadQueueDao(): UploadQueueDao
}
