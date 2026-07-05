package com.husni.paperlessmobile.data

import android.content.Context
import androidx.room.Room
import com.husni.paperlessmobile.data.api.*
import com.husni.paperlessmobile.data.db.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaTypeOrNull
import okhttp3.MultipartBody
import okhttp3.RequestBody.Companion.asRequestBody
import okhttp3.RequestBody.Companion.toRequestBody
import java.io.File

data class DocumentListResult(
    val results: List<CachedDocument>,
    val totalCount: Int,
    val hasNext: Boolean
)

interface DataRepository {
    val connectionManager: ConnectionManager
    val db: AppDatabase
    
    suspend fun testConnection(url: String, username: String, password: String, ignoreSsl: Boolean): String
    suspend fun getStatistics(): StatisticsResponse?
    suspend fun fetchDocuments(
        query: String? = null,
        tagId: Long? = null,
        correspondentId: Long? = null,
        typeId: Long? = null,
        page: Int? = null,
        pageSize: Int? = null,
        ordering: String? = null
    ): DocumentListResult
    suspend fun getDocumentFromCache(id: Long): CachedDocument?
    suspend fun updateDocument(id: Long, title: String, tags: List<Long>, correspondent: Long?, type: Long?, storagePath: Long?): ApiDocument
    suspend fun deleteDocument(id: Long)
    
    // Metadata getters
    suspend fun getTags(): List<CachedTag>
    suspend fun getCorrespondents(): List<CachedCorrespondent>
    suspend fun getDocumentTypes(): List<CachedDocumentType>
    suspend fun getStoragePaths(): List<CachedStoragePath>
    suspend fun syncMetadata()

    // Upload queue
    suspend fun addToUploadQueue(file: File, title: String?, tags: List<Long>?, correspondent: Long?, type: Long?, storagePath: Long?)
    suspend fun getUploadQueue(): List<UploadQueueItem>
    suspend fun processUploadQueue()
    suspend fun deleteQueueItem(id: Int)
    
    // File downloads
    suspend fun downloadDocument(id: Long, file: File)

    // Tag CRUD
    suspend fun createTag(name: String, color: String, isInbox: Boolean): CachedTag
    suspend fun updateTag(id: Long, name: String, color: String, isInbox: Boolean): CachedTag
    suspend fun deleteTag(id: Long)

    // Correspondent CRUD
    suspend fun createCorrespondent(name: String): CachedCorrespondent
    suspend fun updateCorrespondent(id: Long, name: String): CachedCorrespondent
    suspend fun deleteCorrespondent(id: Long)

    // Document Type CRUD
    suspend fun createDocumentType(name: String): CachedDocumentType
    suspend fun updateDocumentType(id: Long, name: String): CachedDocumentType
    suspend fun deleteDocumentType(id: Long)

    // Storage Path CRUD
    suspend fun createStoragePath(name: String, path: String?): CachedStoragePath
    suspend fun updateStoragePath(id: Long, name: String, path: String?): CachedStoragePath
    suspend fun deleteStoragePath(id: Long)

    // Trash CRUD
    suspend fun fetchTrashDocuments(query: String? = null, page: Int? = null, pageSize: Int? = null): DocumentListResult
    suspend fun restoreDocuments(ids: List<Long>)
    suspend fun emptyTrash(ids: List<Long>? = null)

    // Custom Fields CRUD
    suspend fun getCustomFields(): List<ApiCustomField>
    suspend fun createCustomField(name: String, dataType: String): ApiCustomField
    suspend fun updateCustomField(id: Long, name: String, dataType: String): ApiCustomField
    suspend fun deleteCustomField(id: Long)

    // Mail Accounts CRUD
    suspend fun getMailAccounts(): List<ApiMailAccount>
    suspend fun createMailAccount(name: String, server: String, port: Int, security: Int, user: String, pass: String, type: Int): ApiMailAccount
    suspend fun updateMailAccount(id: Long, name: String, server: String, port: Int, security: Int, user: String, pass: String, type: Int): ApiMailAccount
    suspend fun deleteMailAccount(id: Long)

