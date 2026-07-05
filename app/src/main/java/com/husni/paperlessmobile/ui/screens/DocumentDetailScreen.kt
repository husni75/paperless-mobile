package com.husni.paperlessmobile.ui.screens

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.core.content.FileProvider
import com.husni.paperlessmobile.data.DataRepository
import com.husni.paperlessmobile.data.db.*
import com.husni.paperlessmobile.theme.DarkPrimary
import com.husni.paperlessmobile.theme.DarkSecondary
import com.husni.paperlessmobile.getLocalizedString
import android.content.ContentValues
import android.graphics.Bitmap
import android.graphics.pdf.PdfRenderer
import android.os.ParcelFileDescriptor
import android.provider.MediaStore
import androidx.compose.ui.graphics.asImageBitmap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.coroutines.launch
import java.io.File

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DocumentDetailScreen(
    documentId: Long,
    repository: DataRepository,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var doc by remember { mutableStateOf<CachedDocument?>(null) }
    var title by remember { mutableStateOf("") }
    var contentText by remember { mutableStateOf("") }

    var tags by remember { mutableStateOf<List<CachedTag>>(emptyList()) }
    var correspondents by remember { mutableStateOf<List<CachedCorrespondent>>(emptyList()) }
    var types by remember { mutableStateOf<List<CachedDocumentType>>(emptyList()) }
    var paths by remember { mutableStateOf<List<CachedStoragePath>>(emptyList()) }

    var selectedTags by remember { mutableStateOf<List<CachedTag>>(emptyList()) }
    var selectedCorrespondent by remember { mutableStateOf<CachedCorrespondent?>(null) }
    var selectedType by remember { mutableStateOf<CachedDocumentType?>(null) }
    var selectedPath by remember { mutableStateOf<CachedStoragePath?>(null) }

    var isSaving by remember { mutableStateOf(false) }
    var isDownloading by remember { mutableStateOf(false) }
    var isSavingToDownloads by remember { mutableStateOf(false) }
    var showDeleteConfirm by remember { mutableStateOf(false) }
    var showPreview by remember { mutableStateOf(false) }
    var cachedPdfFile by remember { mutableStateOf<File?>(null) }
    var activeDialog by remember { mutableStateOf<String?>(null) }

    val ensurePdfDownloaded = { onSuccess: (File) -> Unit ->
        val file = cachedPdfFile
        if (file != null && file.exists()) {
            onSuccess(file)
        } else {
            isDownloading = true
            scope.launch {
                try {
                    val cleanFilename = title.replace(Regex("[^a-zA-Z0-9.-]"), "_")
                    val pdfFile = File(context.cacheDir, "$cleanFilename.pdf")
                    repository.downloadDocument(documentId, pdfFile)
                    cachedPdfFile = pdfFile
                    onSuccess(pdfFile)
                } catch (e: Exception) {
                    e.printStackTrace()
                    ScaffoldMessenger.showSnackbar(context, "Failed to download document file")
                } finally {
                    isDownloading = false
                }
            }
        }
    }

    LaunchedEffect(documentId) {
        // Load catalogs
        tags = repository.getTags()
        correspondents = repository.getCorrespondents()
        types = repository.getDocumentTypes()
        paths = repository.getStoragePaths()

        // Load document
        val cachedDoc = repository.getDocumentFromCache(documentId)
        if (cachedDoc != null) {
            doc = cachedDoc
            title = cachedDoc.title
            contentText = cachedDoc.content ?: ""
            selectedTags = cachedDoc.tags.mapNotNull { tagId -> tags.find { it.id == tagId } }
            selectedCorrespondent = correspondents.find { it.id == cachedDoc.correspondent }
            selectedType = types.find { it.id == cachedDoc.documentType }
            selectedPath = paths.find { it.id == cachedDoc.storagePath }
        }
    }

    val language = repository.connectionManager.language

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(getLocalizedString("details", language), color = Color.White, fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.Default.ArrowBack, contentDescription = "Back", tint = Color.White)
                    }
                },
                actions = {
                    IconButton(
                        onClick = {
                            if (isSaving) return@IconButton
                            isSaving = true
                            scope.launch {
                                try {
                                    repository.updateDocument(
                                        id = documentId,
                                        title = title,
                                        tags = selectedTags.map { it.id },
                                        correspondent = selectedCorrespondent?.id,
                                        type = selectedType?.id,
                                        storagePath = selectedPath?.id
                                    )
                                    isSaving = false
                                    ScaffoldMessenger.showSnackbar(context, "Document updated")
                                    onBack()
                                } catch (e: Exception) {
                                    e.printStackTrace()
                                    isSaving = false
                                    ScaffoldMessenger.showSnackbar(context, "Error: ${e.localizedMessage}")
                                }
                            }
                        }
                    ) {
                        if (isSaving) {
                            CircularProgressIndicator(color = Color.White, modifier = Modifier.size(24.dp))
                        } else {
                            Icon(Icons.Default.Save, contentDescription = "Save", tint = Color.White)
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
        if (doc == null) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = DarkSecondary)
            }
        } else {
            LazyColumn(
                modifier = modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // Title Editable
                item {
                    OutlinedTextField(
                        value = title,
                        onValueChange = { title = it },
                        label = { Text(getLocalizedString("title", language), color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)) },
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedTextColor = MaterialTheme.colorScheme.onSurface,
                            unfocusedTextColor = MaterialTheme.colorScheme.onSurface,
                            focusedBorderColor = DarkSecondary,
                            unfocusedBorderColor = Color.Gray
                        ),
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                // File Actions Row (Preview, Download, Share)
                item {
                    if (isDownloading) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(8.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                CircularProgressIndicator(color = DarkSecondary, modifier = Modifier.size(24.dp))
                                Spacer(modifier = Modifier.width(12.dp))
                                Text("Fetching document file...", color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f))
                            }
                        }
                    } else {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            // Preview Button
                            Button(
                                onClick = {
                                    ensurePdfDownloaded { file ->
                                        showPreview = true
                                    }
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = DarkSecondary),
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 8.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Default.Visibility, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(getLocalizedString("preview", language), color = Color.White, fontSize = 12.sp, maxLines = 1)
                            }

                            // Download Button
                            Button(
                                onClick = {
                                    ensurePdfDownloaded { file ->
                                        isSavingToDownloads = true
                                        scope.launch {
                                            val success = saveFileToDownloads(context, file, "$title.pdf")
                                            isSavingToDownloads = false
                                            if (success) {
                                                ScaffoldMessenger.showSnackbar(context, "Saved to Downloads folder")
                                            } else {
                                                ScaffoldMessenger.showSnackbar(context, "Failed to save file")
                                            }
                                        }
                                    }
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = DarkSecondary),
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 8.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                if (isSavingToDownloads) {
                                    CircularProgressIndicator(color = Color.White, modifier = Modifier.size(16.dp))
                                } else {
                                    Icon(Icons.Default.Download, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(getLocalizedString("download", language), color = Color.White, fontSize = 12.sp, maxLines = 1)
                                }
                            }

                            // Share Button
                            Button(
                                onClick = {
                                    ensurePdfDownloaded { file ->
                                        try {
                                            val authority = "${context.packageName}.fileprovider"
                                            val fileUri = FileProvider.getUriForFile(context, authority, file)
                                            val shareIntent = Intent(Intent.ACTION_SEND).apply {
                                                type = "application/pdf"
                                                putExtra(Intent.EXTRA_STREAM, fileUri)
                                                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                                            }
                                            context.startActivity(Intent.createChooser(shareIntent, "Share Document"))
                                        } catch (e: Exception) {
                                            e.printStackTrace()
                                            ScaffoldMessenger.showSnackbar(context, "Failed to share document")
                                        }
                                    }
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = DarkSecondary),
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 8.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(getLocalizedString("share", language), color = Color.White, fontSize = 12.sp, maxLines = 1)
                            }
                        }
                    }
                }

                // Tags selection box
                item {
                    Text(getLocalizedString("tags", language), color = MaterialTheme.colorScheme.onBackground, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Card(
                            onClick = { activeDialog = "ADD_TAG" },
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primary),
                            shape = RoundedCornerShape(8.dp),
                            modifier = Modifier.padding(end = 8.dp)
                        ) {
                            Box(modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)) {
                                Icon(Icons.Default.Add, contentDescription = "Add Tag", tint = Color.White, modifier = Modifier.size(16.dp))
                            }
                        }

                        LazyRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            items(selectedTags) { tag ->
                                Surface(
                                    color = parseHexColor(tag.color),
                                    shape = RoundedCornerShape(8.dp),
                                    modifier = Modifier.clickable {
                                        selectedTags = selectedTags.filter { it.id != tag.id }
                                    }
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        val onCol = if (isColorDark(parseHexColor(tag.color))) Color.White else Color.Black
                                        Text(text = tag.name, color = onCol, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Icon(Icons.Default.Close, contentDescription = null, tint = onCol, modifier = Modifier.size(12.dp))
                                    }
                                }
                            }
                        }
                    }
                }

                // Correspondent Editable Card
                val noneLabel = if (language == "id") "Tidak ada" else "None (Unassigned)"
                item {
                    MetadataSelectorCard(
                        label = getLocalizedString("correspondent", language),
                        value = selectedCorrespondent?.name ?: noneLabel,
                        icon = Icons.Default.Person,
                        onClick = { activeDialog = "CORRESPONDENT" }
                    )
                }

                // Document Type Editable Card
                item {
                    MetadataSelectorCard(
                        label = getLocalizedString("document_type", language),
                        value = selectedType?.name ?: noneLabel,
                        icon = Icons.Default.Category,
                        onClick = { activeDialog = "TYPE" }
                    )
                }

                // Storage Path Editable Card
                item {
                    MetadataSelectorCard(
                        label = getLocalizedString("storage_path", language),
                        value = selectedPath?.name ?: noneLabel,
                        icon = Icons.Default.Folder,
                        onClick = { activeDialog = "PATH" }
                    )
                }

                // Content View (OCR Text)
                if (contentText.isNotEmpty()) {
                    item {
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                        ) {
                            Column(modifier = Modifier.padding(16.dp)) {
                                Text(getLocalizedString("ocr_content", language), color = MaterialTheme.colorScheme.onSurface, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                                Spacer(modifier = Modifier.height(8.dp))
                                Text(text = contentText, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.8f), fontSize = 13.sp)
                            }
                        }
                    }
                }

                // Delete Action Button
                item {
                    Button(
                        onClick = { showDeleteConfirm = true },
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 16.dp)
                    ) {
                        Icon(Icons.Default.Delete, contentDescription = null, tint = Color.White)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(getLocalizedString("delete_doc", language), color = Color.White)
                    }
                }
            }
        }
    }

    // Modal dialogs
    when (activeDialog) {
        "ADD_TAG" -> {
            val availableTags = tags.filter { it !in selectedTags }
            SelectionDialog(
                title = "Add Tag",
                items = availableTags,
                itemLabel = { it.name },
                onSelect = {
                    selectedTags = selectedTags + it
                    activeDialog = null
                },
                onDismiss = { activeDialog = null }
            )
        }
        "CORRESPONDENT" -> {
            SelectionDialog(
                title = "Select Correspondent",
                items = correspondents,
                itemLabel = { it.name },
                onSelect = {
                    selectedCorrespondent = it
                    activeDialog = null
                },
                onDismiss = { activeDialog = null }
            )
        }
        "TYPE" -> {
            SelectionDialog(
                title = "Select Document Type",
                items = types,
                itemLabel = { it.name },
                onSelect = {
                    selectedType = it
                    activeDialog = null
                },
                onDismiss = { activeDialog = null }
            )
        }
        "PATH" -> {
            SelectionDialog(
                title = "Select Storage Path",
                items = paths,
                itemLabel = { it.name },
                onSelect = {
                    selectedPath = it
                    activeDialog = null
                },
                onDismiss = { activeDialog = null }
            )
        }
    }

    // Delete confirmation dialog
    if (showDeleteConfirm) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            title = { Text(getLocalizedString("delete_confirm_title", language), color = MaterialTheme.colorScheme.onSurface) },
            text = { Text(getLocalizedString("delete_confirm_desc", language), color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.8f)) },
            confirmButton = {
                TextButton(
                    onClick = {
                        showDeleteConfirm = false
                        scope.launch {
                            try {
                                repository.deleteDocument(documentId)
                                ScaffoldMessenger.showSnackbar(context, "Document deleted")
                                onBack()
                            } catch (e: Exception) {
                                e.printStackTrace()
                                ScaffoldMessenger.showSnackbar(context, "Error: ${e.localizedMessage}")
                            }
                        }
                    }
                ) {
                    Text(getLocalizedString("delete", language), color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirm = false }) {
                    Text(getLocalizedString("cancel", language), color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f))
                }
            },
            containerColor = MaterialTheme.colorScheme.surface
        )
    }

    // PDF Preview dialog
    if (showPreview && cachedPdfFile != null) {
        Dialog(
            onDismissRequest = { showPreview = false }
        ) {
            Surface(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(vertical = 24.dp),
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.background
            ) {
                Column(
                    modifier = Modifier.fillMaxSize()
                ) {
                    // Title and Close Button
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "PDF Preview",
                            color = MaterialTheme.colorScheme.onBackground,
                            fontWeight = FontWeight.Bold,
                            fontSize = 18.sp,
                            maxLines = 1,
                            overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        IconButton(onClick = { showPreview = false }) {
                            Icon(Icons.Default.Close, contentDescription = "Close", tint = MaterialTheme.colorScheme.onBackground)
                        }
                    }

                    Divider(color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.1f))

                    // Render the PDF viewer
                    PdfViewer(
                        file = cachedPdfFile!!,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
    }
}

@Composable
fun MetadataSelectorCard(
    label: String,
    value: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    onClick: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(icon, contentDescription = null, tint = DarkSecondary)
            Spacer(modifier = Modifier.width(16.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(text = label, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f), fontSize = 11.sp)
                Text(text = value, color = MaterialTheme.colorScheme.onSurface, fontWeight = FontWeight.SemiBold, fontSize = 15.sp)
            }
            Icon(Icons.Default.ArrowDropDown, contentDescription = null, tint = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f))
        }
    }
}

