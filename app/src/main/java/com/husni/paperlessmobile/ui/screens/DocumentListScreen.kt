package com.husni.paperlessmobile.ui.screens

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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.ui.text.input.ImeAction
import com.husni.paperlessmobile.data.DataRepository
import com.husni.paperlessmobile.data.db.*
import com.husni.paperlessmobile.theme.DarkPrimary
import com.husni.paperlessmobile.theme.DarkSecondary
import com.husni.paperlessmobile.getLocalizedString
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DocumentListScreen(
    repository: DataRepository,
    onNavigateToDetail: (Long) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val scope = rememberCoroutineScope()
    var query by remember { mutableStateOf("") }
    
    var tags by remember { mutableStateOf<List<CachedTag>>(emptyList()) }
    var correspondents by remember { mutableStateOf<List<CachedCorrespondent>>(emptyList()) }
    var types by remember { mutableStateOf<List<CachedDocumentType>>(emptyList()) }

    var selectedTag by remember { mutableStateOf<CachedTag?>(null) }
    var selectedCorrespondent by remember { mutableStateOf<CachedCorrespondent?>(null) }
    var selectedType by remember { mutableStateOf<CachedDocumentType?>(null) }

    var documents by remember { mutableStateOf<List<CachedDocument>>(emptyList()) }
    var isLoading by remember { mutableStateOf(false) }

    // Pagination states
    var currentPage by remember { mutableIntStateOf(1) }
    var hasNextPage by remember { mutableStateOf(false) }
    var isLoadingMore by remember { mutableStateOf(false) }

    // Sorting state
    var selectedOrdering by remember { mutableStateOf("-created") }

    var activeDialog by remember { mutableStateOf<String?>(null) } // "TAG", "CORRESPONDENT", "TYPE", "SORT" or null

    val listState = rememberLazyListState()

    val loadDocuments = { isRefresh: Boolean ->
        scope.launch {
            if (isRefresh) {
                isLoading = true
                currentPage = 1
                try {
                    val result = repository.fetchDocuments(
                        query = query.ifEmpty { null },
                        tagId = selectedTag?.id,
                        correspondentId = selectedCorrespondent?.id,
                        typeId = selectedType?.id,
                        page = 1,
                        pageSize = 20,
                        ordering = selectedOrdering
                    )
                    documents = result.results
                    hasNextPage = result.hasNext
                } catch (e: Exception) {
                    e.printStackTrace()
                } finally {
                    isLoading = false
                }
            } else {
                if (hasNextPage && !isLoadingMore && !isLoading) {
                    isLoadingMore = true
                    val nextPage = currentPage + 1
                    try {
                        val result = repository.fetchDocuments(
                            query = query.ifEmpty { null },
                            tagId = selectedTag?.id,
                            correspondentId = selectedCorrespondent?.id,
                            typeId = selectedType?.id,
                            page = nextPage,
                            pageSize = 20,
                            ordering = selectedOrdering
                        )
                        documents = documents + result.results
                        currentPage = nextPage
                        hasNextPage = result.hasNext
                    } catch (e: Exception) {
                        e.printStackTrace()
                    } finally {
                        isLoadingMore = false
                    }
                }
            }
        }
    }

    LaunchedEffect(Unit) {
        tags = repository.getTags()
        correspondents = repository.getCorrespondents()
        types = repository.getDocumentTypes()
        loadDocuments(true)
    }

    LaunchedEffect(selectedTag, selectedCorrespondent, selectedType, selectedOrdering) {
        loadDocuments(true)
    }

    // Endless scroll detection
    val shouldLoadMore = remember {
        derivedStateOf {
            val layoutInfo = listState.layoutInfo
            val totalItemsNumber = layoutInfo.totalItemsCount
            val lastVisibleItemIndex = (layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: 0) + 1
            
            totalItemsNumber > 0 && lastVisibleItemIndex >= (totalItemsNumber - 3)
        }
    }

    LaunchedEffect(shouldLoadMore.value) {
        if (shouldLoadMore.value && hasNextPage && !isLoadingMore && !isLoading) {
            loadDocuments(false)
        }
    }

    val language = repository.connectionManager.language

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(getLocalizedString("documents", language), color = Color.White, fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.Default.ArrowBack, contentDescription = "Back", tint = Color.White)
                    }
                },
                actions = {
                    IconButton(onClick = { loadDocuments(true) }) {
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
        Column(
            modifier = modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Search Input
            OutlinedTextField(
                value = query,
                onValueChange = { 
                    query = it
                },
                placeholder = { Text(getLocalizedString("search_hint", language)) },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, tint = Color.Gray) },
                trailingIcon = {
                    if (query.isNotEmpty()) {
                        IconButton(onClick = { query = ""; loadDocuments(true) }) {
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
                keyboardOptions = KeyboardOptions(
                    imeAction = ImeAction.Search
                ),
                keyboardActions = KeyboardActions(
                    onSearch = { loadDocuments(true) }
                ),
                modifier = Modifier.fillMaxWidth()
            )
            
            // Search execution helper
            Button(
                onClick = { loadDocuments(true) },
                colors = ButtonDefaults.buttonColors(containerColor = DarkSecondary),
                modifier = Modifier.align(Alignment.End)
            ) {
                Text(getLocalizedString("search", language), color = Color.White)
            }

            // Filter & Sorting Chips
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                item {
                    val sortLabel = when (selectedOrdering) {
                        "-created" -> getLocalizedString("sort_created_desc", language)
                        "created" -> getLocalizedString("sort_created_asc", language)
                        "-added" -> getLocalizedString("sort_added_desc", language)
                        "title" -> getLocalizedString("sort_title_asc", language)
                        "-title" -> getLocalizedString("sort_title_desc", language)
                        else -> getLocalizedString("sort", language)
                    }
                    FilterChip(
                        selected = true,
                        onClick = { activeDialog = "SORT" },
                        label = { Text(sortLabel) },
                        leadingIcon = {
                            Icon(
                                Icons.Default.Sort,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    )
                }

                item {
                    FilterChip(
                        selected = selectedTag != null,
                        onClick = { activeDialog = "TAG" },
                        label = { Text(selectedTag?.name ?: getLocalizedString("filter_tag", language)) },
                        trailingIcon = selectedTag?.let {
                            {
                                Icon(
                                    Icons.Default.Close,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp).clickable { selectedTag = null }
                                )
                            }
                        }
                    )
                }

                item {
                    FilterChip(
                        selected = selectedCorrespondent != null,
                        onClick = { activeDialog = "CORRESPONDENT" },
                        label = { Text(selectedCorrespondent?.name ?: getLocalizedString("filter_corr", language)) },
                        trailingIcon = selectedCorrespondent?.let {
                            {
                                Icon(
                                    Icons.Default.Close,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp).clickable { selectedCorrespondent = null }
                                )
                            }
                        }
                    )
                }

                item {
                    FilterChip(
                        selected = selectedType != null,
                        onClick = { activeDialog = "TYPE" },
                        label = { Text(selectedType?.name ?: getLocalizedString("filter_type", language)) },
                        trailingIcon = selectedType?.let {
                            {
                                Icon(
                                    Icons.Default.Close,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp).clickable { selectedType = null }
                                )
                            }
                        }
                    )
                }
            }

            // Documents List
            if (isLoading) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = DarkSecondary)
                }
            } else if (documents.isEmpty()) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text(getLocalizedString("no_docs_filter", language), color = Color.Gray)
                }
            } else {
                LazyColumn(
                    state = listState,
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.fillMaxSize()
                ) {
                    items(documents) { doc ->
                        DocumentCard(
                            doc = doc,
                            tagsMap = tags.associateBy { it.id },
                            onClick = { onNavigateToDetail(doc.id) }
                        )
                    }
                    if (isLoadingMore) {
                        item {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(16.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                CircularProgressIndicator(color = DarkSecondary)
                            }
                        }
                    }
                }
            }
        }
    }

    // Modal filter selection dialogs
    when (activeDialog) {
        "SORT" -> {
            SelectionDialog(
                title = getLocalizedString("sort", language),
                items = listOf(
                    Pair("-created", getLocalizedString("sort_created_desc", language)),
                    Pair("created", getLocalizedString("sort_created_asc", language)),
                    Pair("-added", getLocalizedString("sort_added_desc", language)),
                    Pair("title", getLocalizedString("sort_title_asc", language)),
                    Pair("-title", getLocalizedString("sort_title_desc", language))
                ),
                itemLabel = { it.second },
                onSelect = {
                    selectedOrdering = it.first
                    activeDialog = null
                },
                onDismiss = { activeDialog = null }
            )
        }
        "TAG" -> {
            SelectionDialog(
                title = "Select Tag",
                items = tags,
                itemLabel = { it.name },
                onSelect = {
                    selectedTag = it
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
    }
}

@Composable
fun DocumentCard(
    doc: CachedDocument,
    tagsMap: Map<Long, CachedTag>,
    onClick: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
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

            // Tag chips list
            val docTags = doc.tags.mapNotNull { tagsMap[it] }
            if (docTags.isNotEmpty()) {
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    items(docTags) { tag ->
                        TagChipItem(tag = tag)
                    }
                }
            }
        }
    }
}