    // Mail Rules CRUD
    suspend fun getMailRules(): List<ApiMailRule>
    suspend fun createMailRule(name: String, account: Long, order: Int, enabled: Boolean, folder: String, filterFrom: String?, filterTo: String?, filterSubject: String?, filterBody: String?): ApiMailRule
    suspend fun updateMailRule(id: Long, name: String, account: Long, order: Int, enabled: Boolean, folder: String, filterFrom: String?, filterTo: String?, filterSubject: String?, filterBody: String?): ApiMailRule
    suspend fun deleteMailRule(id: Long)

    // Workflows CRUD
    suspend fun getWorkflows(): List<ApiWorkflow>
    suspend fun createWorkflow(name: String, order: Int, enabled: Boolean): ApiWorkflow
    suspend fun updateWorkflow(id: Long, name: String, order: Int, enabled: Boolean): ApiWorkflow
    suspend fun deleteWorkflow(id: Long)

    // System Status
    suspend fun getSystemStatus(): ApiSystemStatus

    // User Profile
    suspend fun getProfile(): ApiProfile
}

class DefaultDataRepository(private val context: Context) : DataRepository {

    override val connectionManager = ConnectionManager(context)
    
    override val db: AppDatabase = Room.databaseBuilder(
        context.applicationContext,
        AppDatabase::class.java,
        "paperless_db"
    ).fallbackToDestructiveMigration().build()

    private var cachedApi: PaperlessApi? = null
    private var cachedUrl: String = ""

    private fun getApi(): PaperlessApi {
        val currentUrl = connectionManager.serverUrl
        if (currentUrl.isEmpty()) {
            throw IllegalStateException("Server URL is not configured.")
        }
        val api = cachedApi
        if (api != null && currentUrl == cachedUrl) {
            return api
        }
        
        val retrofit = retrofit2.Retrofit.Builder()
            .baseUrl(currentUrl)
            .client(connectionManager.getOkHttpClient())
            .addConverterFactory(retrofit2.converter.gson.GsonConverterFactory.create())
            .build()
        
        val newApi = retrofit.create(PaperlessApi::class.java)
        cachedApi = newApi
        cachedUrl = currentUrl
        return newApi
    }

    override suspend fun testConnection(url: String, username: String, password: String, ignoreSsl: Boolean): String = withContext(Dispatchers.IO) {
        // We will create a temp network client to check connectivity and fetch token
        val normalizedUrl = if (url.isNotEmpty() && !url.endsWith("/")) "$url/" else url
        
        val dummyManager = ConnectionManager(context).apply {
            this.serverUrl = normalizedUrl
            this.ignoreSslErrors = ignoreSsl
        }

        val retrofit = retrofit2.Retrofit.Builder()
            .baseUrl(normalizedUrl)
            .client(dummyManager.getOkHttpClient())
            .addConverterFactory(retrofit2.converter.gson.GsonConverterFactory.create())
            .build()

        val api = retrofit.create(PaperlessApi::class.java)
        val response = api.login(TokenRequest(username, password))
        return@withContext response.token
    }

    override suspend fun getStatistics(): StatisticsResponse? = withContext(Dispatchers.IO) {
        try {
            getApi().getStatistics()
        } catch (e: Exception) {
            e.printStackTrace()
            null
        }
    }

