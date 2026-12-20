package com.example.bd2modmanager.ui.screens

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.filled.Language
import com.example.bd2modmanager.i18n.I18n
import com.example.bd2modmanager.i18n.tr
import com.example.bd2modmanager.i18n.trf
import android.content.Context
import android.net.Uri
import android.provider.DocumentsContract
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Category
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FilterList
import androidx.compose.material.icons.filled.Movie
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.TriStateCheckbox
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.state.ToggleableState
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntRect
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupPositionProvider
import androidx.compose.ui.window.PopupProperties
import coil.compose.AsyncImage
import com.valentinilk.shimmer.shimmer
import coil.request.ImageRequest
import com.example.bd2modmanager.data.model.ModInfo
import com.example.bd2modmanager.data.model.ResolutionState
import com.example.bd2modmanager.data.repository.CatalogEntry
import com.example.bd2modmanager.data.repository.CharacterCatalog
import com.example.bd2modmanager.ui.viewmodel.MainViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

private val IdleBlue = Color(0xFF1E88E5)
private val CutsceneAmber = Color(0xFFF9A825)
private val DatingPink = Color(0xFFD81B60)
private val OtherPurple = Color(0xFF8E24AA)
private val MissingGrey = Color(0xFF9E9E9E)

private enum class ShowFilter(val label: String) {
    ALL("All"),
    HAS_IDLE("Has IDLE"),
    HAS_CUT("Has CUTSCENE"),
    BOTH("IDLE + CUTSCENE"),
    ONE("Only one of them"),
    NEITHER("Neither"),
    DATING("Dating")
}

private enum class SortMode(val label: String) {
    NAME("Name A-Z"),
    NEWEST_CATALOG("Newest costume (game)"),
    NEWEST_FOLDER("Newest mod added to folder")
}

private enum class ModKind(val icon: ImageVector, val color: Color, val label: String) {
    IDLE(Icons.Default.Person, IdleBlue, "Idle"),
    CUTSCENE(Icons.Default.Movie, CutsceneAmber, "Cutscene"),
    DATING(Icons.Default.Favorite, DatingPink, "Dating"),
    OTHER(Icons.Default.Category, OtherPurple, "Other")
}

/**
 * [flags] = effective idle/cutscene bits (bit 1 idle, bit 2 cutscene) of the costume on the community page.
 * [neverCut] = 4-star style costumes that never get a cutscene: they do not count as "missing a cutscene".
 * Dating art only matches DATING; NPCs (idle only) only show under ALL / the NPC chip.
 */
private fun ShowFilter.accepts(e: CatalogEntry, neverCut: Set<String>): Boolean {
    if (this == ShowFilter.ALL) return true
    val dating = e.id.startsWith("illust_dating", ignoreCase = true)
    if (this == ShowFilter.DATING) return dating
    if (dating || e.isNpc || e.unlisted) return false
    val idle = e.hasIdle
    val cut = e.hasCutscene
    return when (this) {
        ShowFilter.HAS_IDLE -> idle
        ShowFilter.HAS_CUT -> cut
        ShowFilter.BOTH -> idle && cut
        // exactly one of the two; "idle without cutscene" of a 4-star costume is normal, so it is left out
        ShowFilter.ONE -> (cut && !idle) || (idle && !cut && e.id !in neverCut)
        ShowFilter.NEITHER -> !idle && !cut
        else -> true
    }
}

/** Ids of costumes that have an idle but never a cutscene (4-star): idle-only rows of the built-in catalog. */
private fun neverCutIds(context: Context): Set<String> = try {
    val text = CharacterCatalog.bundledText(context) ?: ""
    val out = HashSet<String>()
    val chars = org.json.JSONObject(text).getJSONArray("characters")
    for (i in 0 until chars.length()) {
        val arr = chars.getJSONObject(i).getJSONArray("entries")
        for (j in 0 until arr.length()) {
            val e = arr.getJSONObject(j)
            val id = e.getString("id")
            if (e.optInt("flags", 0) == 1 && id.all { it.isDigit() }) out.add(id)
        }
    }
    out
} catch (_: Exception) {
    emptySet()
}

