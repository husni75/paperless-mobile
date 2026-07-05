package com.husni.paperlessmobile.ui.screens

import android.content.Context
import android.graphics.Bitmap
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.result.launch
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.husni.paperlessmobile.data.DataRepository
import com.husni.paperlessmobile.data.api.StatisticsResponse
import com.husni.paperlessmobile.data.db.CachedDocument
import com.husni.paperlessmobile.data.db.CachedTag
import com.husni.paperlessmobile.theme.DarkPrimary
import com.husni.paperlessmobile.theme.DarkSecondary
import androidx.core.content.FileProvider
import com.husni.paperlessmobile.getLocalizedString
import kotlinx.coroutines.launch
import java.io.File
import java.io.FileOutputStream

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DashboardScreen(
    repository: DataRepository,
    onNavigateToSettings: () -> Unit,
    onNavigateToMyProfile: () -> Unit,
    onNavigateToDocumentList: () -> Unit,
    onNavigateToDocumentDetail: (Long) -> Unit,
    onNavigateToUploadQueue: () -> Unit,
    onNavigateToScanDocument: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    
    var stats by remember { mutableStateOf<StatisticsResponse?>(null) }
    var recentDocuments by remember { mutableStateOf<List<CachedDocument>>(emptyList()) }
    var recentTags by remember { mutableStateOf<List<CachedTag>>(emptyList()) }
    var isServerOnline by remember { mutableStateOf<Boolean?>(null) }
    var uploadQueueCount by remember { mutableStateOf(0) }
    var isRefreshing by remember { mutableStateOf(false) }

    val refreshData = {
        isRefreshing = true
        scope.launch {
            try {
                repository.syncMetadata()
                stats = repository.getStatistics()
                recentDocuments = repository.fetchDocuments().results.take(5)
                recentTags = repository.getTags().take(5)
                uploadQueueCount = repository.getUploadQueue().filter { it.status != "SUCCESS" }.size
                
                // Ping server status
                val sysStatus = repository.getSystemStatus()
                isServerOnline = sysStatus.tasks.redisStatus.isNotEmpty()
            } catch (e: Exception) {
                e.printStackTrace()
                isServerOnline = false
            } finally {
                isRefreshing = false
            }
        }
    }

    LaunchedEffect(Unit) {
        refreshData()
    }

    val language = repository.connectionManager.language
    val username = repository.connectionManager.username

    // Gallery selection launcher

    val galleryLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri ->
        uri?.let {
            scope.launch {
                val tempFile = copyUriToTempFile(context, it)
                if (tempFile != null) {
                    repository.addToUploadQueue(tempFile, tempFile.name, null, null, null, null)
                    uploadQueueCount = repository.getUploadQueue().filter { it.status != "SUCCESS" }.size
                    ScaffoldMessenger.showSnackbar(context, getLocalizedString("gallery_added", language))
                    repository.processUploadQueue()
                    refreshData()
                }
            }
        }
    }

    val pdfLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri ->
        uri?.let {
            scope.launch {
                val tempFile = copyUriToTempFile(context, it)
                if (tempFile != null) {
                    repository.addToUploadQueue(tempFile, tempFile.name, null, null, null, null)
                    uploadQueueCount = repository.getUploadQueue().filter { it.status != "SUCCESS" }.size
                    ScaffoldMessenger.showSnackbar(context, getLocalizedString("pdf_added", language))
                    repository.processUploadQueue()
                    refreshData()
                }
            }
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(getLocalizedString("dashboard", language), color = Color.White, fontWeight = FontWeight.Bold) },
                actions = {
                    IconButton(onClick = { refreshData() }) {
                        if (isRefreshing) {
                            CircularProgressIndicator(color = Color.White, modifier = Modifier.size(24.dp))
                        } else {
                            Icon(Icons.Default.Refresh, contentDescription = "Refresh", tint = Color.White)
                        }
                    }
                    IconButton(onClick = onNavigateToMyProfile) {
                        Icon(Icons.Default.AccountCircle, contentDescription = "Profile", tint = Color.White)
                    }
                    IconButton(onClick = onNavigateToSettings) {
                        Icon(Icons.Default.Settings, contentDescription = "Settings", tint = Color.White)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.primary
                )
            )
        },
        containerColor = MaterialTheme.colorScheme.background
    ) { innerPadding ->
        LazyColumn(
            modifier = modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
            contentPadding = PaddingValues(bottom = 24.dp)
        ) {
            // Greeting row
            item {
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = if (username.isNotEmpty()) "Hello, $username!" else "Welcome Back!",
                    color = MaterialTheme.colorScheme.onBackground,
                    fontWeight = FontWeight.Bold,
                    fontSize = 24.sp
                )
            }

            // Stats / Overview Card
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp)
                        ) {
                            Text(
                                text = getLocalizedString("server_status", language),
                                color = MaterialTheme.colorScheme.secondary,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 14.sp
                            )
                            Surface(
                                color = if (isServerOnline == true) Color(0xFF2E7D32).copy(alpha = 0.12f) else Color(0xFFC62828).copy(alpha = 0.12f),
                                contentColor = if (isServerOnline == true) Color(0xFF2E7D32) else Color(0xFFC62828),
                                shape = RoundedCornerShape(8.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(6.dp)
                                            .background(
                                                color = if (isServerOnline == true) Color(0xFF2E7D32) else Color(0xFFC62828),
                                                shape = RoundedCornerShape(50)
                                            )
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = if (isServerOnline == true) "Online" else "Offline",
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                        Text(
                            text = repository.connectionManager.serverUrl,
                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f),
                            fontSize = 12.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(bottom = 16.dp)
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            StatColumn(
                                label = getLocalizedString("total_docs", language),
                                value = stats?.documentsTotal?.toString() ?: "-",
                                icon = Icons.Default.Description,
                                tint = MaterialTheme.colorScheme.primary
                            )
                            StatColumn(
                                label = getLocalizedString("inbox_docs", language),
                                value = stats?.documentsInbox?.toString() ?: "-",
                                icon = Icons.Default.Inbox,
                                tint = MaterialTheme.colorScheme.secondary
                            )
                            StatColumn(
                                label = getLocalizedString("upload_queue", language),
                                value = uploadQueueCount.toString(),
                                icon = Icons.Default.CloudQueue,
                                tint = MaterialTheme.colorScheme.primary,
                                onClick = onNavigateToUploadQueue
                            )
                        }
                    }
                }
            }

            // Quick Actions Panel
            item {
                Text(
                    text = getLocalizedString("quick_actions", language),
                    color = MaterialTheme.colorScheme.onBackground,
                    fontWeight = FontWeight.Bold,
                    fontSize = 18.sp,
                    modifier = Modifier.padding(vertical = 4.dp)
                )
                Column(
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        ActionCard(
                            title = getLocalizedString("camera_capture", language),
                            description = getLocalizedString("camera_desc", language),
                            icon = Icons.Default.PhotoCamera,
                            backgroundColor = MaterialTheme.colorScheme.primary,
                            onClick = onNavigateToScanDocument,
                            modifier = Modifier.weight(1f)
                        )
                        ActionCard(
                            title = getLocalizedString("gallery_import", language),
                            description = getLocalizedString("gallery_desc", language),
                            icon = Icons.Default.PhotoLibrary,
                            backgroundColor = MaterialTheme.colorScheme.secondary,
                            onClick = { galleryLauncher.launch("image/*") },
                            modifier = Modifier.weight(1f)
                        )
                    }
                    
                    // PDF Upload Card
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(80.dp)
                            .clickable { pdfLauncher.launch("application/pdf") },
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(16.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                Icons.Default.PictureAsPdf,
                                contentDescription = null,
                                tint = Color(0xFFEF4444),
                                modifier = Modifier.size(32.dp)
                            )
                            Spacer(modifier = Modifier.width(16.dp))
                            Column(
                                modifier = Modifier.weight(1f)
                            ) {
                                Text(
                                    text = getLocalizedString("upload_pdf", language),
                                    color = MaterialTheme.colorScheme.onSurface,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 15.sp
                                )
                                Text(
                                    text = getLocalizedString("pdf_desc", language),
                                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f),
                                    fontSize = 12.sp
                                )
                            }
                            Icon(
                                Icons.Default.ChevronRight,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
                            )
                        }
                    }
                }
            }

            // Quick Tags Section
            if (recentTags.isNotEmpty()) {
                item {
                    Text(
                        text = "Quick Tag Filters",
                        color = MaterialTheme.colorScheme.onBackground,
                        fontWeight = FontWeight.Bold,
                        fontSize = 18.sp,
                        modifier = Modifier.padding(vertical = 4.dp)
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        recentTags.forEach { tag ->
                            val parseCol = parseHexColor(tag.color)
                            val textCol = if (isColorDark(parseCol)) Color.White else Color.Black
                            Surface(
                                color = parseCol,
                                shape = RoundedCornerShape(8.dp),
                                modifier = Modifier.clickable {
                                    onNavigateToDocumentList()
                                }
                            ) {
                                Text(
                                    text = tag.name,
                                    color = textCol,
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 13.sp,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                )
                            }
                        }
                    }
                }
            }

            // Recent Documents Section Header
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = getLocalizedString("recent_docs", language),
                        color = MaterialTheme.colorScheme.onBackground,
                        fontWeight = FontWeight.Bold,
                        fontSize = 18.sp
                    )
                    Text(
                        text = getLocalizedString("view_all", language),
                        color = MaterialTheme.colorScheme.secondary,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 14.sp,
                        modifier = Modifier.clickable { onNavigateToDocumentList() }
                    )
                }
            }

            if (recentDocuments.isEmpty()) {
                item {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(100.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(text = getLocalizedString("no_docs", language), color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.6f))
                    }
                }
            } else {
                items(recentDocuments) { doc ->
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onNavigateToDocumentDetail(doc.id) },
                        shape = RoundedCornerShape(12.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                    ) {
                        Row(
                            modifier = Modifier.padding(16.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                Icons.Default.Description,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.size(32.dp)
                            )
                            Spacer(modifier = Modifier.width(16.dp))
                            Column(
                                modifier = Modifier.weight(1f)
                            ) {
                                Text(
                                    text = doc.title,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 16.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = doc.created.substringBefore("T"),
                                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f),
                                    fontSize = 12.sp
                                )
                            }
                            Icon(
                                Icons.Default.ChevronRight,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun StatColumn(
    label: String,
    value: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    tint: Color = DarkSecondary,
    onClick: (() -> Unit)? = null
) {
    val modifier = if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier.padding(8.dp)
    ) {
        Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(24.dp))
        Spacer(modifier = Modifier.height(4.dp))
        Text(text = value, color = MaterialTheme.colorScheme.onSurface, fontWeight = FontWeight.Bold, fontSize = 18.sp)
        Text(text = label, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f), fontSize = 11.sp)
    }
}

