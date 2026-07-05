package com.husni.paperlessmobile.data.api

import okhttp3.MultipartBody
import okhttp3.RequestBody
import okhttp3.ResponseBody
import retrofit2.Response
import retrofit2.http.*

interface PaperlessApi {

    @POST("api/token/")
    suspend fun login(
        @Body request: TokenRequest
    ): TokenResponse

    @GET("api/statistics/")
    suspend fun getStatistics(): StatisticsResponse

    @GET("api/documents/")
    suspend fun getDocuments(
        @Query("page") page: Int? = null,
        @Query("page_size") pageSize: Int? = null,
        @Query("query") query: String? = null,
        @Query("tags__id__in") tagIds: String? = null,
        @Query("correspondent__id") correspondentId: Long? = null,
        @Query("document_type__id") documentTypeId: Long? = null,
        @Query("storage_path__id") storagePathId: Long? = null,
        @Query("ordering") ordering: String? = null
    ): DocumentListResponse

    @GET("api/documents/{id}/")
    suspend fun getDocument(
        @Path("id") id: Long
    ): ApiDocument

    @PATCH("api/documents/{id}/")
    suspend fun updateDocument(
        @Path("id") id: Long,
        @Body updates: Map<String, @JvmSuppressWildcards Any?>
    ): ApiDocument

    @DELETE("api/documents/{id}/")
    suspend fun deleteDocument(
        @Path("id") id: Long
    ): Response<Unit>

    @Multipart
    @POST("api/documents/post_document/")
    suspend fun uploadDocument(
        @Part document: MultipartBody.Part,
        @Part("title") title: RequestBody? = null,
        @Part("tags") tags: List<@JvmSuppressWildcards RequestBody>? = null,
        @Part("correspondent") correspondent: RequestBody? = null,
        @Part("document_type") documentType: RequestBody? = null,
        @Part("storage_path") storagePath: RequestBody? = null
    ): ResponseBody

    @GET("api/tags/")
    suspend fun getTags(
        @Query("page") page: Int? = null,
        @Query("page_size") pageSize: Int? = 1000
    ): GenericListResponse<ApiTag>

    @GET("api/correspondents/")
    suspend fun getCorrespondents(
        @Query("page") page: Int? = null,
        @Query("page_size") pageSize: Int? = 1000
    ): GenericListResponse<ApiCorrespondent>

    @GET("api/document_types/")
    suspend fun getDocumentTypes(
        @Query("page") page: Int? = null,
        @Query("page_size") pageSize: Int? = 1000
    ): GenericListResponse<ApiDocumentType>

    @GET("api/storage_paths/")
    suspend fun getStoragePaths(
        @Query("page") page: Int? = null,
        @Query("page_size") pageSize: Int? = 1000
    ): GenericListResponse<ApiStoragePath>

    @Streaming
    @GET("api/documents/{id}/download/")
    suspend fun downloadDocument(
        @Path("id") id: Long
    ): ResponseBody

    // Tags CRUD
    @POST("api/tags/")
    suspend fun createTag(
        @Body body: Map<String, @JvmSuppressWildcards Any?>
    ): ApiTag

    @PATCH("api/tags/{id}/")
    suspend fun updateTag(
        @Path("id") id: Long,
        @Body body: Map<String, @JvmSuppressWildcards Any?>
    ): ApiTag

    @DELETE("api/tags/{id}/")
    suspend fun deleteTag(
        @Path("id") id: Long
    ): Response<Unit>

    // Correspondents CRUD
    @POST("api/correspondents/")
    suspend fun createCorrespondent(
        @Body body: Map<String, @JvmSuppressWildcards Any?>
    ): ApiCorrespondent

    @PATCH("api/correspondents/{id}/")
    suspend fun updateCorrespondent(
        @Path("id") id: Long,
        @Body body: Map<String, @JvmSuppressWildcards Any?>
    ): ApiCorrespondent

    @DELETE("api/correspondents/{id}/")
    suspend fun deleteCorrespondent(
        @Path("id") id: Long
    ): Response<Unit>

    // Document Types CRUD
    @POST("api/document_types/")
    suspend fun createDocumentType(
        @Body body: Map<String, @JvmSuppressWildcards Any?>
    ): ApiDocumentType

    @PATCH("api/document_types/{id}/")
    suspend fun updateDocumentType(
        @Path("id") id: Long,
        @Body body: Map<String, @JvmSuppressWildcards Any?>
    ): ApiDocumentType