private suspend fun saveFileToDownloads(context: Context, file: File, displayName: String): Boolean = withContext(Dispatchers.IO) {
    try {
        val resolver = context.contentResolver
        val contentValues = ContentValues().apply {
            put(MediaStore.MediaColumns.DISPLAY_NAME, displayName)
            put(MediaStore.MediaColumns.MIME_TYPE, "application/pdf")
            if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.Q) {
                put(MediaStore.MediaColumns.RELATIVE_PATH, android.os.Environment.DIRECTORY_DOWNLOADS)
                put(MediaStore.MediaColumns.IS_PENDING, 1)
            }
        }

        val collection = if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.Q) {
            MediaStore.Downloads.EXTERNAL_CONTENT_URI
        } else {
            MediaStore.Files.getContentUri("external")
        }

        val uri = resolver.insert(collection, contentValues) ?: return@withContext false

        resolver.openOutputStream(uri).use { outputStream ->
            if (outputStream == null) return@withContext false
            file.inputStream().use { inputStream ->
                inputStream.copyTo(outputStream)
            }
        }

        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.Q) {
            contentValues.clear()
            contentValues.put(MediaStore.MediaColumns.IS_PENDING, 0)
            resolver.update(uri, contentValues, null, null)
        }
        true
    } catch (e: Exception) {
        e.printStackTrace()
        false
    }
}