/** Game file id a catalog entry corresponds to ("char000101", "illust_dating7"), or null if unknown. */
private fun fileIdOf(e: CatalogEntry): String? = when {
    e.unlisted -> e.id
    e.id.isNotEmpty() && e.id.all { it.isDigit() } -> "char" + e.id
    e.id.startsWith("illust_dating", ignoreCase = true) ->
        e.id.lowercase().replace(Regex("_\\d+$"), "")
    else -> null
}

private fun kindOf(mod: ModInfo, fileId: String?): ModKind = when {
    fileId != null && fileId.startsWith("illust_dating") -> ModKind.DATING
    mod.type.equals("cutscene", ignoreCase = true) -> ModKind.CUTSCENE
    mod.type.equals("idle", ignoreCase = true) -> ModKind.IDLE
    else -> ModKind.OTHER
}

private fun isDating(fileId: String?) = fileId != null && fileId.startsWith("illust_dating")

/** Slots shown for a costume: dating art has one, normal costumes have idle + cutscene. */
private fun slotsFor(fileId: String?, noCut: Boolean = false): List<ModKind> =
    when {
        isDating(fileId) -> listOf(ModKind.DATING)
        noCut -> listOf(ModKind.IDLE)
        else -> listOf(ModKind.IDLE, ModKind.CUTSCENE)
    }

/** Mod uri string -> last-modified time of that mod in the user's folder (one query for the whole folder). */
private fun readModTimes(context: Context, dirUri: Uri?): Map<String, Long> {
    if (dirUri == null) return emptyMap()
    val out = HashMap<String, Long>()
    try {
        val treeDocId = DocumentsContract.getTreeDocumentId(dirUri)
        val children = DocumentsContract.buildChildDocumentsUriUsingTree(dirUri, treeDocId)
        val projection = arrayOf(
            DocumentsContract.Document.COLUMN_DOCUMENT_ID,
            DocumentsContract.Document.COLUMN_LAST_MODIFIED
        )
        context.contentResolver.query(children, projection, null, null, null)?.use { c ->
            while (c.moveToNext()) {
                val id = c.getString(0) ?: continue
                out[DocumentsContract.buildDocumentUriUsingTree(dirUri, id).toString()] = c.getLong(1)
            }
        }
    } catch (_: Exception) {
    }
    return out
}