    override suspend fun fetchDocuments(
        query: String?,
        tagId: Long?,
        correspondentId: Long?,
        typeId: Long?,
        page: Int?,
        pageSize: Int?,
        ordering: String?
    ): DocumentListResult = withContext(Dispatchers.IO) {
        try {
            val response = getApi().getDocuments(
                query = query,
                tagIds = tagId?.toString(),
                correspondentId = correspondentId,
                documentTypeId = typeId,
                page = page,
                pageSize = pageSize,
                ordering = ordering
            )
            val cachedDocs = response.results.map {
                CachedDocument(
                    id = it.id,
                    title = it.title,
                    content = it.content,
                    tags = it.tags,
                    correspondent = it.correspondent,
                    documentType = it.documentType,
                    storagePath = it.storagePath,
                    created = it.created,
                    modified = it.modified,
                    added = it.added
                )
            }
            if ((page == null || page == 1) && query == null && tagId == null && correspondentId == null && typeId == null) {
                // If it's a general load of page 1, update the cache database
                db.documentDao().clearAll()
                db.documentDao().insertDocuments(cachedDocs)
            } else {
                // For other pages or queries, insert items into the cache database
                db.documentDao().insertDocuments(cachedDocs)
            }
            return@withContext DocumentListResult(
                results = cachedDocs,
                totalCount = response.count,
                hasNext = response.next != null
            )
        } catch (e: Exception) {
            e.printStackTrace()
            // Fallback to local cache if error
            val localDocs = db.documentDao().getAllDocuments()
            return@withContext DocumentListResult(
                results = localDocs,
                totalCount = localDocs.size,
                hasNext = false
            )
        }
    }

    override suspend fun getDocumentFromCache(id: Long): CachedDocument? = withContext(Dispatchers.IO) {
        return@withContext db.documentDao().getDocumentById(id)
    }

    override suspend fun updateDocument(
        id: Long,
        title: String,
        tags: List<Long>,
        correspondent: Long?,
        type: Long?,
        storagePath: Long?
    ): ApiDocument = withContext(Dispatchers.IO) {
        val updates = mutableMapOf<String, Any?>()
        updates["title"] = title
        updates["tags"] = tags
        updates["correspondent"] = correspondent
        updates["document_type"] = type
        updates["storage_path"] = storagePath
        
        val updated = getApi().updateDocument(id, updates)
        
        // Update local database
        db.documentDao().insertDocuments(listOf(
            CachedDocument(
                id = updated.id,
                title = updated.title,
                content = updated.content,
                tags = updated.tags,
                correspondent = updated.correspondent,
                documentType = updated.documentType,
                storagePath = updated.storagePath,
                created = updated.created,
                modified = updated.modified,
                added = updated.added
            )
        ))
        
        return@withContext updated
    }

    override suspend fun deleteDocument(id: Long): Unit = withContext(Dispatchers.IO) {
        getApi().deleteDocument(id)
        db.documentDao().deleteDocumentById(id)
    }

    override suspend fun getTags(): List<CachedTag> = withContext(Dispatchers.IO) {
        val cached = db.metadataDao().getAllTags()
        if (cached.isEmpty()) {
            syncMetadata()
            return@withContext db.metadataDao().getAllTags()
        }
        return@withContext cached
    }

    override suspend fun getCorrespondents(): List<CachedCorrespondent> = withContext(Dispatchers.IO) {
        val cached = db.metadataDao().getAllCorrespondents()
        if (cached.isEmpty()) {
            syncMetadata()
            return@withContext db.metadataDao().getAllCorrespondents()
        }
        return@withContext cached
    }

    override suspend fun getDocumentTypes(): List<CachedDocumentType> = withContext(Dispatchers.IO) {
        val cached = db.metadataDao().getAllDocumentTypes()
        if (cached.isEmpty()) {
            syncMetadata()
            return@withContext db.metadataDao().getAllDocumentTypes()
        }
        return@withContext cached
    }

    override suspend fun getStoragePaths(): List<CachedStoragePath> = withContext(Dispatchers.IO) {
        val cached = db.metadataDao().getAllStoragePaths()
        if (cached.isEmpty()) {
            syncMetadata()
            return@withContext db.metadataDao().getAllStoragePaths()
        }
        return@withContext cached
    }

