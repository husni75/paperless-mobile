package com.husni.paperlessmobile.ui.screens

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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.husni.paperlessmobile.data.DataRepository
import com.husni.paperlessmobile.data.db.UploadQueueItem
import com.husni.paperlessmobile.theme.DarkPrimary
import com.husni.paperlessmobile.theme.DarkSecondary
import kotlinx.coroutines.launch
import java.io.File

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun UploadQueueScreen(
    repository: DataRepository,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var queueItems by remember { mutableStateOf<List<UploadQueueItem>>(emptyList()) }
    var isProcessing by remember { mutableStateOf(false) }

    val reloadQueue = {
        scope.launch {
            queueItems = repository.getUploadQueue()
        }
    }

    LaunchedEffect(Unit) {
        reloadQueue()
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Upload Queue", color = Color.White, fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.Default.ArrowBack, contentDescription = "Back", tint = Color.White)
                    }
                },
                actions = {
                    IconButton(onClick = { reloadQueue() }) {
                        Icon(Icons.Default.Refresh, contentDescription = "Refresh", tint = Color.White)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = Color(0xFF070B19)
                )
            )
        },
        containerColor = Color(0xFF070B19)
    ) { innerPadding ->
        Column(
            modifier = modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Process queue action button
            Button(
                onClick = {
                    if (isProcessing) return@Button
                    isProcessing = true
                    scope.launch {
                        try {
                            repository.processUploadQueue()
                            ScaffoldMessenger.showSnackbar(context, "Uploads processed")
                        } catch (e: Exception) {
                            e.printStackTrace()
                            ScaffoldMessenger.showSnackbar(context, "Error processing: ${e.localizedMessage}")
                        } finally {
                            isProcessing = false
                            reloadQueue()
                        }
                    }
                },
                enabled = !isProcessing && queueItems.any { it.status == "PENDING" || it.status == "FAILED" },
                colors = ButtonDefaults.buttonColors(containerColor = DarkPrimary),
                modifier = Modifier.fillMaxWidth()
            ) {
                if (isProcessing) {
                    CircularProgressIndicator(color = Color.White, modifier = Modifier.size(24.dp))
                } else {
                    Icon(Icons.Default.CloudUpload, contentDescription = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Process Upload Queue", color = Color.White)
                }
            }

            if (queueItems.isEmpty()) {
                Box(
                    modifier = Modifier.weight(1f).fillMaxWidth(),
                    contentAlignment = Alignment.Center
                ) {
                    Text("No pending or history items in upload queue", color = Color.Gray)
                }
            } else {
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    items(queueItems) { item ->
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp),
                            colors = CardDefaults.cardColors(containerColor = Color(0xFF1E293B))
                        ) {
                            Column(modifier = Modifier.padding(16.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    val filename = File(item.filePath).name
                                    Text(
                                        text = item.title ?: filename,
                                        color = Color.White,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 15.sp,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f)
                                    )

                                    IconButton(
                                        onClick = {
                                            scope.launch {
                                                repository.deleteQueueItem(item.id)
                                                reloadQueue()
                                            }
                                        }
                                    ) {
                                        Icon(Icons.Default.Delete, contentDescription = "Delete", tint = Color.Gray)
                                    }
                                }

                                Spacer(modifier = Modifier.height(4.dp))

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "Status: ${item.status}",
                                        color = when (item.status) {
                                            "SUCCESS" -> Color.Green
                                            "UPLOADING" -> DarkSecondary
                                            "FAILED" -> MaterialTheme.colorScheme.error
                                            else -> Color.LightGray
                                        },
                                        fontWeight = FontWeight.SemiBold,
                                        fontSize = 13.sp
                                    )

                                    Text(
                                        text = "Size: ${getFileSizeLabel(item.filePath)}",
                                        color = Color.Gray,
                                        fontSize = 12.sp
                                    )
                                }

                                if (!item.errorMessage.isNullOrEmpty()) {
                                    Spacer(modifier = Modifier.height(8.dp))
                                    Text(
                                        text = "Error: ${item.errorMessage}",
                                        color = MaterialTheme.colorScheme.error,
                                        fontSize = 12.sp
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

private fun getFileSizeLabel(path: String): String {
    val file = File(path)
    if (!file.exists()) return "0 KB"
    val size = file.length()
    return if (size > 1024 * 1024) {
        String.format("%.2f MB", size.toDouble() / (1024 * 1024))
    } else {
        String.format("%d KB", size / 1024)
    }
}
