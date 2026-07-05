package com.husni.paperlessmobile.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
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
import com.husni.paperlessmobile.data.DataRepository
import com.husni.paperlessmobile.data.api.ApiSystemStatus
import com.husni.paperlessmobile.theme.DarkSecondary
import com.husni.paperlessmobile.getLocalizedString
import kotlinx.coroutines.launch
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SystemStatusScreen(
    repository: DataRepository,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val language = repository.connectionManager.language

    var status by remember { mutableStateOf<ApiSystemStatus?>(null) }
    var isLoading by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    val loadStatus = {
        isLoading = true
        errorMessage = null
        scope.launch {
            try {
                status = repository.getSystemStatus()
            } catch (e: Exception) {
                e.printStackTrace()
                errorMessage = e.localizedMessage ?: "Failed to load system status"
            } finally {
                isLoading = false
            }
        }
    }

    LaunchedEffect(Unit) {
        loadStatus()
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(getLocalizedString("system_status_title", language), color = Color.White, fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.Default.ArrowBack, contentDescription = "Back", tint = Color.White)
                    }
                },
                actions = {
                    IconButton(onClick = { loadStatus() }) {
                        Icon(Icons.Default.Refresh, contentDescription = "Refresh", tint = Color.White)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.primary
                )
            )
        },
        containerColor = MaterialTheme.colorScheme.background
    ) { innerPadding ->
        Box(
            modifier = modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            if (isLoading) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = DarkSecondary)
                }
            } else if (errorMessage != null) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(24.dp),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Icon(Icons.Default.Error, contentDescription = null, tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(48.dp))
                    Spacer(modifier = Modifier.height(16.dp))
                    Text(errorMessage!!, color = MaterialTheme.colorScheme.error, fontWeight = FontWeight.Medium)
                    Spacer(modifier = Modifier.height(16.dp))
                    Button(onClick = { loadStatus() }, colors = ButtonDefaults.buttonColors(containerColor = DarkSecondary)) {
                        Text("Retry", color = Color.White)
                    }
                }
            } else if (status != null) {
                val scrollState = rememberScrollState()
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(16.dp)
                        .verticalScroll(scrollState),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    val currentStatus = status!!

                    // 1. General Server Info Card
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Default.Info, contentDescription = null, tint = DarkSecondary)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("System Info", fontWeight = FontWeight.Bold, fontSize = 16.sp)
                            }
                            Spacer(modifier = Modifier.height(12.dp))
                            InfoRow(label = "Paperless-ngx Version", value = currentStatus.pngxVersion)
                            InfoRow(label = getLocalizedString("server_os", language), value = currentStatus.serverOs)
                            InfoRow(label = getLocalizedString("install_type", language), value = currentStatus.installType)
                        }
                    }

                    // 2. Disk Storage Card
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Default.Storage, contentDescription = null, tint = DarkSecondary)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(getLocalizedString("storage", language), fontWeight = FontWeight.Bold, fontSize = 16.sp)
                            }
                            Spacer(modifier = Modifier.height(16.dp))

                            val total = currentStatus.storage.total
                            val available = currentStatus.storage.available
                            val used = total - available
                            val usageFraction = if (total > 0) used.toFloat() / total else 0f

                            LinearProgressIndicator(
                                progress = { usageFraction },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(10.dp),
                                color = if (usageFraction > 0.9f) MaterialTheme.colorScheme.error else DarkSecondary,
                                trackColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.1f),
                                strokeCap = androidx.compose.ui.graphics.StrokeCap.Round
                            )
                            Spacer(modifier = Modifier.height(12.dp))

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = "${getLocalizedString("used_space", language)}: ${formatBytes(used)} (${(usageFraction * 100).toInt()}%)",
                                    fontSize = 13.sp,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = "${getLocalizedString("free_space", language)}: ${formatBytes(available)}",
                                    fontSize = 13.sp,
                                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
                                )
                            }
                            Text(
                                text = "Total: ${formatBytes(total)}",
                                fontSize = 12.sp,
                                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f),
                                modifier = Modifier.padding(top = 4.dp)
                            )
                        }
                    }

                    // 3. Database Info Card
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
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Default.Storage, contentDescription = null, tint = DarkSecondary)
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(getLocalizedString("database", language), fontWeight = FontWeight.Bold, fontSize = 16.sp)
                                }
                                StatusBadge(status = currentStatus.database.status)
                            }
                            Spacer(modifier = Modifier.height(12.dp))
                            InfoRow(label = "Database Type", value = currentStatus.database.type)
                            InfoRow(label = "Database URL/Host", value = currentStatus.database.url)
                            if (!currentStatus.database.error.isNullOrEmpty()) {
                                Text(
                                    text = "Error: ${currentStatus.database.error}",
                                    color = MaterialTheme.colorScheme.error,
                                    fontSize = 12.sp,
                                    modifier = Modifier.padding(top = 4.dp)
                                )
                            }
                        }
                    }

                    // 4. Background Services (Tasks)
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Default.ListAlt, contentDescription = null, tint = DarkSecondary)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(getLocalizedString("tasks", language), fontWeight = FontWeight.Bold, fontSize = 16.sp)
                            }
                            Spacer(modifier = Modifier.height(16.dp))
                            SubserviceRow(label = getLocalizedString("redis_status", language), status = currentStatus.tasks.redisStatus)
                            HorizontalDivider(color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f), modifier = Modifier.padding(vertical = 8.dp))
                            SubserviceRow(label = getLocalizedString("celery_status", language), status = currentStatus.tasks.celeryStatus)
                            HorizontalDivider(color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f), modifier = Modifier.padding(vertical = 8.dp))
                            SubserviceRow(label = getLocalizedString("index_status", language), status = currentStatus.tasks.indexStatus)
                            HorizontalDivider(color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f), modifier = Modifier.padding(vertical = 8.dp))
                            SubserviceRow(label = getLocalizedString("classifier_status", language), status = currentStatus.tasks.classifierStatus)
                            HorizontalDivider(color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f), modifier = Modifier.padding(vertical = 8.dp))
                            SubserviceRow(label = getLocalizedString("sanity_check_status", language), status = currentStatus.tasks.sanityCheckStatus)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun InfoRow(label: String, value: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(label, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f), fontSize = 14.sp)
        Text(value, color = MaterialTheme.colorScheme.onSurface, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
    }
}