@Composable
fun ActionCard(
    title: String,
    description: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    backgroundColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier
            .height(130.dp)
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = backgroundColor)
    ) {
        Column(
            modifier = Modifier
                .padding(16.dp)
                .fillMaxSize(),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Icon(icon, contentDescription = null, tint = Color.White, modifier = Modifier.size(28.dp))
            Column {
                Text(text = title, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                Text(text = description, color = Color.White.copy(alpha = 0.7f), fontSize = 11.sp)
            }
        }
    }
}

// Helpers for file operations
private fun copyUriToTempFile(context: Context, uri: Uri): File? {
    return try {
        val resolver = context.contentResolver
        val cursor = resolver.query(uri, null, null, null, null)
        var displayName = ""
        cursor?.use {
            if (it.moveToFirst()) {
                val index = it.getColumnIndex(android.provider.OpenableColumns.DISPLAY_NAME)
                if (index != -1) {
                    displayName = it.getString(index)
                }
            }
        }
        
        if (displayName.isEmpty()) {
            val type = resolver.getType(uri)
            val extension = if (type == "application/pdf") "pdf" else "jpg"
            displayName = "upload_${System.currentTimeMillis()}.$extension"
        }
        
        val inputStream = resolver.openInputStream(uri) ?: return null
        val tempFile = File(context.cacheDir, displayName)
        java.io.FileOutputStream(tempFile).use { output ->
            inputStream.copyTo(output)
        }
        tempFile
    } catch (e: Exception) {
        e.printStackTrace()
        null
    }
}

// Simple Toast/Snackbar messenger
object ScaffoldMessenger {
    fun showSnackbar(context: Context, message: String) {
        android.widget.Toast.makeText(context, message, android.widget.Toast.LENGTH_LONG).show()
    }
}