/**
 * Built-in character catalog. Works like the Portraits view: costumes that have mods in the mod
 * folder can be ticked (they join the normal selection, so Repack / Merge Spine behave exactly as
 * in the list), and a long press opens the Spine preview of the mod. If a costume has more than
 * one mod, small icon buttons pop out above (or below) the card and each one previews its mod.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun CharacterCatalogScreen(
    viewModel: MainViewModel,
    mods: List<ModInfo>,
    selectedMods: Set<Uri>,
    query: String,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val catalogVersion by viewModel.catalogVersion.collectAsState()
    val entries by produceState(initialValue = emptyList<CatalogEntry>(), catalogVersion) {
        value = withContext(Dispatchers.IO) { CharacterCatalog.load(context.applicationContext) }
    }
    val fileIds by produceState<Map<String, String>?>(initialValue = null, mods) {
        value = viewModel.modFileIds()
    }
    val fileKinds by produceState<Map<String, String>?>(initialValue = null, mods) {
        value = viewModel.modFileKinds()
    }
    val scanning by viewModel.showShimmer.collectAsState()
    val folderUri by viewModel.modSourceDirectoryUri.collectAsState()

    var showName by rememberSaveable { mutableStateOf(ShowFilter.ALL.name) }
    var sortName by rememberSaveable { mutableStateOf(SortMode.NAME.name) }
    var listMode by rememberSaveable { mutableStateOf(false) }
    var onlyWithMods by rememberSaveable { mutableStateOf(false) }
    var onlyUnlisted by rememberSaveable { mutableStateOf(false) }
    var onlyNpc by rememberSaveable { mutableStateOf(false) }
    var folderNames by rememberSaveable { mutableStateOf(false) }
    var menuOpen by remember { mutableStateOf(false) }
    val neverCut = remember { neverCutIds(context.applicationContext) }

    val show = ShowFilter.valueOf(showName)
    val sort = SortMode.valueOf(sortName)

    // mod uri -> when it was added/changed in the folder (only read when that sort is active)
    val modTimes by produceState(emptyMap<String, Long>(), mods, folderUri, sort) {
        value = if (sort == SortMode.NEWEST_FOLDER) {
            withContext(Dispatchers.IO) { readModTimes(context.applicationContext, folderUri) }
        } else emptyMap()
    }

    // file id -> mods in the user's folder
    val modsByFileId = remember(mods, fileIds, fileKinds) {
        val ids = fileIds.orEmpty()
        val kinds = fileKinds.orEmpty()
        mods.filter { it.resolutionState == ResolutionState.KNOWN }
            .map { m ->
                val id = ids[m.uri.toString()]
                // a mod the app could not label idle/cutscene (type "misc") is classified by its file names
                val unlabeled = !m.type.equals("idle", true) && !m.type.equals("cutscene", true)
                if (id != null && id.startsWith("char") && unlabeled) {
                    kinds[m.uri.toString()]?.let { m.copy(type = it) } ?: m
                } else m
            }
            .groupBy { ids[it.uri.toString()] }
    }
    // mods the resolver marked INVALID ("Split Required") match no costume, so they get their own section
    val invalidMods = remember(mods) {
        mods.filter { it.resolutionState == ResolutionState.INVALID }.sortedBy { it.name.lowercase() }
    }
    // mods whose file id has no slot in catalog.json become extra "New / Unlisted" cards in the normal list
    val unlistedEntries = remember(entries, modsByFileId) {
        if (entries.isEmpty()) emptyList() else {
            val known = entries.mapNotNull { fileIdOf(it) }.toHashSet()
            modsByFileId.keys.filterNotNull().filter { it !in known }.sorted().map { id ->
                CatalogEntry(
                    id = id, character = id.uppercase(), costume = if (id.startsWith("npc", ignoreCase = true)) "NPC" else "New / Unlisted",
                    url = "", flags = 0, num = 0, unlisted = true
                )
            }
        }
    }
    val allEntries = remember(entries, unlistedEntries) { entries + unlistedEntries }
    // skeleton until the catalog, the folder scan and the mod -> costume matching are all ready
    val loading = scanning || entries.isEmpty() || fileIds == null || fileKinds == null
    fun modsFor(e: CatalogEntry): List<ModInfo> {
        val key = fileIdOf(e) ?: return emptyList()
        val order = compareBy<ModInfo>({ kindOf(it, key).ordinal }, { it.name.lowercase() })
        return modsByFileId[key].orEmpty().sortedWith(order)
    }

    val filtered = remember(allEntries, query, show, sort, onlyWithMods, onlyUnlisted, onlyNpc, modsByFileId, modTimes, neverCut) {
        val q = query.trim().lowercase()
        val list = allEntries.filter {
            (onlyNpc || show.accepts(it, neverCut)) &&
                (!onlyUnlisted || (it.unlisted && !it.isNpc)) &&
                (!onlyNpc || it.isNpc) &&
                (!onlyWithMods || modsFor(it).isNotEmpty()) &&
                (q.isEmpty() || (it.character + " " + it.id + " " + it.costume).lowercase().contains(q))
        }
        when (sort) {
            SortMode.NEWEST_CATALOG -> list.sortedByDescending { it.num }
            // costumes whose mod was added to the folder most recently first; costumes without a mod last
            SortMode.NEWEST_FOLDER -> {
                // compute the time once per costume, not on every comparison
                val latest = HashMap<String, Long>(list.size * 2)
                list.forEach { e ->
                    latest[e.id] = modsFor(e).maxOfOrNull { modTimes[it.uri.toString()] ?: 0L } ?: 0L
                }
                list.sortedWith(
                    compareByDescending<CatalogEntry> { latest[it.id] ?: 0L }.thenByDescending { it.num }
                )
            }
            SortMode.NAME -> list.sortedWith(compareBy<CatalogEntry, String>(String.CASE_INSENSITIVE_ORDER) { it.character })
        }
    }
    val ownedCount = filtered.count { modsFor(it).isNotEmpty() }

    // any filter / sort / search change starts the list from the top instead of keeping a stale scroll position
    val gridState = rememberLazyGridState()
    LaunchedEffect(show, sort, onlyWithMods, onlyUnlisted, onlyNpc, query) {
        gridState.scrollToItem(0)
    }

    Column(modifier = modifier) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            FilterChip(selected = !listMode, onClick = { listMode = false }, label = { Text(tr("Grid")) })
            FilterChip(selected = listMode, onClick = { listMode = true }, label = { Text(tr("List")) })
            Spacer(Modifier.weight(1f))
            IconButton(onClick = { I18n.pickerOpen = true }) {
                Icon(Icons.Default.Language, contentDescription = tr("Language"))
            }
            Box {
                IconButton(onClick = { menuOpen = true }) {
                    Icon(
                        Icons.Default.FilterList,
                        contentDescription = tr("Filter"),
                        tint = if (show != ShowFilter.ALL || sort != SortMode.NAME || onlyWithMods || onlyUnlisted || onlyNpc)
                            MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                    )
                }
                DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                    MenuLabel(tr("Show"))
                    ShowFilter.values().forEach { f ->
                        DropdownMenuItem(
                            text = { Text(tr(f.label)) },
                            trailingIcon = {
                                if (f == show) Icon(Icons.Default.Check, contentDescription = null)
                            },
                            onClick = { showName = f.name; menuOpen = false }
                        )
                    }
                    HorizontalDivider()
                    MenuLabel(tr("Sort"))
                    SortMode.values().forEach { s ->
                        DropdownMenuItem(
                            text = { Text(tr(s.label)) },
                            trailingIcon = {
                                if (s == sort) Icon(Icons.Default.Check, contentDescription = null)
                            },
                            onClick = { sortName = s.name; menuOpen = false }
                        )
                    }
                }
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 2.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            FilterChip(
                selected = onlyWithMods,
                onClick = { onlyWithMods = !onlyWithMods },
                label = { Text(tr("Only with mods")) }
            )
            Spacer(Modifier.width(8.dp))
            FilterChip(
                selected = onlyUnlisted,
                onClick = { onlyUnlisted = !onlyUnlisted },
                label = { Text(tr("Unlisted only")) }
            )
            Spacer(Modifier.width(8.dp))
            FilterChip(
                selected = onlyNpc,
                onClick = { onlyNpc = !onlyNpc },
                label = { Text(tr("NPC only")) }
            )
            Spacer(Modifier.width(8.dp))
            FilterChip(
                selected = folderNames,
                onClick = { folderNames = !folderNames },
                label = { Text(tr("Folder names")) }
            )
            if (!loading) {
                Spacer(Modifier.width(12.dp))
                Text(
                    text = trf("{count} items  -  with mods {ownedCount}", "count" to filtered.size, "ownedCount" to ownedCount),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        if (loading) {
            CatalogSkeleton(listMode)
        } else if (filtered.isEmpty()) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text(
                    text = tr("No results."),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        } else {
            val grouped = sort == SortMode.NAME
            val byCharacter = remember(filtered, grouped) {
                if (grouped) filtered.groupBy { it.character } else emptyMap()
            }
            val onToggle: (List<ModInfo>) -> Unit = { viewModel.toggleModsSelection(it) }
            val onPreview: (ModInfo) -> Unit = { viewModel.prepareAndShowPreview(context, it) }

            @Composable
            fun Item(e: CatalogEntry, showCharacter: Boolean) {
                val key = fileIdOf(e)
                val noCut = e.isNpc || e.id in neverCut
                val cellMods = modsFor(e)
                val selected = cellMods.isNotEmpty() && cellMods.all { it.uri in selectedMods }
                if (listMode) {
                    CatalogRow(e, key, cellMods, selected, folderNames, noCut, onToggle, onPreview)
                } else {
                    CatalogCard(e, key, cellMods, selected, showCharacter, folderNames, noCut, onToggle, onPreview)
                }
            }

            LazyVerticalGrid(
                state = gridState,
                columns = if (listMode) GridCells.Fixed(1) else GridCells.Adaptive(110.dp),
                modifier = Modifier.fillMaxSize(),
                // extra bottom space so the floating buttons never cover the last row
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 220.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (grouped) {
                    byCharacter.forEach { (name, list) ->
                        item(span = { GridItemSpan(maxLineSpan) }) {
                            val all = list.flatMap { modsFor(it) }.distinctBy { it.uri }
                            val picked = all.count { it.uri in selectedMods }
                            CharacterHeader(
                                name = name,
                                state = when {
                                    all.isEmpty() || picked == 0 -> ToggleableState.Off
                                    picked == all.size -> ToggleableState.On
                                    else -> ToggleableState.Indeterminate
                                },
                                enabled = all.isNotEmpty(),
                                onClick = { onToggle(all) }
                            )
                        }
                        items(list, key = { it.id }) { e -> Item(e, showCharacter = false) }
                    }
                } else {
                    items(filtered, key = { it.id }) { e -> Item(e, showCharacter = true) }
                }

                if (invalidMods.isNotEmpty()) {
                    item(span = { GridItemSpan(maxLineSpan) }) {
                        val picked = invalidMods.count { it.uri in selectedMods }
                        CharacterHeader(
                            name = trf("Invalid / Split Required ({count})", "count" to invalidMods.size),
                            state = when {
                                picked == 0 -> ToggleableState.Off
                                picked == invalidMods.size -> ToggleableState.On
                                else -> ToggleableState.Indeterminate
                            },
                            enabled = true,
                            onClick = { onToggle(invalidMods) }
                        )
                    }
                    items(invalidMods, key = { "invalid:" + it.uri }, span = { GridItemSpan(maxLineSpan) }) { m ->
                        InvalidModRow(m, m.uri in selectedMods) { onToggle(listOf(m)) }
                    }
                }
            }
        }
    }
}

/** One mod the resolver could not map to a single target ("Split Required"). Tap selects it, like in the List tab. */
@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun InvalidModRow(mod: ModInfo, selected: Boolean, onClick: () -> Unit) {
    val shape = RoundedCornerShape(14.dp)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(MaterialTheme.colorScheme.surfaceVariant)
            .then(if (selected) Modifier.border(2.dp, MaterialTheme.colorScheme.primary, shape) else Modifier)
            .combinedClickable(onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        androidx.compose.material3.Checkbox(checked = selected, onCheckedChange = { onClick() })
        Column(modifier = Modifier.weight(1f).padding(start = 4.dp)) {
            Text(
                text = mod.name,
                style = MaterialTheme.typography.bodyMedium,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = tr("Invalid Mod - Split Required"),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.error
            )
        }
    }
}