@Composable
fun PdfViewer(file: File, modifier: Modifier = Modifier) {
    var pages by remember(file) { mutableStateOf<List<Bitmap>>(emptyList()) }
    var isLoading by remember(file) { mutableStateOf(true) }
    var errorMsg by remember(file) { mutableStateOf<String?>(null) }

    LaunchedEffect(file) {
        withContext(Dispatchers.IO) {
            try {
                val fileDescriptor = ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY)
                val renderer = PdfRenderer(fileDescriptor)
                val pageCount = renderer.pageCount
                val tempPages = mutableListOf<Bitmap>()
                for (i in 0 until pageCount) {
                    val page = renderer.openPage(i)
                    val scale = 1080f / page.width
                    val width = 1080
                    val height = (page.height * scale).toInt()

                    val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
                    val canvas = android.graphics.Canvas(bitmap)
                    canvas.drawColor(android.graphics.Color.WHITE)

                    page.render(bitmap, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                    tempPages.add(bitmap)
                    page.close()
                }
                renderer.close()
                fileDescriptor.close()
                pages = tempPages
                isLoading = false
            } catch (e: Exception) {
                e.printStackTrace()
                errorMsg = e.localizedMessage ?: "Failed to render PDF"
                isLoading = false
            }
        }
    }

    if (isLoading) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            CircularProgressIndicator(color = DarkSecondary)
        }
    } else if (errorMsg != null) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Text(text = errorMsg!!, color = Color.Red)
        }
    } else {
        LazyColumn(
            modifier = modifier.fillMaxSize(),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            contentPadding = PaddingValues(8.dp)
        ) {
            items(pages) { bitmap ->
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(4.dp),
                    colors = CardDefaults.cardColors(containerColor = Color.White)
                ) {
                    androidx.compose.foundation.Image(
                        bitmap = bitmap.asImageBitmap(),
                        contentDescription = "PDF Page",
                        modifier = Modifier.fillMaxWidth().wrapContentHeight()
                    )
                }
            }
        }
    }
}
