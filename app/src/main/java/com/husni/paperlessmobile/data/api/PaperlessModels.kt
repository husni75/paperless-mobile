package com.husni.paperlessmobile.data.api

import com.google.gson.annotations.SerializedName

data class TokenRequest(
    val username: String,
    val password: String
)

data class TokenResponse(
    val token: String
)

data class StatisticsResponse(
    @SerializedName("documents_total") val documentsTotal: Long,
    @SerializedName("documents_inbox") val documentsInbox: Long,
    @SerializedName("inbox_tag") val inboxTag: Long?,
    @SerializedName("document_types_total") val documentTypesTotal: Long?,
    @SerializedName("tags_total") val tagsTotal: Long?
)

data class DocumentListResponse(
    val count: Int,
    val next: String?,
    val previous: String?,
    val results: List<ApiDocument>
)

data class ApiDocument(
    val id: Long,
    val title: String,
    val content: String?,
    val tags: List<Long>,
    val correspondent: Long?,
    @SerializedName("document_type") val documentType: Long?,
    @SerializedName("storage_path") val storagePath: Long?,
    val created: String,
    val modified: String?,
    val added: String?
)

data class ApiTag(
    val id: Long,
    val slug: String,
    val name: String,
    val color: String,
    @SerializedName("is_inbox") val isInbox: Boolean
)

data class ApiCorrespondent(
    val id: Long,
    val slug: String,
    val name: String
)

data class ApiDocumentType(
    val id: Long,
    val slug: String,
    val name: String
)

data class ApiStoragePath(
    val id: Long,
    val slug: String,
    val name: String,
    val path: String?
)

data class GenericListResponse<T>(
    val count: Int,
    val next: String?,
    val previous: String?,
    val results: List<T>
)

data class ApiCustomField(
    val id: Long,
    val name: String,
    @SerializedName("data_type") val dataType: String,
    @SerializedName("document_count") val documentCount: Int? = null
)

data class ApiMailAccount(
    val id: Long,
    val name: String,
    @SerializedName("imap_server") val imapServer: String,
    @SerializedName("imap_port") val imapPort: Int,
    @SerializedName("imap_security") val imapSecurity: Int,
    val username: String,
    @SerializedName("account_type") val accountType: Int
)

data class ApiMailRule(
    val id: Long,
    val name: String,
    val account: Long,
    val order: Int,
    val enabled: Boolean,
    val folder: String,
    @SerializedName("filter_from") val filterFrom: String? = null,
    @SerializedName("filter_to") val filterTo: String? = null,
    @SerializedName("filter_subject") val filterSubject: String? = null,
    @SerializedName("filter_body") val filterBody: String? = null
)

data class ApiWorkflow(
    val id: Long,
    val name: String,
    val order: Int,
    val enabled: Boolean
)

data class ApiSystemStatus(
    @SerializedName("pngx_version") val pngxVersion: String,
    @SerializedName("server_os") val serverOs: String,
    @SerializedName("install_type") val installType: String,
    val storage: ApiStorageInfo,
    val database: ApiDatabaseInfo,
    val tasks: ApiTasksInfo
)

data class ApiStorageInfo(
    val total: Long,
    val available: Long
)

data class ApiDatabaseInfo(
    val type: String,
    val url: String,
    val status: String,
    val error: String? = null
)

data class ApiTasksInfo(
    @SerializedName("redis_status") val redisStatus: String,
    @SerializedName("celery_status") val celeryStatus: String,
    @SerializedName("index_status") val indexStatus: String,
    @SerializedName("classifier_status") val classifierStatus: String,
    @SerializedName("sanity_check_status") val sanityCheckStatus: String
)

data class ApiProfile(
    val email: String,
    @SerializedName("first_name") val firstName: String,
    @SerializedName("last_name") val lastName: String,
    @SerializedName("is_mfa_enabled") val isMfaEnabled: Boolean,
    @SerializedName("auth_token") val authToken: String? = null
)



