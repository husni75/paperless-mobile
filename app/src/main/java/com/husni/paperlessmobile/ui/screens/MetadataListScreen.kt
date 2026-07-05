package com.husni.paperlessmobile.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.husni.paperlessmobile.data.DataRepository
import com.husni.paperlessmobile.data.api.*
import com.husni.paperlessmobile.data.db.*
import com.husni.paperlessmobile.theme.DarkSecondary
import com.husni.paperlessmobile.getLocalizedString
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MetadataListScreen(
    type: String, // "TAG", "CORRESPONDENT", "DOCUMENT_TYPE", "STORAGE_PATH", "CUSTOM_FIELD", "MAIL_ACCOUNT", "MAIL_RULE", "WORKFLOW"
    repository: DataRepository,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val language = repository.connectionManager.language

    // Data lists state
    var tags by remember { mutableStateOf<List<CachedTag>>(emptyList()) }
    var correspondents by remember { mutableStateOf<List<CachedCorrespondent>>(emptyList()) }
    var types by remember { mutableStateOf<List<CachedDocumentType>>(emptyList()) }
    var paths by remember { mutableStateOf<List<CachedStoragePath>>(emptyList()) }
    var customFields by remember { mutableStateOf<List<ApiCustomField>>(emptyList()) }
    var mailAccounts by remember { mutableStateOf<List<ApiMailAccount>>(emptyList()) }
    var mailRules by remember { mutableStateOf<List<ApiMailRule>>(emptyList()) }
    var workflows by remember { mutableStateOf<List<ApiWorkflow>>(emptyList()) }

    var mailAccountsList by remember { mutableStateOf<List<ApiMailAccount>>(emptyList()) } // For mail rule account selection dropdown

    var searchQuery by remember { mutableStateOf("") }
    var isSyncing by remember { mutableStateOf(false) }

    // Dialog state
    var showEditDialog by remember { mutableStateOf(false) }
    var editingItem by remember { mutableStateOf<Any?>(null) } // null means adding

    // Form fields state (Common)
    var nameField by remember { mutableStateOf("") }

    // Tag fields
    var colorField by remember { mutableStateOf("#a6cee3") }
    var isInboxField by remember { mutableStateOf(false) }

    // Storage Path fields
    var pathField by remember { mutableStateOf("") }

    // Custom Field fields
    var customFieldDataTypeField by remember { mutableStateOf("string") }

    // Mail Account fields
    var imapServerField by remember { mutableStateOf("") }
    var imapPortField by remember { mutableStateOf("993") }
    var imapSecurityField by remember { mutableIntStateOf(2) } // 2 = SSL
    var mailUsernameField by remember { mutableStateOf("") }
    var mailPasswordField by remember { mutableStateOf("") }
    var mailAccountTypeField by remember { mutableIntStateOf(1) } // 1 = IMAP

    // Mail Rule fields
    var mailRuleAccountField by remember { mutableStateOf<Long?>(null) }
    var mailRuleOrderField by remember { mutableStateOf("1") }
    var mailRuleEnabledField by remember { mutableStateOf(true) }
    var mailRuleFolderField by remember { mutableStateOf("INBOX") }
    var mailRuleFilterFromField by remember { mutableStateOf("") }
    var mailRuleFilterToField by remember { mutableStateOf("") }
    var mailRuleFilterSubjectField by remember { mutableStateOf("") }
    var mailRuleFilterBodyField by remember { mutableStateOf("") }

    // Workflow fields
    var workflowOrderField by remember { mutableStateOf("1") }
    var workflowEnabledField by remember { mutableStateOf(true) }

    var isSavingItem by remember { mutableStateOf(false) }
    var itemToDelete by remember { mutableStateOf<Any?>(null) }

    // Dropdown open states
    var dataTypeDropdownExpanded by remember { mutableStateOf(false) }
    var securityDropdownExpanded by remember { mutableStateOf(false) }
    var accountDropdownExpanded by remember { mutableStateOf(false) }

    // Screen Title mapping
    val screenTitle = when (type) {
        "TAG" -> getLocalizedString("tags_title", language)
        "CORRESPONDENT" -> getLocalizedString("correspondents_title", language)
        "DOCUMENT_TYPE" -> getLocalizedString("document_types_title", language)
        "STORAGE_PATH" -> getLocalizedString("storage_paths_title", language)
        "CUSTOM_FIELD" -> getLocalizedString("custom_fields_title", language)
        "MAIL_ACCOUNT" -> getLocalizedString("mail_accounts_title", language)
        "MAIL_RULE" -> getLocalizedString("mail_rules_title", language)
        "WORKFLOW" -> getLocalizedString("workflows_title", language)
        else -> getLocalizedString("manage_metadata", language)
    }

    // Load data from repository
    val loadData = {
        scope.launch {
            when (type) {
                "TAG" -> tags = repository.getTags()
                "CORRESPONDENT" -> correspondents = repository.getCorrespondents()
                "DOCUMENT_TYPE" -> types = repository.getDocumentTypes()
                "STORAGE_PATH" -> paths = repository.getStoragePaths()
                "CUSTOM_FIELD" -> customFields = repository.getCustomFields()
                "MAIL_ACCOUNT" -> mailAccounts = repository.getMailAccounts()
                "MAIL_RULE" -> {
                    mailRules = repository.getMailRules()
                    mailAccountsList = repository.getMailAccounts()
                }
                "WORKFLOW" -> workflows = repository.getWorkflows()
            }
        }
    }

    LaunchedEffect(type) {
        loadData()
    }

    // Sync from server helper (sync only standard metadata locally, reload others from API)
    val syncData = {
        isSyncing = true
        scope.launch {
            try {
                if (type in listOf("TAG", "CORRESPONDENT", "DOCUMENT_TYPE", "STORAGE_PATH")) {
                    repository.syncMetadata()
                }
                loadData()
                ScaffoldMessenger.showSnackbar(context, "Data synced successfully")
            } catch (e: Exception) {
                e.printStackTrace()
                ScaffoldMessenger.showSnackbar(context, "Sync failed: ${e.localizedMessage}")
            } finally {
                isSyncing = false
            }
        }
    }

    // Local Search Filtered Items
    val filteredItems = when (type) {
        "TAG" -> tags.filter { it.name.contains(searchQuery, ignoreCase = true) }
        "CORRESPONDENT" -> correspondents.filter { it.name.contains(searchQuery, ignoreCase = true) }
        "DOCUMENT_TYPE" -> types.filter { it.name.contains(searchQuery, ignoreCase = true) }
        "STORAGE_PATH" -> paths.filter { it.name.contains(searchQuery, ignoreCase = true) || (it.path ?: "").contains(searchQuery, ignoreCase = true) }
        "CUSTOM_FIELD" -> customFields.filter { it.name.contains(searchQuery, ignoreCase = true) || it.dataType.contains(searchQuery, ignoreCase = true) }
        "MAIL_ACCOUNT" -> mailAccounts.filter { it.name.contains(searchQuery, ignoreCase = true) || it.imapServer.contains(searchQuery, ignoreCase = true) }
        "MAIL_RULE" -> mailRules.filter { it.name.contains(searchQuery, ignoreCase = true) || it.folder.contains(searchQuery, ignoreCase = true) }
        "WORKFLOW" -> workflows.filter { it.name.contains(searchQuery, ignoreCase = true) }
        else -> emptyList()
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(screenTitle, color = Color.White, fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.Default.ArrowBack, contentDescription = "Back", tint = Color.White)
                    }
                },
                actions = {
                    IconButton(onClick = { syncData() }) {
                        if (isSyncing) {
                            CircularProgressIndicator(color = Color.White, modifier = Modifier.size(24.dp))
                        } else {
                            Icon(Icons.Default.Refresh, contentDescription = "Sync", tint = Color.White)
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.primary
                )
            )
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = {
                    // Reset all form fields for new item creation
                    editingItem = null
                    nameField = ""
                    colorField = "#a6cee3"
                    isInboxField = false
                    pathField = ""
                    customFieldDataTypeField = "string"
                    imapServerField = ""
                    imapPortField = "993"
                    imapSecurityField = 2
                    mailUsernameField = ""
                    mailPasswordField = ""
                    mailAccountTypeField = 1
                    mailRuleAccountField = mailAccountsList.firstOrNull()?.id
                    mailRuleOrderField = "1"
                    mailRuleEnabledField = true
                    mailRuleFolderField = "INBOX"
                    mailRuleFilterFromField = ""
                    mailRuleFilterToField = ""
                    mailRuleFilterSubjectField = ""
                    mailRuleFilterBodyField = ""
                    workflowOrderField = "1"
                    workflowEnabledField = true
                    showEditDialog = true
                },
                containerColor = DarkSecondary
            ) {
                Icon(Icons.Default.Add, contentDescription = "Add New", tint = Color.White)
            }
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
            
            // Search Input
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = { Text(getLocalizedString("search_hint", language)) },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, tint = Color.Gray) },
                trailingIcon = {
                    if (searchQuery.isNotEmpty()) {
                        IconButton(onClick = { searchQuery = "" }) {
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

            // Items List
            if (filteredItems.isEmpty()) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = if (searchQuery.isEmpty()) "No items found" else "No matching items found",
                        color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.6f)
                    )
                }
            } else {
                LazyColumn(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    contentPadding = PaddingValues(bottom = 80.dp) // Provide spacing for FAB
                ) {
                    items(filteredItems) { item ->
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(16.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                // Dynamic Leading Element based on type
                                when (type) {
                                    "TAG" -> {
                                        val tag = item as CachedTag
                                        val parseCol = parseHexColor(tag.color)
                                        val textCol = if (isColorDark(parseCol)) Color.White else Color.Black
                                        Surface(
                                            color = parseCol,
                                            shape = RoundedCornerShape(8.dp),
                                            modifier = Modifier.padding(end = 12.dp)
                                        ) {
                                            Text(
                                                text = tag.name.take(1).uppercase(),
                                                color = textCol,
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 14.sp,
                                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                            )
                                        }
                                    }
                                    "CORRESPONDENT" -> {
                                        Icon(Icons.Default.Person, contentDescription = null, tint = DarkSecondary, modifier = Modifier.size(28.dp).padding(end = 8.dp))
                                    }
                                    "DOCUMENT_TYPE" -> {
                                        Icon(Icons.Default.Category, contentDescription = null, tint = DarkSecondary, modifier = Modifier.size(28.dp).padding(end = 8.dp))
                                    }
                                    "STORAGE_PATH" -> {
                                        Icon(Icons.Default.Folder, contentDescription = null, tint = DarkSecondary, modifier = Modifier.size(28.dp).padding(end = 8.dp))
                                    }
                                    "CUSTOM_FIELD" -> {
                                        Icon(Icons.Default.SettingsApplications, contentDescription = null, tint = DarkSecondary, modifier = Modifier.size(28.dp).padding(end = 8.dp))
                                    }
                                    "MAIL_ACCOUNT" -> {
                                        Icon(Icons.Default.Email, contentDescription = null, tint = DarkSecondary, modifier = Modifier.size(28.dp).padding(end = 8.dp))
                                    }
                                    "MAIL_RULE" -> {
                                        Icon(Icons.Default.Rule, contentDescription = null, tint = DarkSecondary, modifier = Modifier.size(28.dp).padding(end = 8.dp))
                                    }
                                    "WORKFLOW" -> {
                                        Icon(Icons.Default.AccountTree, contentDescription = null, tint = DarkSecondary, modifier = Modifier.size(28.dp).padding(end = 8.dp))
                                    }
                                }

                                // Text details
                                Column(
                                    modifier = Modifier.weight(1f)
                                ) {
                                    val nameText = when (type) {
                                        "TAG" -> (item as CachedTag).name
                                        "CORRESPONDENT" -> (item as CachedCorrespondent).name
                                        "DOCUMENT_TYPE" -> (item as CachedDocumentType).name
                                        "STORAGE_PATH" -> (item as CachedStoragePath).name
                                        "CUSTOM_FIELD" -> (item as ApiCustomField).name
                                        "MAIL_ACCOUNT" -> (item as ApiMailAccount).name
                                        "MAIL_RULE" -> (item as ApiMailRule).name
                                        "WORKFLOW" -> (item as ApiWorkflow).name
                                        else -> ""
                                    }
                                    Text(
                                        text = nameText,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 16.sp,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )

                                    // Dynamic Subtitle descriptions
                                    when (type) {
                                        "STORAGE_PATH" -> {
                                            val path = (item as CachedStoragePath).path
                                            if (!path.isNullOrEmpty()) {
                                                Text(text = path, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f), fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                            }
                                        }
                                        "TAG" -> {
                                            val tag = item as CachedTag
                                            if (tag.isInbox) {
                                                Text(text = "Inbox Tag", color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.SemiBold, fontSize = 11.sp)
                                            }
                                        }
                                        "CUSTOM_FIELD" -> {
                                            val cf = item as ApiCustomField
                                            Text(text = "Type: ${cf.dataType.uppercase()}", color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f), fontSize = 12.sp)
                                        }
                                        "MAIL_ACCOUNT" -> {
                                            val acc = item as ApiMailAccount
                                            Text(text = "${acc.username} (${acc.imapServer})", color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f), fontSize = 12.sp, maxLines = 1)
                                        }
                                        "MAIL_RULE" -> {
                                            val rule = item as ApiMailRule
                                            val activeLabel = if (rule.enabled) "Active" else "Disabled"
                                            Text(text = "$activeLabel • Folder: ${rule.folder}", color = if (rule.enabled) MaterialTheme.colorScheme.primary else Color.Gray, fontSize = 12.sp)
                                        }
                                        "WORKFLOW" -> {
                                            val wf = item as ApiWorkflow
                                            val activeLabel = if (wf.enabled) "Active" else "Disabled"
                                            Text(text = "$activeLabel • Order: ${wf.order}", color = if (wf.enabled) MaterialTheme.colorScheme.primary else Color.Gray, fontSize = 12.sp)
                                        }
                                    }
                                }

                                // Actions (Edit, Delete)
                                IconButton(
                                    onClick = {
                                        // Set editing item and populate fields
                                        editingItem = item
                                        nameField = when (type) {
                                            "TAG" -> (item as CachedTag).name
                                            "CORRESPONDENT" -> (item as CachedCorrespondent).name
                                            "DOCUMENT_TYPE" -> (item as CachedDocumentType).name
                                            "STORAGE_PATH" -> (item as CachedStoragePath).name
                                            "CUSTOM_FIELD" -> (item as ApiCustomField).name
                                            "MAIL_ACCOUNT" -> (item as ApiMailAccount).name
                                            "MAIL_RULE" -> (item as ApiMailRule).name
                                            "WORKFLOW" -> (item as ApiWorkflow).name
                                            else -> ""
                                        }

                                        when (type) {
                                            "TAG" -> {
                                                val tag = item as CachedTag
                                                colorField = tag.color
                                                isInboxField = tag.isInbox
                                            }
                                            "STORAGE_PATH" -> {
                                                val storagePath = item as CachedStoragePath
                                                pathField = storagePath.path ?: ""
                                            }
                                            "CUSTOM_FIELD" -> {
                                                val cf = item as ApiCustomField
                                                customFieldDataTypeField = cf.dataType
                                            }
                                            "MAIL_ACCOUNT" -> {
                                                val acc = item as ApiMailAccount
                                                imapServerField = acc.imapServer
                                                imapPortField = acc.imapPort.toString()
                                                imapSecurityField = acc.imapSecurity
                                                mailUsernameField = acc.username
                                                mailPasswordField = "" // Kept blank unless resetting
                                                mailAccountTypeField = acc.accountType
                                            }
                                            "MAIL_RULE" -> {
                                                val rule = item as ApiMailRule
                                                mailRuleAccountField = rule.account
                                                mailRuleOrderField = rule.order.toString()
                                                mailRuleEnabledField = rule.enabled
                                                mailRuleFolderField = rule.folder
                                                mailRuleFilterFromField = rule.filterFrom ?: ""
                                                mailRuleFilterToField = rule.filterTo ?: ""
                                                mailRuleFilterSubjectField = rule.filterSubject ?: ""
                                                mailRuleFilterBodyField = rule.filterBody ?: ""
                                            }
                                            "WORKFLOW" -> {
                                                val wf = item as ApiWorkflow
                                                workflowOrderField = wf.order.toString()
                                                workflowEnabledField = wf.enabled
                                            }
                                        }
                                        showEditDialog = true
                                    }
                                ) {
                                    Icon(Icons.Default.Edit, contentDescription = "Edit", tint = MaterialTheme.colorScheme.primary)
                                }

                                IconButton(
                                    onClick = { itemToDelete = item }
                                ) {
                                    Icon(Icons.Default.Delete, contentDescription = "Delete", tint = MaterialTheme.colorScheme.error)
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    // Add / Edit Dialog
    if (showEditDialog) {
        val isEdit = editingItem != null
        val dialogTitle = if (isEdit) getLocalizedString("edit_item", language) else getLocalizedString("add_new", language)
        val scrollState = rememberScrollState()

        AlertDialog(
            onDismissRequest = { if (!isSavingItem) showEditDialog = false },
            title = { Text(dialogTitle, fontWeight = FontWeight.Bold) },
            text = {
                Column(
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .verticalScroll(scrollState)
                ) {
                    // Name field (Common to all)
                    OutlinedTextField(
                        value = nameField,
                        onValueChange = { nameField = it },
                        label = { Text(getLocalizedString("metadata_name", language)) },
                        singleLine = true,
                        enabled = !isSavingItem,
                        colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = DarkSecondary, unfocusedBorderColor = Color.Gray),
                        modifier = Modifier.fillMaxWidth()
                    )

                    // Tag specific fields
                    if (type == "TAG") {
                        OutlinedTextField(
                            value = colorField,
                            onValueChange = { colorField = it },
                            label = { Text(getLocalizedString("metadata_color", language)) },
                            singleLine = true,
                            enabled = !isSavingItem,
                            colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = DarkSecondary, unfocusedBorderColor = Color.Gray),
                            modifier = Modifier.fillMaxWidth()
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(getLocalizedString("metadata_is_inbox", language))
                            Switch(
                                checked = isInboxField,
                                onCheckedChange = { isInboxField = it },
                                enabled = !isSavingItem,
                                colors = SwitchDefaults.colors(checkedThumbColor = DarkSecondary, checkedTrackColor = DarkSecondary.copy(alpha = 0.5f))
                            )
                        }
                    }

                    // Storage Path specific fields
                    if (type == "STORAGE_PATH") {
                        OutlinedTextField(
                            value = pathField,
                            onValueChange = { pathField = it },
                            label = { Text(getLocalizedString("metadata_path", language)) },
                            singleLine = true,
                            enabled = !isSavingItem,
                            colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = DarkSecondary, unfocusedBorderColor = Color.Gray),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }

                    // Custom Field specific fields
                    if (type == "CUSTOM_FIELD") {
                        Box(modifier = Modifier.fillMaxWidth()) {
                            OutlinedTextField(
                                value = customFieldDataTypeField.uppercase(),
                                onValueChange = {},
                                label = { Text("Data Type") },
                                readOnly = true,
                                trailingIcon = {
                                    IconButton(onClick = { dataTypeDropdownExpanded = true }) {
                                        Icon(Icons.Default.ArrowDropDown, contentDescription = null)
                                    }
                                },
                                modifier = Modifier.fillMaxWidth()
                            )
                            DropdownMenu(
                                expanded = dataTypeDropdownExpanded,
                                onDismissRequest = { dataTypeDropdownExpanded = false }
                            ) {
                                listOf("string", "url", "date", "boolean", "integer", "float", "monetary", "documentlink", "select", "longtext").forEach { dt ->
                                    DropdownMenuItem(
                                        text = { Text(dt.uppercase()) },
                                        onClick = {
                                            customFieldDataTypeField = dt
                                            dataTypeDropdownExpanded = false
                                        }
                                    )
                                }
                            }
                        }
                    }

                    // Mail Account specific fields
                    if (type == "MAIL_ACCOUNT") {
                        OutlinedTextField(
                            value = imapServerField,
                            onValueChange = { imapServerField = it },
                            label = { Text("IMAP Server") },
                            singleLine = true,
                            enabled = !isSavingItem,
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = imapPortField,
                            onValueChange = { imapPortField = it },
                            label = { Text("IMAP Port") },
                            singleLine = true,
                            enabled = !isSavingItem,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Box(modifier = Modifier.fillMaxWidth()) {
                            val securityLabel = when (imapSecurityField) {
                                1 -> "None"
                                2 -> "SSL/TLS"
                                3 -> "STARTTLS"
                                else -> "SSL/TLS"
                            }
                            OutlinedTextField(
                                value = securityLabel,
                                onValueChange = {},
                                label = { Text("IMAP Security") },
                                readOnly = true,
                                trailingIcon = {
                                    IconButton(onClick = { securityDropdownExpanded = true }) {
                                        Icon(Icons.Default.ArrowDropDown, contentDescription = null)
                                    }
                                },
                                modifier = Modifier.fillMaxWidth()
                            )
                            DropdownMenu(
                                expanded = securityDropdownExpanded,
                                onDismissRequest = { securityDropdownExpanded = false }
                            ) {
                                listOf(Pair(1, "None"), Pair(2, "SSL/TLS"), Pair(3, "STARTTLS")).forEach { pair ->
                                    DropdownMenuItem(
                                        text = { Text(pair.second) },
                                        onClick = {
                                            imapSecurityField = pair.first
                                            securityDropdownExpanded = false
                                        }
                                    )
                                }
                            }
                        }
                        OutlinedTextField(
                            value = mailUsernameField,
                            onValueChange = { mailUsernameField = it },
                            label = { Text("Username") },
                            singleLine = true,
                            enabled = !isSavingItem,
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = mailPasswordField,
                            onValueChange = { mailPasswordField = it },
                            label = { Text(if (isEdit) "Password (leave blank to keep)" else "Password") },
                            singleLine = true,
                            enabled = !isSavingItem,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }

                    // Mail Rule specific fields
                    if (type == "MAIL_RULE") {
                        // Account Dropdown
                        Box(modifier = Modifier.fillMaxWidth()) {
                            val selectedAccountName = mailAccountsList.find { it.id == mailRuleAccountField }?.name ?: "Select Mail Account"
                            OutlinedTextField(
                                value = selectedAccountName,
                                onValueChange = {},
                                label = { Text("Mail Account") },
                                readOnly = true,
                                trailingIcon = {
                                    IconButton(onClick = { accountDropdownExpanded = true }) {
                                        Icon(Icons.Default.ArrowDropDown, contentDescription = null)
                                    }
                                },
                                modifier = Modifier.fillMaxWidth()
                            )
                            DropdownMenu(
                                expanded = accountDropdownExpanded,
                                onDismissRequest = { accountDropdownExpanded = false }
                            ) {
                                mailAccountsList.forEach { acc ->
                                    DropdownMenuItem(
                                        text = { Text(acc.name) },
                                        onClick = {
                                            mailRuleAccountField = acc.id
                                            accountDropdownExpanded = false
                                        }
                                    )
                                }
                            }
                        }
                        OutlinedTextField(
                            value = mailRuleOrderField,
                            onValueChange = { mailRuleOrderField = it },
                            label = { Text("Order") },
                            singleLine = true,
                            enabled = !isSavingItem,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("Rule Enabled")
                            Switch(
                                checked = mailRuleEnabledField,
                                onCheckedChange = { mailRuleEnabledField = it },
                                enabled = !isSavingItem,
                                colors = SwitchDefaults.colors(checkedThumbColor = DarkSecondary, checkedTrackColor = DarkSecondary.copy(alpha = 0.5f))
                            )
                        }
                        OutlinedTextField(
                            value = mailRuleFolderField,
                            onValueChange = { mailRuleFolderField = it },
                            label = { Text("IMAP Folder") },
                            singleLine = true,
                            enabled = !isSavingItem,
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = mailRuleFilterFromField,
                            onValueChange = { mailRuleFilterFromField = it },
                            label = { Text("Filter From") },
                            singleLine = true,
                            enabled = !isSavingItem,
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = mailRuleFilterSubjectField,
                            onValueChange = { mailRuleFilterSubjectField = it },
                            label = { Text("Filter Subject") },
                            singleLine = true,
                            enabled = !isSavingItem,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }

                    // Workflow specific fields
                    if (type == "WORKFLOW") {
                        OutlinedTextField(
                            value = workflowOrderField,
                            onValueChange = { workflowOrderField = it },
                            label = { Text("Order") },
                            singleLine = true,
                            enabled = !isSavingItem,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("Workflow Enabled")
                            Switch(
                                checked = workflowEnabledField,
                                onCheckedChange = { workflowEnabledField = it },
                                enabled = !isSavingItem,
                                colors = SwitchDefaults.colors(checkedThumbColor = DarkSecondary, checkedTrackColor = DarkSecondary.copy(alpha = 0.5f))
                            )
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (nameField.isBlank()) {
                            ScaffoldMessenger.showSnackbar(context, "Name cannot be empty")
                            return@Button
                        }
                        
                        isSavingItem = true
                        scope.launch {
                            try {
                                if (isEdit) {
                                    val id = when (type) {
                                        "TAG" -> (editingItem as CachedTag).id
                                        "CORRESPONDENT" -> (editingItem as CachedCorrespondent).id
                                        "DOCUMENT_TYPE" -> (editingItem as CachedDocumentType).id
                                        "STORAGE_PATH" -> (editingItem as CachedStoragePath).id
                                        "CUSTOM_FIELD" -> (editingItem as ApiCustomField).id
                                        "MAIL_ACCOUNT" -> (editingItem as ApiMailAccount).id
                                        "MAIL_RULE" -> (editingItem as ApiMailRule).id
                                        "WORKFLOW" -> (editingItem as ApiWorkflow).id
                                        else -> 0L
                                    }
                                    when (type) {
                                        "TAG" -> repository.updateTag(id, nameField, colorField, isInboxField)
                                        "CORRESPONDENT" -> repository.updateCorrespondent(id, nameField)
                                        "DOCUMENT_TYPE" -> repository.updateDocumentType(id, nameField)
                                        "STORAGE_PATH" -> repository.updateStoragePath(id, nameField, pathField.ifEmpty { null })
                                        "CUSTOM_FIELD" -> repository.updateCustomField(id, nameField, customFieldDataTypeField)
                                        "MAIL_ACCOUNT" -> repository.updateMailAccount(id, nameField, imapServerField, imapPortField.toIntOrNull() ?: 993, imapSecurityField, mailUsernameField, mailPasswordField, mailAccountTypeField)
                                        "MAIL_RULE" -> repository.updateMailRule(id, nameField, mailRuleAccountField ?: 0L, mailRuleOrderField.toIntOrNull() ?: 1, mailRuleEnabledField, mailRuleFolderField, mailRuleFilterFromField.ifEmpty { null }, mailRuleFilterToField.ifEmpty { null }, mailRuleFilterSubjectField.ifEmpty { null }, mailRuleFilterBodyField.ifEmpty { null })
                                        "WORKFLOW" -> repository.updateWorkflow(id, nameField, workflowOrderField.toIntOrNull() ?: 1, workflowEnabledField)
                                    }
                                } else {
                                    when (type) {
                                        "TAG" -> repository.createTag(nameField, colorField, isInboxField)
                                        "CORRESPONDENT" -> repository.createCorrespondent(nameField)
                                        "DOCUMENT_TYPE" -> repository.createDocumentType(nameField)
                                        "STORAGE_PATH" -> repository.createStoragePath(nameField, pathField.ifEmpty { null })
                                        "CUSTOM_FIELD" -> repository.createCustomField(nameField, customFieldDataTypeField)
                                        "MAIL_ACCOUNT" -> repository.createMailAccount(nameField, imapServerField, imapPortField.toIntOrNull() ?: 993, imapSecurityField, mailUsernameField, mailPasswordField, mailAccountTypeField)
                                        "MAIL_RULE" -> repository.createMailRule(nameField, mailRuleAccountField ?: 0L, mailRuleOrderField.toIntOrNull() ?: 1, mailRuleEnabledField, mailRuleFolderField, mailRuleFilterFromField.ifEmpty { null }, mailRuleFilterToField.ifEmpty { null }, mailRuleFilterSubjectField.ifEmpty { null }, mailRuleFilterBodyField.ifEmpty { null })
                                        "WORKFLOW" -> repository.createWorkflow(nameField, workflowOrderField.toIntOrNull() ?: 1, workflowEnabledField)
                                    }
                                }
                                loadData()
                                showEditDialog = false
                                ScaffoldMessenger.showSnackbar(context, "Item saved successfully")
                            } catch (e: Exception) {
                                e.printStackTrace()
                                ScaffoldMessenger.showSnackbar(context, "Error: ${e.localizedMessage}")
                            } finally {
                                isSavingItem = false
                            }
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = DarkSecondary),
                    enabled = !isSavingItem
                ) {
                    if (isSavingItem) {
                        CircularProgressIndicator(color = Color.White, modifier = Modifier.size(20.dp))
                    } else {
                        Text(getLocalizedString("save", language), color = Color.White)
                    }
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { showEditDialog = false },
                    enabled = !isSavingItem
                ) {
                    Text(getLocalizedString("cancel", language), color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f))
                }
            },
            containerColor = MaterialTheme.colorScheme.surface
        )
    }

    // Delete Confirmation Dialog
    if (itemToDelete != null) {
        AlertDialog(
            onDismissRequest = { itemToDelete = null },
            title = { Text(getLocalizedString("delete", language), color = MaterialTheme.colorScheme.error) },
            text = { Text(getLocalizedString("confirm_delete_metadata", language)) },
            confirmButton = {
                TextButton(
                    onClick = {
                        val item = itemToDelete!!
                        itemToDelete = null
                        scope.launch {
                            try {
                                val id = when (type) {
                                    "TAG" -> (item as CachedTag).id
                                    "CORRESPONDENT" -> (item as CachedCorrespondent).id
                                    "DOCUMENT_TYPE" -> (item as CachedDocumentType).id
                                    "STORAGE_PATH" -> (item as CachedStoragePath).id
                                    "CUSTOM_FIELD" -> (item as ApiCustomField).id
                                    "MAIL_ACCOUNT" -> (item as ApiMailAccount).id
                                    "MAIL_RULE" -> (item as ApiMailRule).id
                                    "WORKFLOW" -> (item as ApiWorkflow).id
                                    else -> 0L
                                }
                                when (type) {
                                    "TAG" -> repository.deleteTag(id)
                                    "CORRESPONDENT" -> repository.deleteCorrespondent(id)
                                    "DOCUMENT_TYPE" -> repository.deleteDocumentType(id)
                                    "STORAGE_PATH" -> repository.deleteStoragePath(id)
                                    "CUSTOM_FIELD" -> repository.deleteCustomField(id)
                                    "MAIL_ACCOUNT" -> repository.deleteMailAccount(id)
                                    "MAIL_RULE" -> repository.deleteMailRule(id)
                                    "WORKFLOW" -> repository.deleteWorkflow(id)
                                }
                                loadData()
                                ScaffoldMessenger.showSnackbar(context, "Item deleted successfully")
                            } catch (e: Exception) {
                                e.printStackTrace()
                                ScaffoldMessenger.showSnackbar(context, "Delete failed: ${e.localizedMessage}")
                            }
                        }
                    }
                ) {
                    Text(getLocalizedString("delete", language), color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { itemToDelete = null }) {
                    Text(getLocalizedString("cancel", language), color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f))
                }
            },
            containerColor = MaterialTheme.colorScheme.surface
        )
    }
}