@Composable
private fun MenuLabel(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
    )
}

@Composable
private fun CharacterHeader(
    name: String,
    state: ToggleableState,
    enabled: Boolean,
    onClick: () -> Unit
) {
    Column(modifier = Modifier.fillMaxWidth().padding(top = 8.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            // select / deselect every mod of this character (all of its costumes)
            TriStateCheckbox(state = state, onClick = onClick, enabled = enabled)
            Text(
                text = name,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.padding(start = 2.dp)
            )
        }
        HorizontalDivider()
    }
}

/** Placeholder shown while the catalog / the mod folder is still being read. */
@Composable
private fun CatalogSkeleton(listMode: Boolean) {
    val block = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.1f)
    LazyVerticalGrid(
        columns = if (listMode) GridCells.Fixed(1) else GridCells.Adaptive(110.dp),
        modifier = Modifier.fillMaxSize(),
        userScrollEnabled = false,
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        repeat(3) {
            item(span = { GridItemSpan(maxLineSpan) }) {
                Box(
                    modifier = Modifier
                        .padding(top = 10.dp)
                        .fillMaxWidth(0.3f)
                        .height(18.dp)
                        .shimmer()
                        .background(block, RoundedCornerShape(6.dp))
                )
            }
            items(if (listMode) 2 else 6) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .then(
                            if (listMode) Modifier.height(68.dp)
                            else Modifier.aspectRatio(110f / 130f)
                        )
                        .shimmer()
                        .background(block, RoundedCornerShape(14.dp))
                )
            }
        }
    }
}

