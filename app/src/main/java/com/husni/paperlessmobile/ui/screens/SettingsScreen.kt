package com.husni.paperlessmobile.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.text.style.TextOverflow
import com.husni.paperlessmobile.data.DataRepository
import com.husni.paperlessmobile.theme.DarkPrimary
import com.husni.paperlessmobile.theme.DarkSecondary
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.ui.window.Dialog
import com.husni.paperlessmobile.getLocalizedString
import android.hardware.biometrics.BiometricManager
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    repository: DataRepository,
    onLogout: () -> Unit,
    onBack: () -> Unit,
    onNavigateToMetadataList: (String) -> Unit,
    onNavigateToTrash: () -> Unit,
    onNavigateToSystemStatus: () -> Unit,
    onNavigateToMyProfile: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    
    var ignoreSsl by remember { mutableStateOf(repository.connectionManager.ignoreSslErrors) }
    var themeMode by remember { mutableStateOf(repository.connectionManager.themeMode) }
    var language by remember { mutableStateOf(repository.connectionManager.language) }
    var isBiometricsEnabled by remember { mutableStateOf(repository.connectionManager.isBiometricsEnabled) }
    var isSyncing by remember { mutableStateOf(false) }

    var activeMenuDialog by remember { mutableStateOf<String?>(null) } // "THEME", "LANGUAGE" or null

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(getLocalizedString("settings", language), color = Color.White, fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.Default.ArrowBack, contentDescription = "Back", tint = Color.White)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.primary
                )
            )
        },
        containerColor = MaterialTheme.colorScheme.background
    ) { innerPadding ->
        Column(
            modifier = modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Connection Info Header / Clickable Profile Card
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onNavigateToMyProfile() },
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = getLocalizedString("connected_server", language),
                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f),
                            fontSize = 12.sp
                        )
                        Text(
                            text = repository.connectionManager.serverUrl,
                            color = MaterialTheme.colorScheme.onSurface,
                            fontWeight = FontWeight.Bold,
                            fontSize = 16.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = "${getLocalizedString("logged_in_as", language)}: ${repository.connectionManager.username}",
                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.8f),
                            fontSize = 14.sp
                        )
                    }
                    Icon(
                        imageVector = Icons.Default.ChevronRight,
                        contentDescription = "View Profile",
                        tint = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
                    )
                }
            }

            // Sync Section
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(getLocalizedString("sync_metadata", language), color = MaterialTheme.colorScheme.onSurface, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                            Text(getLocalizedString("sync_desc", language), color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f), fontSize = 11.sp)
                        }

                        Button(
                            onClick = {
                                if (isSyncing) return@Button
                                isSyncing = true
                                scope.launch {
                                    try {
                                        repository.syncMetadata()
                                        ScaffoldMessenger.showSnackbar(context, "Metadata synced successfully")
                                    } catch (e: Exception) {
                                        e.printStackTrace()
                                        ScaffoldMessenger.showSnackbar(context, "Sync failed: ${e.localizedMessage}")
                                    } finally {
                                        isSyncing = false
                                    }
                                }
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = DarkSecondary)
                        ) {
                            if (isSyncing) {
                                CircularProgressIndicator(color = Color.White, modifier = Modifier.size(20.dp))
                            } else {
                                Text(getLocalizedString("sync_now", language), color = Color.White)
                            }
                        }
                    }

                    Divider(color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.1f), modifier = Modifier.padding(vertical = 12.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(getLocalizedString("bypass_ssl", language), color = MaterialTheme.colorScheme.onSurface, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                            Text(getLocalizedString("bypass_desc", language), color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f), fontSize = 11.sp)
                        }

                        Switch(
                            checked = ignoreSsl,
                            onCheckedChange = {
                                ignoreSsl = it
                                repository.connectionManager.ignoreSslErrors = it
                            },
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = DarkSecondary,
                                checkedTrackColor = DarkSecondary.copy(alpha = 0.5f)
                            )
                        )
                    }
                }
            }

            // Metadata Management Section
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = getLocalizedString("manage_metadata", language),
                        color = MaterialTheme.colorScheme.secondary,
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp,
                        modifier = Modifier.padding(bottom = 8.dp)
                    )

                    // Tags
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onNavigateToMetadataList("TAG") }
                            .padding(vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.Label, contentDescription = null, tint = DarkSecondary)
                            Spacer(modifier = Modifier.width(12.dp))
                            Text(getLocalizedString("tags_title", language), color = MaterialTheme.colorScheme.onSurface, fontWeight = FontWeight.SemiBold, fontSize = 15.sp)
                        }
                        Icon(Icons.Default.ChevronRight, contentDescription = null, tint = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f))
                    }

                    Divider(color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.1f), modifier = Modifier.padding(vertical = 8.dp))

                    // Correspondents
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onNavigateToMetadataList("CORRESPONDENT") }
                            .padding(vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.Person, contentDescription = null, tint = DarkSecondary)
                            Spacer(modifier = Modifier.width(12.dp))
                            Text(getLocalizedString("correspondents_title", language), color = MaterialTheme.colorScheme.onSurface, fontWeight = FontWeight.SemiBold, fontSize = 15.sp)
                        }
                        Icon(Icons.Default.ChevronRight, contentDescription = null, tint = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f))
                    }

                    Divider(color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.1f), modifier = Modifier.padding(vertical = 8.dp))

                    // Document Types
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onNavigateToMetadataList("DOCUMENT_TYPE") }
                            .padding(vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.Category, contentDescription = null, tint = DarkSecondary)
                            Spacer(modifier = Modifier.width(12.dp))
                            Text(getLocalizedString("document_types_title", language), color = MaterialTheme.colorScheme.onSurface, fontWeight = FontWeight.SemiBold, fontSize = 15.sp)
                        }
                        Icon(Icons.Default.ChevronRight, contentDescription = null, tint = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f))
                    }

                    Divider(color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.1f), modifier = Modifier.padding(vertical = 8.dp))

                    // Storage Paths
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onNavigateToMetadataList("STORAGE_PATH") }
                            .padding(vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.Folder, contentDescription = null, tint = DarkSecondary)
                            Spacer(modifier = Modifier.width(12.dp))
                            Text(getLocalizedString("storage_paths_title", language), color = MaterialTheme.colorScheme.onSurface, fontWeight = FontWeight.SemiBold, fontSize = 15.sp)
                        }
                        Icon(Icons.Default.ChevronRight, contentDescription = null, tint = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f))
                    }

                    Divider(color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.1f), modifier = Modifier.padding(vertical = 8.dp))

                    // Custom Fields
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onNavigateToMetadataList("CUSTOM_FIELD") }
                            .padding(vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.SettingsApplications, contentDescription = null, tint = DarkSecondary)
                            Spacer(modifier = Modifier.width(12.dp))
                            Text(getLocalizedString("custom_fields_title", language), color = MaterialTheme.colorScheme.onSurface, fontWeight = FontWeight.SemiBold, fontSize = 15.sp)
                        }
                        Icon(Icons.Default.ChevronRight, contentDescription = null, tint = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f))
                    }

                    Divider(color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.1f), modifier = Modifier.padding(vertical = 8.dp))

                    // Mail Accounts
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onNavigateToMetadataList("MAIL_ACCOUNT") }
                            .padding(vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.Email, contentDescription = null, tint = DarkSecondary)
                            Spacer(modifier = Modifier.width(12.dp))
                            Text(getLocalizedString("mail_accounts_title", language), color = MaterialTheme.colorScheme.onSurface, fontWeight = FontWeight.SemiBold, fontSize = 15.sp)
                        }
                        Icon(Icons.Default.ChevronRight, contentDescription = null, tint = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f))
                    }

                    Divider(color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.1f), modifier = Modifier.padding(vertical = 8.dp))

                    // Mail Rules
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onNavigateToMetadataList("MAIL_RULE") }
                            .padding(vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.Rule, contentDescription = null, tint = DarkSecondary)
                            Spacer(modifier = Modifier.width(12.dp))
                            Text(getLocalizedString("mail_rules_title", language), color = MaterialTheme.colorScheme.onSurface, fontWeight = FontWeight.SemiBold, fontSize = 15.sp)
                        }
                        Icon(Icons.Default.ChevronRight, contentDescription = null, tint = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f))
                    }

                    Divider(color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.1f), modifier = Modifier.padding(vertical = 8.dp))

                    // Workflows
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onNavigateToMetadataList("WORKFLOW") }
                            .padding(vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.AccountTree, contentDescription = null, tint = DarkSecondary)
                            Spacer(modifier = Modifier.width(12.dp))
                            Text(getLocalizedString("workflows_title", language), color = MaterialTheme.colorScheme.onSurface, fontWeight = FontWeight.SemiBold, fontSize = 15.sp)
                        }
                        Icon(Icons.Default.ChevronRight, contentDescription = null, tint = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f))
                    }
                }
            }

            // Trash Bin & System Tools Card Section
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onNavigateToTrash() }
                            .padding(vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.Delete, contentDescription = null, tint = DarkSecondary)
                            Spacer(modifier = Modifier.width(12.dp))
                            Text(getLocalizedString("trash_title", language), color = MaterialTheme.colorScheme.onSurface, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                        }
                        Icon(Icons.Default.ChevronRight, contentDescription = null, tint = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f))
                    }

                    Divider(color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.1f), modifier = Modifier.padding(vertical = 8.dp))

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onNavigateToSystemStatus() }
                            .padding(vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.Dns, contentDescription = null, tint = DarkSecondary)
                            Spacer(modifier = Modifier.width(12.dp))
                            Text(getLocalizedString("system_status_title", language), color = MaterialTheme.colorScheme.onSurface, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                        }
                        Icon(Icons.Default.ChevronRight, contentDescription = null, tint = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f))
                    }
                }
            }

            // Customization & Security Section
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    // Theme Row
                    val currentThemeLabel = when (themeMode) {
                        "DARK" -> "Dark"
                        "LIGHT" -> "Light"
                        else -> "System Default"
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { activeMenuDialog = "THEME" }
                            .padding(vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column {
                            Text(getLocalizedString("dark_mode", language), color = MaterialTheme.colorScheme.onSurface, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                            Text(getLocalizedString("dark_mode_desc", language), color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f), fontSize = 11.sp)
                        }
                        Text(currentThemeLabel, color = DarkSecondary, fontWeight = FontWeight.SemiBold, fontSize = 15.sp)
                    }

                    Divider(color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.1f), modifier = Modifier.padding(vertical = 12.dp))

                    // Language Row
                    val currentLanguageLabel = when (language) {
                        "id" -> "Bahasa Indonesia"
                        else -> "English"
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { activeMenuDialog = "LANGUAGE" }
                            .padding(vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column {
                            Text(getLocalizedString("language", language), color = MaterialTheme.colorScheme.onSurface, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                            Text(getLocalizedString("language_desc", language), color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f), fontSize = 11.sp)
                        }
                        Text(currentLanguageLabel, color = DarkSecondary, fontWeight = FontWeight.SemiBold, fontSize = 15.sp)
                    }

                    Divider(color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.1f), modifier = Modifier.padding(vertical = 12.dp))

                    // Biometric Row
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(getLocalizedString("biometric", language), color = MaterialTheme.colorScheme.onSurface, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                            Text(getLocalizedString("biometric_desc", language), color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f), fontSize = 11.sp)
                        }

                        Switch(
                            checked = isBiometricsEnabled,
                            onCheckedChange = { checked ->
                                if (checked) {
                                    var biometricSupported = false
                                    if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.Q) {
                                        val biometricManager = context.getSystemService(BiometricManager::class.java)
                                        if (biometricManager != null && biometricManager.canAuthenticate(BiometricManager.Authenticators.BIOMETRIC_STRONG) == BiometricManager.BIOMETRIC_SUCCESS) {
                                            biometricSupported = true
                                        }
                                    } else {
                                        biometricSupported = true
                                    }
                                    
                                    if (biometricSupported) {
                                        isBiometricsEnabled = true
                                        repository.connectionManager.isBiometricsEnabled = true
                                    } else {
                                        ScaffoldMessenger.showSnackbar(context, "Biometric authentication not set up or not supported")
                                    }
                                } else {
                                    isBiometricsEnabled = false
                                    repository.connectionManager.isBiometricsEnabled = false
                                }
                            },
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = DarkSecondary,
                                checkedTrackColor = DarkSecondary.copy(alpha = 0.5f)
                            )
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.weight(1f))

            // Logout Button
            Button(
                onClick = {
                    repository.connectionManager.logout()
                    scope.launch {
                        // Clear Room Cache DB on logout
                        repository.db.documentDao().clearAll()
                        repository.db.metadataDao().clearTags()
                        repository.db.metadataDao().clearCorrespondents()
                        repository.db.metadataDao().clearDocumentTypes()
                        repository.db.metadataDao().clearStoragePaths()
                        onLogout()
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
            ) {
                Icon(Icons.Default.ExitToApp, contentDescription = null, tint = Color.White)
                Spacer(modifier = Modifier.width(8.dp))
                Text(getLocalizedString("logout", language), color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.Bold)
            }
        }
    }

    // Modal Selection Menus
    when (activeMenuDialog) {
        "THEME" -> {
            SelectionDialog(
                title = getLocalizedString("dark_mode", language),
                items = listOf(
                    Pair("SYSTEM", "System Default"),
                    Pair("DARK", "Dark"),
                    Pair("LIGHT", "Light")
                ),
                itemLabel = { it.second },
                onSelect = {
                    themeMode = it.first
                    repository.connectionManager.themeMode = it.first
                    activeMenuDialog = null
                },
                onDismiss = { activeMenuDialog = null }
            )
        }
        "LANGUAGE" -> {
            SelectionDialog(
                title = getLocalizedString("language", language),
                items = listOf(
                    Pair("en", "English"),
                    Pair("id", "Bahasa Indonesia")
                ),
                itemLabel = { it.second },
                onSelect = {
                    language = it.first
                    repository.connectionManager.language = it.first
                    activeMenuDialog = null
                },
                onDismiss = { activeMenuDialog = null }
            )
        }
    }
}