    override suspend fun syncMetadata(): Unit = withContext(Dispatchers.IO) {
        try {
            val api = getApi()
            
            val tags = api.getTags().results.map { CachedTag(it.id, it.slug, it.name, it.color, it.isInbox) }
            db.metadataDao().clearTags()
            db.metadataDao().insertTags(tags)

            val correspondents = api.getCorrespondents().results.map { CachedCorrespondent(it.id, it.slug, it.name) }
            db.metadataDao().clearCorrespondents()
            db.metadataDao().insertCorrespondents(correspondents)

            val types = api.getDocumentTypes().results.map { CachedDocumentType(it.id, it.slug, it.name) }
            db.metadataDao().clearDocumentTypes()
            db.metadataDao().insertDocumentTypes(types)

            val paths = api.getStoragePaths().results.map { CachedStoragePath(it.id, it.slug, it.name, it.path) }
            db.metadataDao().clearStoragePaths()
            db.metadataDao().insertStoragePaths(paths)
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    override suspend fun addToUploadQueue(
        file: File,
        title: String?,
        tags: List<Long>?,
        correspondent: Long?,
        type: Long?,
        storagePath: Long?
    ): Unit = withContext(Dispatchers.IO) {
        val item = UploadQueueItem(
            filePath = file.absolutePath,
            title = title,
            tags = tags,
            correspondent = correspondent,
            documentType = type,
            storagePath = storagePath,
            status = "PENDING",
            errorMessage = null
        )
        db.uploadQueueDao().insertItem(item)
    }

    override suspend fun getUploadQueue(): List<UploadQueueItem> = withContext(Dispatchers.IO) {
        return@withContext db.uploadQueueDao().getQueue()
    }

    override suspend fun deleteQueueItem(id: Int): Unit = withContext(Dispatchers.IO) {
        db.uploadQueueDao().deleteById(id)
    }

    override suspend fun processUploadQueue(): Unit = withContext(Dispatchers.IO) {
        val items = db.uploadQueueDao().getQueue().filter { it.status == "PENDING" || it.status == "FAILED" }
        for (item in items) {
            val file = File(item.filePath)
            if (!file.exists()) {
                db.uploadQueueDao().updateItem(item.copy(status = "FAILED", errorMessage = "File not found"))
                continue
            }
            
            db.uploadQueueDao().updateItem(item.copy(status = "UPLOADING"))
            try {
                val fileRequestBody = file.asRequestBody("application/pdf".toMediaTypeOrNull())
                val filePart = MultipartBody.Part.createFormData("document", file.name, fileRequestBody)
                
                val titlePart = item.title?.toRequestBody("text/plain".toMediaTypeOrNull())
                val correspondentPart = item.correspondent?.toString()?.toRequestBody("text/plain".toMediaTypeOrNull())
                val typePart = item.documentType?.toString()?.toRequestBody("text/plain".toMediaTypeOrNull())
                val storagePart = item.storagePath?.toString()?.toRequestBody("text/plain".toMediaTypeOrNull())
                
                val tagParts = item.tags?.map {
                    it.toString().toRequestBody("text/plain".toMediaTypeOrNull())
                }

                getApi().uploadDocument(
                    document = filePart,
                    title = titlePart,
                    tags = tagParts,
                    correspondent = correspondentPart,
                    documentType = typePart,
                    storagePath = storagePart
                )
                
                // Mark success
                db.uploadQueueDao().updateItem(item.copy(status = "SUCCESS", errorMessage = null))
            } catch (e: Exception) {
                e.printStackTrace()
                db.uploadQueueDao().updateItem(item.copy(status = "FAILED", errorMessage = e.localizedMessage))
            }
        }
    }

    override suspend fun downloadDocument(id: Long, file: File): Unit = withContext(Dispatchers.IO) {
        val responseBody = getApi().downloadDocument(id)
        responseBody.byteStream().use { inputStream ->
            file.outputStream().use { outputStream ->
                inputStream.copyTo(outputStream)
            }
        }
    }

    // Tag CRUD implementations
    override suspend fun createTag(name: String, color: String, isInbox: Boolean): CachedTag = withContext(Dispatchers.IO) {
        val body = mapOf(
            "name" to name,
            "color" to color,
            "is_inbox" to isInbox
        )
        val apiTag = getApi().createTag(body)
        val cached = CachedTag(apiTag.id, apiTag.slug, apiTag.name, apiTag.color, apiTag.isInbox)
        db.metadataDao().insertTags(listOf(cached))
        return@withContext cached
    }

    override suspend fun updateTag(id: Long, name: String, color: String, isInbox: Boolean): CachedTag = withContext(Dispatchers.IO) {
        val body = mapOf(
            "name" to name,
            "color" to color,
            "is_inbox" to isInbox
        )
        val apiTag = getApi().updateTag(id, body)
        val cached = CachedTag(apiTag.id, apiTag.slug, apiTag.name, apiTag.color, apiTag.isInbox)
        db.metadataDao().insertTags(listOf(cached))
        return@withContext cached
    }

    override suspend fun deleteTag(id: Long): Unit = withContext(Dispatchers.IO) {
        getApi().deleteTag(id)
        db.metadataDao().deleteTagById(id)
    }

    // Correspondent CRUD implementations
    override suspend fun createCorrespondent(name: String): CachedCorrespondent = withContext(Dispatchers.IO) {
        val body = mapOf("name" to name)
        val apiCorr = getApi().createCorrespondent(body)
        val cached = CachedCorrespondent(apiCorr.id, apiCorr.slug, apiCorr.name)
        db.metadataDao().insertCorrespondents(listOf(cached))
        return@withContext cached
    }

    override suspend fun updateCorrespondent(id: Long, name: String): CachedCorrespondent = withContext(Dispatchers.IO) {
        val body = mapOf("name" to name)
        val apiCorr = getApi().updateCorrespondent(id, body)
        val cached = CachedCorrespondent(apiCorr.id, apiCorr.slug, apiCorr.name)
        db.metadataDao().insertCorrespondents(listOf(cached))
        return@withContext cached
    }

    override suspend fun deleteCorrespondent(id: Long): Unit = withContext(Dispatchers.IO) {
        getApi().deleteCorrespondent(id)
        db.metadataDao().deleteCorrespondentById(id)
    }

    // Document Type CRUD implementations
    override suspend fun createDocumentType(name: String): CachedDocumentType = withContext(Dispatchers.IO) {
        val body = mapOf("name" to name)
        val apiType = getApi().createDocumentType(body)
        val cached = CachedDocumentType(apiType.id, apiType.slug, apiType.name)
        db.metadataDao().insertDocumentTypes(listOf(cached))
        return@withContext cached
    }

    override suspend fun updateDocumentType(id: Long, name: String): CachedDocumentType = withContext(Dispatchers.IO) {
        val body = mapOf("name" to name)
        val apiType = getApi().updateDocumentType(id, body)
        val cached = CachedDocumentType(apiType.id, apiType.slug, apiType.name)
        db.metadataDao().insertDocumentTypes(listOf(cached))
        return@withContext cached
    }

    override suspend fun deleteDocumentType(id: Long): Unit = withContext(Dispatchers.IO) {
        getApi().deleteDocumentType(id)
        db.metadataDao().deleteDocumentTypeById(id)
    }

    // Storage Path CRUD implementations
    override suspend fun createStoragePath(name: String, path: String?): CachedStoragePath = withContext(Dispatchers.IO) {
        val body = mapOf(
            "name" to name,
            "path" to path
        )
        val apiPath = getApi().createStoragePath(body)
        val cached = CachedStoragePath(apiPath.id, apiPath.slug, apiPath.name, apiPath.path)
        db.metadataDao().insertStoragePaths(listOf(cached))
        return@withContext cached
    }

    override suspend fun updateStoragePath(id: Long, name: String, path: String?): CachedStoragePath = withContext(Dispatchers.IO) {
        val body = mapOf(
            "name" to name,
            "path" to path
        )
        val apiPath = getApi().updateStoragePath(id, body)
        val cached = CachedStoragePath(apiPath.id, apiPath.slug, apiPath.name, apiPath.path)
        db.metadataDao().insertStoragePaths(listOf(cached))
        return@withContext cached
    }

    override suspend fun deleteStoragePath(id: Long): Unit = withContext(Dispatchers.IO) {
        getApi().deleteStoragePath(id)
        db.metadataDao().deleteStoragePathById(id)
    }

    // Trash CRUD implementations
    override suspend fun fetchTrashDocuments(query: String?, page: Int?, pageSize: Int?): DocumentListResult = withContext(Dispatchers.IO) {
        try {
            val response = getApi().getTrashDocuments(page = page, pageSize = pageSize, query = query)
            val cachedDocs = response.results.map {
                CachedDocument(
                    id = it.id,
                    title = it.title,
                    content = it.content,
                    tags = it.tags,
                    correspondent = it.correspondent,
                    documentType = it.documentType,
                    storagePath = it.storagePath,
                    created = it.created,
                    modified = it.modified,
                    added = it.added
                )
            }
            return@withContext DocumentListResult(
                results = cachedDocs,
                totalCount = response.count,
                hasNext = response.next != null
            )
        } catch (e: Exception) {
            e.printStackTrace()
            return@withContext DocumentListResult(emptyList(), 0, false)
        }
    }

    override suspend fun restoreDocuments(ids: List<Long>): Unit = withContext(Dispatchers.IO) {
        val body = mapOf(
            "action" to "restore",
            "documents" to ids
        )
        getApi().postTrashAction(body)
    }

    override suspend fun emptyTrash(ids: List<Long>?): Unit = withContext(Dispatchers.IO) {
        val body = mutableMapOf<String, Any?>("action" to "empty")
        if (ids != null) {
            body["documents"] = ids
        }
        getApi().postTrashAction(body)
    }

    // Custom Fields CRUD implementations
    override suspend fun getCustomFields(): List<ApiCustomField> = withContext(Dispatchers.IO) {
        return@withContext getApi().getCustomFields().results
    }

    override suspend fun createCustomField(name: String, dataType: String): ApiCustomField = withContext(Dispatchers.IO) {
        val body = mapOf(
            "name" to name,
            "data_type" to dataType
        )
        return@withContext getApi().createCustomField(body)
    }

    override suspend fun updateCustomField(id: Long, name: String, dataType: String): ApiCustomField = withContext(Dispatchers.IO) {
        val body = mapOf(
            "name" to name,
            "data_type" to dataType
        )
        return@withContext getApi().updateCustomField(id, body)
    }

    override suspend fun deleteCustomField(id: Long): Unit = withContext(Dispatchers.IO) {
        getApi().deleteCustomField(id)
    }

    // Mail Accounts CRUD implementations
    override suspend fun getMailAccounts(): List<ApiMailAccount> = withContext(Dispatchers.IO) {
        return@withContext getApi().getMailAccounts().results
    }

    override suspend fun createMailAccount(name: String, server: String, port: Int, security: Int, user: String, pass: String, type: Int): ApiMailAccount = withContext(Dispatchers.IO) {
        val body = mutableMapOf<String, Any>(
            "name" to name,
            "imap_server" to server,
            "imap_port" to port,
            "imap_security" to security,
            "username" to user,
            "account_type" to type,
            "is_token" to false
        )
        if (pass.isNotEmpty()) {
            body["password"] = pass
        }
        return@withContext getApi().createMailAccount(body)
    }

    override suspend fun updateMailAccount(id: Long, name: String, server: String, port: Int, security: Int, user: String, pass: String, type: Int): ApiMailAccount = withContext(Dispatchers.IO) {
        val body = mutableMapOf<String, Any>(
            "name" to name,
            "imap_server" to server,
            "imap_port" to port,
            "imap_security" to security,
            "username" to user,
            "account_type" to type,
            "is_token" to false
        )
        if (pass.isNotEmpty()) {
            body["password"] = pass
        }
        return@withContext getApi().updateMailAccount(id, body)
    }

    override suspend fun deleteMailAccount(id: Long): Unit = withContext(Dispatchers.IO) {
        getApi().deleteMailAccount(id)
    }

    // Mail Rules CRUD implementations
    override suspend fun getMailRules(): List<ApiMailRule> = withContext(Dispatchers.IO) {
        return@withContext getApi().getMailRules().results
    }

    override suspend fun createMailRule(name: String, account: Long, order: Int, enabled: Boolean, folder: String, filterFrom: String?, filterTo: String?, filterSubject: String?, filterBody: String?): ApiMailRule = withContext(Dispatchers.IO) {
        val body = mutableMapOf<String, Any?>(
            "name" to name,
            "account" to account,
            "order" to order,
            "enabled" to enabled,
            "folder" to folder,
            "filter_from" to filterFrom,
            "filter_to" to filterTo,
            "filter_subject" to filterSubject,
            "filter_body" to filterBody,
            "assign_title_from" to 1,
            "attachment_type" to 1,
            "action" to 3, // MARK READ
            "pdf_layout" to 0,
            "stop_processing" to false,
            "assign_owner_from_rule" to false
        )
        return@withContext getApi().createMailRule(body)
    }

    override suspend fun updateMailRule(id: Long, name: String, account: Long, order: Int, enabled: Boolean, folder: String, filterFrom: String?, filterTo: String?, filterSubject: String?, filterBody: String?): ApiMailRule = withContext(Dispatchers.IO) {
        val body = mutableMapOf<String, Any?>(
            "name" to name,
            "account" to account,
            "order" to order,
            "enabled" to enabled,
            "folder" to folder,
            "filter_from" to filterFrom,
            "filter_to" to filterTo,
            "filter_subject" to filterSubject,
            "filter_body" to filterBody,
            "assign_title_from" to 1,
            "attachment_type" to 1,
            "action" to 3,
            "pdf_layout" to 0,
            "stop_processing" to false,
            "assign_owner_from_rule" to false
        )
        return@withContext getApi().updateMailRule(id, body)
    }

    override suspend fun deleteMailRule(id: Long): Unit = withContext(Dispatchers.IO) {
        getApi().deleteMailRule(id)
    }

    // Workflows CRUD implementations
    override suspend fun getWorkflows(): List<ApiWorkflow> = withContext(Dispatchers.IO) {
        return@withContext getApi().getWorkflows().results
    }

    override suspend fun createWorkflow(name: String, order: Int, enabled: Boolean): ApiWorkflow = withContext(Dispatchers.IO) {
        val body = mapOf(
            "name" to name,
            "order" to order,
            "enabled" to enabled
        )
        return@withContext getApi().createWorkflow(body)
    }

    override suspend fun updateWorkflow(id: Long, name: String, order: Int, enabled: Boolean): ApiWorkflow = withContext(Dispatchers.IO) {
        val body = mapOf(
            "name" to name,
            "order" to order,
            "enabled" to enabled
        )
        return@withContext getApi().updateWorkflow(id, body)
    }

    override suspend fun deleteWorkflow(id: Long): Unit = withContext(Dispatchers.IO) {
        getApi().deleteWorkflow(id)
    }

    // System Status implementations
    override suspend fun getSystemStatus(): ApiSystemStatus = withContext(Dispatchers.IO) {
        return@withContext getApi().getSystemStatus()
    }

    // User Profile implementations
    override suspend fun getProfile(): ApiProfile = withContext(Dispatchers.IO) {
        return@withContext getApi().getProfile()
    }
}