@Composable
fun TagChipItem(tag: CachedTag) {
    val composeColor = parseHexColor(tag.color)
    val onColor = if (isColorDark(composeColor)) Color.White else Color.Black

    Surface(
        color = composeColor,
        shape = RoundedCornerShape(8.dp),
        modifier = Modifier.padding(top = 4.dp)
    ) {
        Text(
            text = tag.name,
            color = onColor,
            fontSize = 11.sp,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
        )
    }
}

@Composable
fun <T> SelectionDialog(
    title: String,
    items: List<T>,
    itemLabel: (T) -> String,
    onSelect: (T) -> Unit,
    onDismiss: () -> Unit
) {
    Dialog(onDismissRequest = onDismiss) {
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 400.dp),
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
        ) {
            Column(
                modifier = Modifier.padding(16.dp)
            ) {
                Text(
                    text = title,
                    color = MaterialTheme.colorScheme.onSurface,
                    fontWeight = FontWeight.Bold,
                    fontSize = 18.sp,
                    modifier = Modifier.padding(bottom = 16.dp)
                )

                if (items.isEmpty()) {
                    Box(
                        modifier = Modifier.weight(1f).fillMaxWidth(),
                        contentAlignment = Alignment.Center
                    ) {
                        Text("No items available", color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f))
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(items) { item ->
                            Text(
                                text = itemLabel(item),
                                color = MaterialTheme.colorScheme.onSurface,
                                fontSize = 16.sp,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { onSelect(item) }
                                    .padding(vertical = 12.dp)
                            )
                            Divider(color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.1f))
                        }
                    }
                }
            }
        }
    }
}

// Helpers for color operations
fun parseHexColor(hex: String): Color {
    return try {
        Color(android.graphics.Color.parseColor(hex))
    } catch (e: Exception) {
        Color.Gray
    }
}

fun isColorDark(color: Color): Boolean {
    val darkness = 1 - (0.299 * color.red + 0.587 * color.green + 0.114 * color.blue)
    return darkness >= 0.5
}
