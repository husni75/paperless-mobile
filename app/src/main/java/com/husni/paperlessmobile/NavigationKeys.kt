package com.husni.paperlessmobile

import androidx.navigation3.runtime.NavKey
import kotlinx.serialization.Serializable

@Serializable data object Login : NavKey
@Serializable data object Dashboard : NavKey
@Serializable data object DocumentList : NavKey
@Serializable data class DocumentDetail(val documentId: Long) : NavKey
@Serializable data object UploadQueue : NavKey
@Serializable data object Settings : NavKey
@Serializable data class MetadataList(val type: String) : NavKey
@Serializable data object Trash : NavKey
@Serializable data object SystemStatus : NavKey
@Serializable data object MyProfile : NavKey
@Serializable data object ScanDocument : NavKey



