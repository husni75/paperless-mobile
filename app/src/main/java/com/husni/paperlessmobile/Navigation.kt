package com.husni.paperlessmobile

import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.navigation3.runtime.entryProvider
import androidx.navigation3.runtime.rememberNavBackStack
import androidx.navigation3.ui.NavDisplay
import com.husni.paperlessmobile.data.DefaultDataRepository
import com.husni.paperlessmobile.ui.screens.*

@Composable
fun MainNavigation() {
    val context = LocalContext.current.applicationContext
    val repository = remember { DefaultDataRepository(context) }

    val startDestination = remember {
        if (repository.connectionManager.isConfigured) Dashboard else Login
    }

    val backStack = rememberNavBackStack(startDestination)

    NavDisplay(
        backStack = backStack,
        onBack = {
            if (backStack.size > 1) {
                backStack.removeLastOrNull()
            }
        },
        entryProvider = entryProvider {
            
            // Login Screen
            entry<Login> {
                LoginScreen(
                    repository = repository,
                    onNavigateToDashboard = {
                        backStack.add(Dashboard)
                    },
                    modifier = Modifier.safeDrawingPadding()
                )
            }

            // Dashboard Screen
            entry<Dashboard> {
                DashboardScreen(
                    repository = repository,
                    onNavigateToSettings = {
                        backStack.add(Settings)
                    },
                    onNavigateToMyProfile = {
                        backStack.add(MyProfile)
                    },
                    onNavigateToDocumentList = {
                        backStack.add(DocumentList)
                    },
                    onNavigateToDocumentDetail = { documentId ->
                        backStack.add(DocumentDetail(documentId))
                    },
                    onNavigateToUploadQueue = {
                        backStack.add(UploadQueue)
                    },
                    onNavigateToScanDocument = {
                        backStack.add(ScanDocument)
                    },
                    modifier = Modifier.safeDrawingPadding()
                )
            }

            // Document List Screen
            entry<DocumentList> {
                DocumentListScreen(
                    repository = repository,
                    onNavigateToDetail = { documentId ->
                        backStack.add(DocumentDetail(documentId))
                    },
                    onBack = {
                        if (backStack.size > 1) backStack.removeLastOrNull()
                    },
                    modifier = Modifier.safeDrawingPadding()
                )
            }

            // Document Detail Screen
            entry<DocumentDetail> { key ->
                DocumentDetailScreen(
                    documentId = key.documentId,
                    repository = repository,
                    onBack = {
                        if (backStack.size > 1) backStack.removeLastOrNull()
                    },
                    modifier = Modifier.safeDrawingPadding()
                )
            }

            // Upload Queue Screen
            entry<UploadQueue> {
                UploadQueueScreen(
                    repository = repository,
                    onBack = {
                        if (backStack.size > 1) backStack.removeLastOrNull()
                    },
                    modifier = Modifier.safeDrawingPadding()
                )
            }

            // Settings Screen
            entry<Settings> {
                SettingsScreen(
                    repository = repository,
                    onLogout = {
                        // Clear backstack and go to Login
                        backStack.clear()
                        backStack.add(Login)
                    },
                    onBack = {
                        if (backStack.size > 1) backStack.removeLastOrNull()
                    },
                    onNavigateToMetadataList = { type ->
                        backStack.add(MetadataList(type))
                    },
                    onNavigateToTrash = {
                        backStack.add(Trash)
                    },
                    onNavigateToSystemStatus = {
                        backStack.add(SystemStatus)
                    },
                    onNavigateToMyProfile = {
                        backStack.add(MyProfile)
                    },
                    modifier = Modifier.safeDrawingPadding()
                )
            }

            // Metadata List Screen
            entry<MetadataList> { key ->
                MetadataListScreen(
                    type = key.type,
                    repository = repository,
                    onBack = {
                        if (backStack.size > 1) backStack.removeLastOrNull()
                    },
                    modifier = Modifier.safeDrawingPadding()
                )
            }

            // Trash Screen
            entry<Trash> {
                TrashScreen(
                    repository = repository,
                    onBack = {
                        if (backStack.size > 1) backStack.removeLastOrNull()
                    },
                    modifier = Modifier.safeDrawingPadding()
                )
            }

            // System Status Screen
            entry<SystemStatus> {
                SystemStatusScreen(
                    repository = repository,
                    onBack = {
                        if (backStack.size > 1) backStack.removeLastOrNull()
                    },
                    modifier = Modifier.safeDrawingPadding()
                )
            }

            // My Profile Screen
            entry<MyProfile> {
                MyProfileScreen(
                    repository = repository,
                    onLogout = {
                        backStack.clear()
                        backStack.add(Login)
                    },
                    onBack = {
                        if (backStack.size > 1) backStack.removeLastOrNull()
                    },
                    modifier = Modifier.safeDrawingPadding()
                )
            }

            // Scan Document Screen
            entry<ScanDocument> {
                ScanDocumentScreen(
                    repository = repository,
                    onBack = {
                        if (backStack.size > 1) backStack.removeLastOrNull()
                    },
                    modifier = Modifier.safeDrawingPadding()
                )
            }
        }
    )
}