    @DELETE("api/document_types/{id}/")
    suspend fun deleteDocumentType(
        @Path("id") id: Long
    ): Response<Unit>

    // Storage Paths CRUD
    @POST("api/storage_paths/")
    suspend fun createStoragePath(
        @Body body: Map<String, @JvmSuppressWildcards Any?>
    ): ApiStoragePath

    @PATCH("api/storage_paths/{id}/")
    suspend fun updateStoragePath(
        @Path("id") id: Long,
        @Body body: Map<String, @JvmSuppressWildcards Any?>
    ): ApiStoragePath

    @DELETE("api/storage_paths/{id}/")
    suspend fun deleteStoragePath(
        @Path("id") id: Long
    ): Response<Unit>

    // Trash
    @GET("api/trash/")
    suspend fun getTrashDocuments(
        @Query("page") page: Int? = null,
        @Query("page_size") pageSize: Int? = null,
        @Query("query") query: String? = null
    ): DocumentListResponse

    @POST("api/trash/")
    suspend fun postTrashAction(
        @Body body: Map<String, @JvmSuppressWildcards Any?>
    ): Response<Map<String, Any>>

    // Custom Fields CRUD
    @GET("api/custom_fields/")
    suspend fun getCustomFields(
        @Query("page") page: Int? = null,
        @Query("page_size") pageSize: Int? = 1000
    ): GenericListResponse<ApiCustomField>

    @POST("api/custom_fields/")
    suspend fun createCustomField(
        @Body body: Map<String, @JvmSuppressWildcards Any?>
    ): ApiCustomField

    @PATCH("api/custom_fields/{id}/")
    suspend fun updateCustomField(
        @Path("id") id: Long,
        @Body body: Map<String, @JvmSuppressWildcards Any?>
    ): ApiCustomField

    @DELETE("api/custom_fields/{id}/")
    suspend fun deleteCustomField(
        @Path("id") id: Long
    ): Response<Unit>

    // Mail Accounts CRUD
    @GET("api/mail_accounts/")
    suspend fun getMailAccounts(
        @Query("page") page: Int? = null,
        @Query("page_size") pageSize: Int? = 1000
    ): GenericListResponse<ApiMailAccount>

    @POST("api/mail_accounts/")
    suspend fun createMailAccount(
        @Body body: Map<String, @JvmSuppressWildcards Any?>
    ): ApiMailAccount

    @PATCH("api/mail_accounts/{id}/")
    suspend fun updateMailAccount(
        @Path("id") id: Long,
        @Body body: Map<String, @JvmSuppressWildcards Any?>
    ): ApiMailAccount

    @DELETE("api/mail_accounts/{id}/")
    suspend fun deleteMailAccount(
        @Path("id") id: Long
    ): Response<Unit>

    // Mail Rules CRUD
    @GET("api/mail_rules/")
    suspend fun getMailRules(
        @Query("page") page: Int? = null,
        @Query("page_size") pageSize: Int? = 1000
    ): GenericListResponse<ApiMailRule>

    @POST("api/mail_rules/")
    suspend fun createMailRule(
        @Body body: Map<String, @JvmSuppressWildcards Any?>
    ): ApiMailRule

    @PATCH("api/mail_rules/{id}/")
    suspend fun updateMailRule(
        @Path("id") id: Long,
        @Body body: Map<String, @JvmSuppressWildcards Any?>
    ): ApiMailRule

    @DELETE("api/mail_rules/{id}/")
    suspend fun deleteMailRule(
        @Path("id") id: Long
    ): Response<Unit>

    // Workflows CRUD
    @GET("api/workflows/")
    suspend fun getWorkflows(
        @Query("page") page: Int? = null,
        @Query("page_size") pageSize: Int? = 1000
    ): GenericListResponse<ApiWorkflow>

    @POST("api/workflows/")
    suspend fun createWorkflow(
        @Body body: Map<String, @JvmSuppressWildcards Any?>
    ): ApiWorkflow

    @PATCH("api/workflows/{id}/")
    suspend fun updateWorkflow(
        @Path("id") id: Long,
        @Body body: Map<String, @JvmSuppressWildcards Any?>
    ): ApiWorkflow

    @DELETE("api/workflows/{id}/")
    suspend fun deleteWorkflow(
        @Path("id") id: Long
    ): Response<Unit>

    @GET("api/status/")
    suspend fun getSystemStatus(): ApiSystemStatus

    @GET("api/profile/")
    suspend fun getProfile(): ApiProfile
}

