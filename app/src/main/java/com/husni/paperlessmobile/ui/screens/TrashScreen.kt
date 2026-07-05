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
import com.husni.paperlessmobile.data.db.CachedDocument
import com.husni.paperlessmobile.theme.DarkSecondary
import com.husni.paperlessmobile.getLocalizedString
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TrashScreen(
    repository: DataRepository,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val language = repository.connectionManager.language

    var documents by remember { mutableStateOf<List<CachedDocument>>(emptyList()) }
    var isLoading by remember { mutableStateOf(false) }
    var query by remember { mutableStateOf("") }

    // Dialog confirmation states
    var showEmptyTrashConfirm by remember { mutableStateOf(false) }
    var showDeletePermanentlyConfirm by remember { mutableStateOf<Long?>(null) } // document ID to delete permanently

    val loadTrash = {
        isLoading = true
        scope.launch {
            try {
                val result = repository.fetchTrashDocuments(query = query.ifEmpty { null })
                documents = result.results
            } catch (e: Exception) {
                e.printStackTrace()
            } finally {
                isLoading = false
            }
        }
    }

    LaunchedEffect(Unit) {
        loadTrash()
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(getLocalizedString("trash_title", language), color = Color.White, fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.Default.ArrowBack, contentDescription = "Back", tint = Color.White)
                    }
                },
                actions = {
                    IconButton(onClick = { loadTrash() }) {
                        Icon(Icons.Default.Refresh, contentDescription = "Refresh", tint = Color.White)
                    }
                    if (documents.isNotEmpty()) {
                        IconButton(onClick = { showEmptyTrashConfirm = true }) {
                            Icon(Icons.Default.DeleteSweep, contentDescription = "Empty Trash", tint = Color.White)
                        }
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
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Spacer(modifier = Modifier.height(4.dp))

            // Search Bar
            OutlinedTextField(
                value = query,
                onValueChange = { query = it; loadTrash() },
                placeholder = { Text(getLocalizedString("search_hint", language)) },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, tint = Color.Gray) },
                trailingIcon = {
                    if (query.isNotEmpty()) {
                        IconButton(onClick = { query = ""; loadTrash() }) {
                            Icon(Icons.Default.Clear, contentDescription = null, tint = Color.Gray)
                        }
                    }
                },
                singleLine = true,
                colors = OutlinedTextFieldDefaults.colors(
                    focusedTextColor = MaterialTheme.colorScheme.onSurface,
                    unfocusedTextColor = MaterialTheme.colorScheme.onSurface,
                    focusedBorderColor = DarkSecondary,
                    unfocusedBorderColor = Color.Gray
                ),
                modifier = Modifier.fillMaxWidth()
            )

            // Documents List
            if (isLoading) {
                Box(modifier = Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = DarkSecondary)
                }
            } else if (documents.isEmpty()) {
                Box(modifier = Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                    Text(getLocalizedString("no_docs", language), color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.6f))
                }
            } else {
                LazyColumn(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    contentPadding = PaddingValues(bottom = 16.dp)
                ) {
                    items(documents) { doc ->
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.Top
                                ) {
                                    Text(
                                        text = doc.title,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 16.sp,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = doc.created.substringBefore("T"),
                                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f),
                                        fontSize = 12.sp
                                    )
                                }

                                if (!doc.content.isNullOrEmpty()) {
                                    Text(
                                        text = doc.content,
                                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.8f),
                                        fontSize = 13.sp,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.End,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    // Restore Button
                                    TextButton(
                                        onClick = {
                                            scope.launch {
                                                try {
                                                    repository.restoreDocuments(listOf(doc.id))
                                                    loadTrash()
                                                    ScaffoldMessenger.showSnackbar(context, "Document restored successfully")
                                                } catch (e: Exception) {
                                                    e.printStackTrace()
                                                    ScaffoldMessenger.showSnackbar(context, "Restore failed")
                                                }
                                            }
                                        }
                                    ) {
                                        Icon(Icons.Default.Restore, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text(getLocalizedString("restore", language), fontWeight = FontWeight.Bold)
                                    }

                                    Spacer(modifier = Modifier.width(8.dp))

                                    // Delete Permanently Button
                                    TextButton(
                                        onClick = { showDeletePermanentlyConfirm = doc.id },
                                        colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error)
                                    ) {
                                        Icon(Icons.Default.DeleteForever, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text(getLocalizedString("delete", language), fontWeight = FontWeight.Bold)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    // Dialog Confirm: Empty Trash Entirely
    if (showEmptyTrashConfirm) {
        AlertDialog(
            onDismissRequest = { showEmptyTrashConfirm = false },
            title = { Text(getLocalizedString("empty_trash", language), fontWeight = FontWeight.Bold) },
            text = { Text(getLocalizedString("confirm_empty_trash", language)) },
            confirmButton = {
                TextButton(
                    onClick = {
                        showEmptyTrashConfirm = false
                        scope.launch {
                            try {
                                repository.emptyTrash(null)
                                loadTrash()
                                ScaffoldMessenger.showSnackbar(context, "Trash emptied successfully")
                            } catch (e: Exception) {
                                e.printStackTrace()
                                ScaffoldMessenger.showSnackbar(context, "Action failed")
                            }
                        }
                    }
                ) {
                    Text(getLocalizedString("empty_trash", language), color = MaterialTheme.colorScheme.error, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showEmptyTrashConfirm = false }) {
                    Text(getLocalizedString("cancel", language), color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f))
                }
            },
            containerColor = MaterialTheme.colorScheme.surface
        )
    }

    // Dialog Confirm: Delete Document Permanently
    if (showDeletePermanentlyConfirm != null) {
        val docId = showDeletePermanentlyConfirm!!
        AlertDialog(
            onDismissRequest = { showDeletePermanentlyConfirm = null },
            title = { Text(getLocalizedString("delete", language), color = MaterialTheme.colorScheme.error, fontWeight = FontWeight.Bold) },
            text = { Text(getLocalizedString("confirm_delete_permanently", language)) },
            confirmButton = {
                TextButton(
                    onClick = {
                        showDeletePermanentlyConfirm = null
                        scope.launch {
                            try {
                                repository.emptyTrash(listOf(docId))
                                loadTrash()
                                ScaffoldMessenger.showSnackbar(context, "Document deleted permanently")
                            } catch (e: Exception) {
                                e.printStackTrace()
                                ScaffoldMessenger.showSnackbar(context, "Delete failed")
                            }
                        }
                    }
                ) {
                    Text(getLocalizedString("delete", language), color = MaterialTheme.colorScheme.error, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeletePermanentlyConfirm = null }) {
                    Text(getLocalizedString("cancel", language), color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f))
                }
            },
            containerColor = MaterialTheme.colorScheme.surface
        )
    }
}