@Composable
private fun Portrait(url: String, modifier: Modifier = Modifier) {
    AsyncImage(
        model = ImageRequest.Builder(LocalContext.current).data(url.ifEmpty { null }).crossfade(true).build(),
        contentDescription = null,
        contentScale = ContentScale.Crop,
        alignment = Alignment.TopCenter,
        modifier = modifier.background(MaterialTheme.colorScheme.surfaceVariant)
    )
}

/** Places the pop-out buttons above the pressed card, centred on it (below it if there is no room above). */
private object AboveOrBelowAnchor : PopupPositionProvider {
    override fun calculatePosition(
        anchorBounds: IntRect,
        windowSize: IntSize,
        layoutDirection: LayoutDirection,
        popupContentSize: IntSize
    ): IntOffset {
        val x = (anchorBounds.center.x - popupContentSize.width / 2)
            .coerceIn(0, (windowSize.width - popupContentSize.width).coerceAtLeast(0))
        var y = anchorBounds.top - popupContentSize.height - 8
        if (y < 0) y = anchorBounds.bottom + 8
        y = y.coerceIn(0, (windowSize.height - popupContentSize.height).coerceAtLeast(0))
        return IntOffset(x, y)
    }
}

/**
 * Shared behaviour of a catalog cell: tap toggles the selection of all its mods, long press opens
 * the preview (directly when there is one mod, via pop-out icon buttons when there are several).
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun InteractiveCell(
    fileId: String?,
    cellMods: List<ModInfo>,
    selected: Boolean,
    onToggle: (List<ModInfo>) -> Unit,
    onPreview: (ModInfo) -> Unit,
    shape: RoundedCornerShape,
    checkAlignment: Alignment,
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit
) {
    val haptic = LocalHapticFeedback.current
    var popupOpen by remember { mutableStateOf(false) }
    val hasMods = cellMods.isNotEmpty()

    Box(
        modifier = modifier
            .clip(shape)
            .then(if (selected) Modifier.border(2.dp, MaterialTheme.colorScheme.primary, shape) else Modifier)
            .combinedClickable(
                enabled = hasMods,
                onClick = { onToggle(cellMods) },
                onLongClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    if (cellMods.size == 1) onPreview(cellMods.first()) else popupOpen = true
                }
            )
    ) {
        content()

        if (selected) {
            Icon(
                imageVector = Icons.Default.CheckCircle,
                contentDescription = tr("Selected"),
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier
                    .align(checkAlignment)
                    .padding(4.dp)
                    .size(20.dp)
                    .background(Color.White, CircleShape)
            )
        }

        if (popupOpen && cellMods.size > 1) {
            Popup(
                popupPositionProvider = AboveOrBelowAnchor,
                onDismissRequest = { popupOpen = false },
                properties = PopupProperties(focusable = true)
            ) {
                Surface(
                    shape = RoundedCornerShape(28.dp),
                    tonalElevation = 6.dp,
                    shadowElevation = 6.dp
                ) {
                    Row(
                        modifier = Modifier.padding(6.dp),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        cellMods.forEach { mod ->
                            val kind = kindOf(mod, fileId)
                            Box(
                                modifier = Modifier
                                    .size(44.dp)
                                    .clip(CircleShape)
                                    .background(kind.color)
                                    .combinedClickable(onClick = {
                                        popupOpen = false
                                        onPreview(mod)
                                    }),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = kind.icon,
                                    contentDescription = trf("Preview {kind}: {mod}", "kind" to tr(kind.label), "mod" to mod.name),
                                    tint = Color.White,
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CatalogCard(
    e: CatalogEntry,
    fileId: String?,
    cellMods: List<ModInfo>,
    selected: Boolean,
    showCharacter: Boolean,
    folderNames: Boolean,
    noCut: Boolean,
    onToggle: (List<ModInfo>) -> Unit,
    onPreview: (ModInfo) -> Unit
) {
    val label = cellLabel(e, cellMods, folderNames)
    InteractiveCell(
        fileId = fileId,
        cellMods = cellMods,
        selected = selected,
        onToggle = onToggle,
        onPreview = onPreview,
        shape = RoundedCornerShape(14.dp),
        checkAlignment = Alignment.TopEnd,
        modifier = Modifier.fillMaxWidth().aspectRatio(110f / 130f)
    ) {
        Portrait(e.url, Modifier.fillMaxSize().alpha(if (cellMods.isEmpty()) 0.55f else 1f))
        Row(
            modifier = Modifier.align(Alignment.TopStart).padding(6.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            // what the user has in the mod folder: colored count, or a grey cross when missing
            if (isDating(fileId)) {
                // dating art has no idle / cutscene: just a heart with a tick or a cross
                val has = cellMods.any { kindOf(it, fileId) == ModKind.DATING }
                DatingBadge(has)
            } else {
                slotsFor(fileId, noCut).forEach { kind ->
                    val n = cellMods.count { kindOf(it, fileId) == kind }
                    if (n > 0) CountBadge(kind.icon, n, kind.color) else MissingBadge(kind.icon)
                }
            }
            val other = cellMods.count { kindOf(it, fileId) == ModKind.OTHER }
            if (other > 0) CountBadge(ModKind.OTHER.icon, other, ModKind.OTHER.color)
        }
        Text(
            text = if (showCharacter) e.character + "\n" + label else label,
            color = Color.White,
            fontSize = 11.sp,
            lineHeight = 14.sp,
            textAlign = TextAlign.Center,
            maxLines = 3,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .background(Color(0x9E282828))
                .padding(horizontal = 4.dp, vertical = 5.dp)
        )
    }
}

@Composable
private fun CountBadge(icon: ImageVector, count: Int, color: Color) {
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(8.dp))
            .background(color)
            .padding(horizontal = 4.dp, vertical = 1.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, contentDescription = null, tint = Color.White, modifier = Modifier.size(11.dp))
        Spacer(Modifier.width(2.dp))
        Text(text = count.toString(), color = Color.White, fontSize = 10.sp, fontWeight = FontWeight.Bold)
    }
}

@Composable
private fun DatingBadge(has: Boolean) {
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(8.dp))
            .background(if (has) DatingPink else MissingGrey)
            .padding(horizontal = 5.dp, vertical = 3.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(ModKind.DATING.icon, contentDescription = null, tint = Color.White, modifier = Modifier.size(12.dp))
        Text(text = if (has) "✓" else "✗", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold)
    }
}

@Composable
private fun MissingBadge(icon: ImageVector) {
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(8.dp))
            .background(MissingGrey)
            .padding(horizontal = 5.dp, vertical = 3.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, contentDescription = null, tint = Color.White, modifier = Modifier.size(12.dp))
        Text(text = "✗", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold)
    }
}

/** Card caption: the costume name, or the mod folder name(s) when "Folder names" is on. */
private fun cellLabel(e: CatalogEntry, cellMods: List<ModInfo>, folderNames: Boolean): String =
    if (folderNames && cellMods.isNotEmpty()) cellMods.joinToString("\n") { it.name } else tr(e.costume)