@Composable
fun SubserviceRow(label: String, status: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, color = MaterialTheme.colorScheme.onSurface, fontSize = 14.sp)
        StatusBadge(status = status)
    }
}

@Composable
fun StatusBadge(status: String) {
    val cleanStatus = status.trim().lowercase(Locale.ROOT)
    val badgeColor = when {
        cleanStatus in listOf("ok", "up", "active", "healthy", "success", "redis_ok") -> Color(0xFF2E7D32) // Green
        cleanStatus in listOf("warning", "degraded", "reindexing", "training") -> Color(0xFFE65100) // Orange/Yellow
        else -> Color(0xFFC62828) // Red
    }
    Surface(
        color = badgeColor.copy(alpha = 0.12f),
        contentColor = badgeColor,
        shape = RoundedCornerShape(8.dp)
    ) {
        Text(
            text = status.uppercase(Locale.ROOT),
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
        )
    }
}

fun formatBytes(bytes: Long): String {
    if (bytes <= 0) return "0 B"
    val units = arrayOf("B", "KB", "MB", "GB", "TB")
    val digitGroups = (Math.log10(bytes.toDouble()) / Math.log10(1024.0)).toInt()
    return String.format(Locale.ROOT, "%.2f %s", bytes / Math.pow(1024.0, digitGroups.toDouble()), units[digitGroups])
}
