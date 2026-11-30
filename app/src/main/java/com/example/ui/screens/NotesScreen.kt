package com.example.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.domain.calc.GeoUtils
import com.example.domain.model.*
import com.example.ui.UiState
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun NotesScreen(
    notes: List<WeatherNote>,
    prefs: UserPreferences,
    weatherState: UiState<WeatherBundle>,
    onSaveNote: (existingId: String?, title: String, content: String, category: NoteCategory, attachWeatherSnapshot: Boolean) -> Unit,
    onTogglePin: (WeatherNote) -> Unit,
    onDeleteNote: (String) -> Unit,
    onBack: () -> Unit
) {
    val isBn = prefs.language == AppLanguage.BENGALI
    var searchQuery by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf<NoteCategory?>(null) }

    var showEditorDialog by remember { mutableStateOf(false) }
    var editingNote by remember { mutableStateOf<WeatherNote?>(null) }
    var draftTitle by remember { mutableStateOf("") }
    var draftContent by remember { mutableStateOf("") }
    var draftCategory by remember { mutableStateOf(NoteCategory.GENERAL) }
    var attachWeatherSnapshot by remember { mutableStateOf(true) }

    fun openEditor(existing: WeatherNote?) {
        editingNote = existing
        draftTitle = existing?.title.orEmpty()
        draftContent = existing?.content.orEmpty()
        draftCategory = existing?.category ?: NoteCategory.GENERAL
        attachWeatherSnapshot = existing == null
        showEditorDialog = true
    }

    val filteredNotes = remember(notes, searchQuery, selectedCategory) {
        val q = searchQuery.trim()
        notes.filter { n ->
            val matchesCat = selectedCategory == null || n.category == selectedCategory
            val matchesQuery = q.isBlank() ||
                n.title.contains(q, ignoreCase = true) ||
                n.content.contains(q, ignoreCase = true) ||
                (n.weatherSnapshot?.contains(q, ignoreCase = true) == true)
            matchesCat && matchesQuery
        }.sortedWith(compareByDescending<WeatherNote> { it.isPinned }.thenByDescending { it.updatedAtEpochMs })
    }

    val weatherBundle = (weatherState as? UiState.Success)?.data
    val weatherPreviewChip = weatherBundle?.let {
        "${it.location.name}: ${GeoUtils.formatTemperature(it.current.temperatureC, prefs.temperatureUnit)} · ${it.current.conditionLabel}"
    }

    if (showEditorDialog) {
        AlertDialog(
            onDismissRequest = { showEditorDialog = false },
            title = {
                Text(
                    text = if (editingNote != null) {
                        if (isBn) "নোট সম্পাদনা করুন" else "Edit Note"
                    } else {
                        if (isBn) "নতুন নোট যোগ করুন" else "New Note"
                    }
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = draftTitle,
                        onValueChange = { draftTitle = it },
                        label = { Text(if (isBn) "শিরোনাম" else "Title") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("notes_title_input")
                    )
                    OutlinedTextField(
                        value = draftContent,
                        onValueChange = { draftContent = it },
                        label = { Text(if (isBn) "বিস্তারিত লিখুন..." else "Write note details...") },
                        minLines = 3,
                        maxLines = 6,
                        modifier = Modifier.fillMaxWidth().testTag("notes_content_input")
                    )
                    Text(if (isBn) "ক্যাটাগরি" else "Category", style = MaterialTheme.typography.labelLarge)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        NoteCategory.entries.forEach { cat ->
                            FilterChip(
                                selected = draftCategory == cat,
                                onClick = { draftCategory = cat },
                                label = { Text("${cat.emoji} ${if (isBn) cat.labelBn else cat.labelEn}") }
                            )
                        }
                    }
                    if (!weatherPreviewChip.isNullOrBlank()) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = if (isBn) "বর্তমান আবহাওয়া যুক্ত করুন" else "Attach Current Weather",
                                    style = MaterialTheme.typography.labelLarge
                                )
                                Text(
                                    text = weatherPreviewChip,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                            Switch(
                                checked = attachWeatherSnapshot,
                                onCheckedChange = { attachWeatherSnapshot = it },
                                modifier = Modifier.testTag("notes_attach_weather_btn")
                            )
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onSaveNote(
                            editingNote?.id,
                            draftTitle,
                            draftContent,
                            draftCategory,
                            attachWeatherSnapshot
                        )
                        showEditorDialog = false
                    },
                    modifier = Modifier.testTag("notes_save_btn")
                ) {
                    Text(if (isBn) "সংরক্ষণ করুন" else "Save")
                }
            },
            dismissButton = {
                TextButton(onClick = { showEditorDialog = false }) {
                    Text(if (isBn) "বাতিল" else "Cancel")
                }
            }
        )
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(if (isBn) "নোট ও আবহাওয়া লগ" else "Notes & Field Journal") },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.size(48.dp)) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    IconButton(
                        onClick = { openEditor(null) },
                        modifier = Modifier.size(48.dp)
                    ) {
                        Icon(Icons.Default.NoteAdd, contentDescription = "Add Note")
                    }
                }
            )
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = { openEditor(null) },
                modifier = Modifier.testTag("notes_add_fab")
            ) {
                Icon(Icons.Default.Add, contentDescription = if (isBn) "নতুন নোট" else "New Note")
            }
        }
    ) { padding ->
        Box(
            modifier = Modifier.fillMaxSize().padding(padding),
            contentAlignment = Alignment.TopCenter
        ) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 760.dp)
                    .testTag("notes_list"),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                item {
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        label = { Text(if (isBn) "নোট খুঁজুন..." else "Search notes...") },
                        singleLine = true,
                        leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                        trailingIcon = {
                            if (searchQuery.isNotEmpty()) {
                                IconButton(onClick = { searchQuery = "" }) {
                                    Icon(Icons.Default.Clear, contentDescription = "Clear search")
                                }
                            }
                        },
                        modifier = Modifier.fillMaxWidth().testTag("notes_search_input")
                    )
                }

                item {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        item {
                            FilterChip(
                                selected = selectedCategory == null,
                                onClick = { selectedCategory = null },
                                label = { Text(if (isBn) "সব (${notes.size})" else "All (${notes.size})") },
                                modifier = Modifier.testTag("notes_cat_all")
                            )
                        }
                        items(NoteCategory.entries) { cat ->
                            FilterChip(
                                selected = selectedCategory == cat,
                                onClick = { selectedCategory = cat },
                                label = { Text("${cat.emoji} ${if (isBn) cat.labelBn else cat.labelEn}") },
                                modifier = Modifier.testTag("notes_cat_${cat.name.lowercase()}")
                            )
                        }
                    }
                }

                if (filteredNotes.isEmpty()) {
                    item {
                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            tonalElevation = 1.dp,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(24.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(Icons.Default.EditNote, contentDescription = null, modifier = Modifier.size(40.dp), tint = MaterialTheme.colorScheme.primary)
                                Text(
                                    text = if (isBn) "এখনো কোনো নোট নেই। নিচের + বাটনে চাপ দিয়ে লিখুন।" else "No notes yet. Tap + to create a weather, garden, travel, or prep note.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }

                items(filteredNotes, key = { it.id }) { note ->
                    val timeFmt = remember { SimpleDateFormat("MMM dd, HH:mm", Locale.US) }
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        tonalElevation = if (note.isPinned) 4.dp else 2.dp,
                        color = if (note.isPinned) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f) else MaterialTheme.colorScheme.surface,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(18.dp))
                            .clickable { openEditor(note) }
                            .testTag("note_card_${note.id}")
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    modifier = Modifier.weight(1f),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(note.category.emoji, style = MaterialTheme.typography.titleMedium)
                                    Column {
                                        Text(note.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                        Text(
                                            text = "${if (isBn) note.category.labelBn else note.category.labelEn} · ${timeFmt.format(Date(note.updatedAtEpochMs))}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                                IconButton(
                                    onClick = { onTogglePin(note) },
                                    modifier = Modifier.size(48.dp).testTag("notes_pin_${note.id}")
                                ) {
                                    Icon(
                                        imageVector = if (note.isPinned) Icons.Default.PushPin else Icons.Default.OutlinedFlag,
                                        contentDescription = "Pin note",
                                        tint = if (note.isPinned) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                IconButton(
                                    onClick = { onDeleteNote(note.id) },
                                    modifier = Modifier.size(48.dp).testTag("notes_delete_${note.id}")
                                ) {
                                    Icon(Icons.Default.DeleteOutline, contentDescription = "Delete note")
                                }
                            }
                            if (note.content.isNotBlank()) {
                                Text(note.content, style = MaterialTheme.typography.bodyMedium)
                            }
                            if (!note.weatherSnapshot.isNullOrBlank()) {
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.7f)
                                ) {
                                    Text(
                                        text = "🌦️ ${note.weatherSnapshot}",
                                        style = MaterialTheme.typography.labelSmall,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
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