@Composable
private fun CatalogRow(
    e: CatalogEntry,
    fileId: String?,
    cellMods: List<ModInfo>,
    selected: Boolean,
    folderNames: Boolean,
    noCut: Boolean,
    onToggle: (List<ModInfo>) -> Unit,
    onPreview: (ModInfo) -> Unit
) {
    InteractiveCell(
        fileId = fileId,
        cellMods = cellMods,
        selected = selected,
        onToggle = onToggle,
        onPreview = onPreview,
        shape = RoundedCornerShape(16.dp),
        checkAlignment = Alignment.TopStart,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Portrait(
                e.url,
                Modifier.size(52.dp).clip(RoundedCornerShape(8.dp)).alpha(if (cellMods.isEmpty()) 0.55f else 1f)
            )
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = cellLabel(e, cellMods, folderNames),
                    style = MaterialTheme.typography.titleSmall,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = e.character + " · " + e.displayId,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Spacer(Modifier.width(8.dp))
            Column(verticalArrangement = Arrangement.spacedBy(4.dp), horizontalAlignment = Alignment.End) {
                slotsFor(fileId, noCut).forEach { kind ->
                    StatusPill(kind, cellMods.count { kindOf(it, fileId) == kind })
                }
            }
        }
    }
}

@Composable
private fun StatusPill(kind: ModKind, count: Int) {
    val color = if (count > 0) kind.color else MissingGrey
    val times = if (count > 1) " ×$count" else ""
    val name = if (kind == ModKind.DATING) "♥" else tr(kind.label).uppercase()
    Text(
        text = name + times + if (count > 0) " ✓" else " ✗",
        color = color,
        fontSize = 11.sp,
        maxLines = 1,
        modifier = Modifier
            .border(BorderStroke(1.dp, color), RoundedCornerShape(14.dp))
            .padding(horizontal = 10.dp, vertical = 4.dp)
    )
}
