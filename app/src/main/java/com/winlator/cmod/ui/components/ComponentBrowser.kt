package com.winlator.cmod.ui.components

import com.winlator.cmod.ui.uiStr
import com.winlator.cmod.R
import com.winlator.cmod.ui.L10nDict
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.rememberCoroutineScope
import kotlinx.coroutines.launch
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.ChevronRight
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.DeveloperBoard
import androidx.compose.material.icons.outlined.Extension
import androidx.compose.material.icons.outlined.FileOpen
import androidx.compose.material.icons.outlined.Hub
import androidx.compose.material.icons.outlined.KeyboardArrowDown
import androidx.compose.material.icons.outlined.KeyboardArrowUp
import androidx.compose.material.icons.outlined.Layers
import androidx.compose.material.icons.outlined.Memory
import androidx.compose.material.icons.outlined.Menu
import androidx.compose.material.icons.outlined.WineBar
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.winlator.cmod.contents.DriverSource
import com.winlator.cmod.contents.DriverSources
import com.winlator.cmod.core.DriverNames
import com.winlator.cmod.core.GpuProfile
import com.winlator.cmod.core.GpuProfileManager
import com.winlator.cmod.core.LocalInstalls
import com.winlator.cmod.core.MaliCompat
import com.winlator.cmod.core.VersionGroups
import com.winlator.cmod.ui.glass.GlassButton
import com.winlator.cmod.ui.glass.GlassButtonStyle
import com.winlator.cmod.ui.glass.GlassCard
import com.winlator.cmod.ui.glass.GlassChip
import com.winlator.cmod.ui.glass.GlassHeaderSurface
import com.winlator.cmod.ui.glass.GlassIconPlate
import com.winlator.cmod.ui.glass.GlassPreferenceCard
import com.winlator.cmod.ui.glass.GlassPrefs
import com.winlator.cmod.ui.glass.GlassTokens
import com.winlator.cmod.ui.glass.contentFadeEdges
import com.winlator.cmod.ui.settings.AddDriverSourceDialog
import com.winlator.cmod.ui.settings.RemoveDriverSourceDialog

/** One installable or installed component as the browser shows it. */
data class BrowserItem(
    val id: String,
    /** Internal type: "AdrenoTools", "Wine", "Proton", "DXVK", "VKD3D", "FEXCore", "Box64", "WOWBox64". */
    val type: String,
    val name: String,
    /** Who publishes it (driver author / content source); null for installed-only items. */
    val author: String?,
    val installed: Boolean,
    val removable: Boolean = installed,
    val inUse: Boolean = false,
    /** LocalInstalls key ("type|name"): marks items the user installed from their own files. */
    val localKey: String? = null,
    /** Extra details line pieces, e.g. "Mali / Exynos only" for a wrapper. */
    val details: List<String> = emptyList()
)

/** A section of the browser: one or more internal types under a user-facing name. */
data class ComponentType(val key: String, val title: String, val icon: ImageVector, val types: Set<String>) {
    val isGpuDriver get() = key == GPU_DRIVER
    val isWrapper get() = key == WRAPPER
    /** Types with several publishers get the author selector. */
    val hasAuthors get() = isGpuDriver || isWrapper
    fun matches(item: BrowserItem) = item.type in types
}

const val GPU_DRIVER = "AdrenoTools"
const val WRAPPER = "Wrapper"

val ALL_COMPONENT_TYPES = listOf(
    ComponentType(GPU_DRIVER, "GPU driver", Icons.Outlined.DeveloperBoard, setOf(GPU_DRIVER)),
    ComponentType(WRAPPER, "Wrapper", Icons.Outlined.Hub, setOf(WRAPPER)),
    ComponentType("wine", "Wine & Proton", Icons.Outlined.WineBar, setOf("Wine", "Proton")),
    ComponentType("DXVK", "DXVK", Icons.Outlined.Layers, setOf("DXVK")),
    ComponentType("VKD3D", "VKD3D", Icons.Outlined.Layers, setOf("VKD3D")),
    ComponentType("FEXCore", "FEXCore", Icons.Outlined.Memory, setOf("FEXCore")),
    ComponentType("Box64", "Box64", Icons.Outlined.Memory, setOf("Box64")),
    ComponentType("WOWBox64", "WOWBox64", Icons.Outlined.Memory, setOf("WOWBox64")),
)

internal fun componentTypeIcon(key: String): ImageVector = ALL_COMPONENT_TYPES.first { it.key == key }.icon

/** User-facing name of an internal type ("AdrenoTools" -> "GPU driver"). */
fun componentTypeTitle(type: String): String = L10nDict.t(
    ALL_COMPONENT_TYPES.firstOrNull { type in it.types && it.types.size == 1 }?.title
        ?: if (type == GPU_DRIVER) "GPU driver" else type)

private const val AUTHOR_ALL = "All"
private const val AUTHOR_INSTALLED = "Installed"
private const val AUTHOR_MY_FILES = "My files"

/**
 * Download / manage screen for components.
 *
 * Without [initialType]: a vertical list of types first; tapping one opens it.
 * Inside a type: the title, a horizontal author selector under it, then the versions.
 * The menu button on the left switches to another type; with a single type it's hidden.
 */
@Composable
fun ComponentBrowser(
    items: List<BrowserItem>,
    loading: Boolean,
    onClose: () -> Unit,
    onInstall: (BrowserItem) -> Unit,
    onRemove: (BrowserItem) -> Unit,
    onLocalPackage: (ComponentType) -> Unit,
    modifier: Modifier = Modifier,
    title: String = "Components",
    subtitle: String = "Download and manage drivers and runtimes.",
    types: List<ComponentType> = ALL_COMPONENT_TYPES,
    initialType: String? = null,
    busyIds: Set<String> = emptySet(),
    busyLabel: String? = null,
    busyProgress: Int = -1,
    /** DownloadTracker key of an item: a bar with pause / cancel while it downloads. */
    downloadKey: (BrowserItem) -> String? = { null },
    typeHeader: @Composable (ComponentType) -> Unit = {}
) {
    val context = LocalContext.current
    val profile = GpuProfileManager.current(context)
    val sourcesRevision = DriverSources.revision.intValue
    val visible = remember(items, profile, sourcesRevision) {
        // Each driver author is for one GPU family: Turnip / Qualcomm for Adreno, PanVK for Mali.
        val sourceGpu = DriverSources.all(context).associate { it.name to it.gpu }
        when (profile) {
            GpuProfile.ADRENO ->
                items.filter { it.installed || it.type != GPU_DRIVER || (sourceGpu[it.author] != "mali" && sourceGpu[it.author] != "xclipse") }
            GpuProfile.MALI -> items.filter {
                it.inUse || it.type == WRAPPER ||
                    (it.type == GPU_DRIVER && sourceGpu[it.author] == "mali") ||
                    MaliCompat.fits(context, it.type, it.name)
            }
            GpuProfile.UNIVERSAL -> items
        }
    }
    var currentKey by rememberSaveable { mutableStateOf(initialType) }
    val current = types.firstOrNull { it.key == currentKey }
    val canGoToList = initialType == null && types.size > 1

    BackHandler(enabled = current != null && canGoToList) { currentKey = null }

    Column(modifier.fillMaxSize().then(if (GlassPrefs.enabled()) Modifier else Modifier.background(MaterialTheme.colorScheme.background))) {
        if (current == null) {
            TypeList(title, subtitle, types, visible, loading, onClose) { currentKey = it.key }
        } else {
            val drawerState = rememberDrawerState(DrawerValue.Closed)
            val scope = rememberCoroutineScope()
            BackHandler(enabled = drawerState.isOpen) { scope.launch { drawerState.close() } }
            ModalNavigationDrawer(
                drawerState = drawerState,
                gesturesEnabled = drawerState.isOpen,
                drawerContent = {
                    ModalDrawerSheet(drawerContainerColor = if (GlassPrefs.enabled()) GlassTokens.cardTint.copy(alpha = 0.97f) else MaterialTheme.colorScheme.background) {
                        LazyColumn(
                            contentPadding = PaddingValues(start = 14.dp, end = 14.dp, top = 16.dp, bottom = 24.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            item {
                                Text(L10nDict.t(title), style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(start = 4.dp, bottom = 4.dp))
                            }
                            items(types, key = { it.key }) { t ->
                                TypeCard(t, visible, loading, selected = t.key == current.key) {
                                    currentKey = t.key
                                    scope.launch { drawerState.close() }
                                }
                            }
                        }
                    }
                }
            ) {
            TypePage(
                onOpenMenu = { scope.launch { drawerState.open() } },
                type = current,
                types = types,
                items = visible.filter { current.matches(it) },
                loading = loading,
                busyIds = busyIds,
                busyLabel = busyLabel,
                busyProgress = busyProgress,
                downloadKey = downloadKey,
                onSwitchType = { currentKey = it.key },
                onClose = { if (canGoToList) currentKey = null else onClose() },
                onInstall = onInstall,
                onRemove = onRemove,
                onLocalPackage = { onLocalPackage(current) },
                header = {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        if (profile == GpuProfile.MALI) MaliNotice(
                            hidden = items.count { current.matches(it) } - visible.count { current.matches(it) },
                            gpuDriver = current.isGpuDriver
                        )
                        typeHeader(current)
                    }
                }
            )
            }
        }
    }
}

@Composable
private fun TypeList(
    title: String,
    subtitle: String,
    types: List<ComponentType>,
    items: List<BrowserItem>,
    loading: Boolean,
    onClose: () -> Unit,
    onOpen: (ComponentType) -> Unit
) {
    Column(Modifier.fillMaxSize()) {
        GlassHeaderSurface {
            Row(Modifier.fillMaxWidth().padding(start = 16.dp, end = 8.dp, top = 14.dp, bottom = 10.dp),
                verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(L10nDict.t(title), style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
                    Text(L10nDict.t(subtitle), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                IconButton(onClick = onClose) { Icon(Icons.Outlined.Close, uiStr(R.string.l_qm_close)) }
            }
        }
        LazyColumn(
            Modifier.weight(1f).fillMaxWidth(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            items(types, key = { it.key }) { type ->
                TypeCard(type, items, loading, selected = false) { onOpen(type) }
            }
        }
    }
}

/** A component type as a card: icon, title, "N installed · M available". Used by the list and the side drawer. */
@Composable
private fun TypeCard(type: ComponentType, items: List<BrowserItem>, loading: Boolean, selected: Boolean, onClick: () -> Unit) {
    val ofType = items.filter { type.matches(it) }
    val installed = ofType.count { it.installed }
    val available = ofType.count { !it.installed }
    val scheme = MaterialTheme.colorScheme
    GlassCard(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        strong = selected
    ) {
        Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
            GlassIconPlate(modifier = Modifier.size(42.dp), shape = RoundedCornerShape(10.dp)) {
                Icon(type.icon, null, tint = if (selected) scheme.primary else scheme.onSurface)
            }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(L10nDict.t(type.title), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                Text(
                    when {
                        loading && ofType.isEmpty() -> uiStr(R.string.l_qm_loading)
                        // A fully empty catalog means the download list failed to arrive.
                        !loading && items.isEmpty() -> uiStr(R.string.l_cb_could_not_load)
                        else -> uiStr(R.string.l_cb_1_s_installed_2_s_available, installed, available)
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = scheme.onSurfaceVariant
                )
            }
            if (selected) Icon(Icons.Outlined.Check, null, tint = scheme.primary)
            else Icon(Icons.Outlined.ChevronRight, null, tint = scheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun TypePage(
    onOpenMenu: () -> Unit,
    type: ComponentType,
    types: List<ComponentType>,
    items: List<BrowserItem>,
    loading: Boolean,
    busyIds: Set<String>,
    busyLabel: String?,
    busyProgress: Int,
    downloadKey: (BrowserItem) -> String?,
    onSwitchType: (ComponentType) -> Unit,
    onClose: () -> Unit,
    onInstall: (BrowserItem) -> Unit,
    onRemove: (BrowserItem) -> Unit,
    onLocalPackage: () -> Unit,
    header: @Composable () -> Unit
) {
    val context = LocalContext.current
    // The browser always runs in a full-screen dialog: no navigation rail is drawn here.
    val railInset = 0.dp
    val sourcesRev = DriverSources.revision.intValue
    var author by rememberSaveable(type.key) { mutableStateOf(AUTHOR_ALL) }
    var adding by remember { mutableStateOf(false) }
    var removing by remember { mutableStateOf<DriverSource?>(null) }

    val localRev = LocalInstalls.revision.intValue
    val myFiles = remember(items, localRev) {
        items.filter { it.installed && LocalInstalls.contains(context, it.localKey) }.map { it.id }.toSet()
    }

    // Selector: GPU drivers have many authors -> All, Installed, authors, My files, + Add.
    // Other types have one source -> no selector, unless there are own files: All, My files.
    val customSources = remember(sourcesRev) { DriverSources.custom(context) }
    val authors = remember(items, type.key, sourcesRev, myFiles) {
        // Other types get the selector too as soon as their versions come from 2+ sources.
        val sourceCount = items.filter { !it.installed }.mapNotNull { it.author }.distinct().size
        if (type.hasAuthors || sourceCount > 1) {
            val names = linkedSetOf<String>()
            if (type.isGpuDriver) DriverSources.sortForGpu(context, DriverSources.forProfile(context)).forEach { names += it.name }
            items.filter { !it.installed }.mapNotNullTo(names) { it.author }
            buildList {
                add(AUTHOR_ALL)
                if (items.any { it.installed }) add(AUTHOR_INSTALLED)
                addAll(names)
                if (myFiles.isNotEmpty()) add(AUTHOR_MY_FILES)
            }
        } else if (myFiles.isNotEmpty()) {
            listOf(AUTHOR_ALL, AUTHOR_MY_FILES)
        } else {
            emptyList()
        }
    }
    // A removed author or a list that changed falls back to "All" (no state write during composition).
    val selectedAuthor = if (author in authors) author else AUTHOR_ALL
    // The list in its own order; installed entries stay in their place (with Delete).
    val shown = when (selectedAuthor) {
        AUTHOR_ALL -> items
        AUTHOR_INSTALLED -> items.filter { it.installed }
        AUTHOR_MY_FILES -> items.filter { it.id in myFiles }
        else -> items.filter { it.author == selectedAuthor }
    }
    // In All and in an author's tab, what's installed is also repeated in a group on top.
    val installedTop = if (selectedAuthor == AUTHOR_ALL || selectedAuthor !in setOf(AUTHOR_INSTALLED, AUTHOR_MY_FILES))
        shown.filter { it.installed } else emptyList()
    val splitList = installedTop.isNotEmpty() && shown.any { !it.installed }
    // Inside one author the author line would only repeat the selection.
    val showAuthorLine = selectedAuthor == AUTHOR_ALL || selectedAuthor == AUTHOR_INSTALLED

    // Runtimes and translators: one row per family (newest), other versions behind an arrow
    // (FEX: one row per version, its PPA / unix variants behind the arrow).
    // GPU drivers: one row per build of an author ("Turnip v27.0.0 R2"), its variants
    // (OneUI fix, Adreno 710–720, Test…) behind the arrow. Wrappers stay a plain list.
    var openGroups by remember(type.key) { mutableStateOf(setOf<String>()) }
    val blocks = remember(shown, type.key) {
        when {
            type.isWrapper -> shown.map { it.id to listOf(it) }
            type.isGpuDriver -> shown
                .groupBy { "${it.author.orEmpty()}|" + DriverNames.parse(it.name).title.lowercase() }
                .map { (key, members) -> key to members.sortedBy { DriverNames.parse(it.name).tags.size } }
            else -> VersionGroups.arrange(shown, { it.type }, { it.name }, { it.installed })
        }
    }

    val card: @Composable (BrowserItem, GroupToggle?) -> Unit = { item, group ->
        ItemCard(
            group = group,
            item = item,
            gpuDriver = type.isGpuDriver,
            fromFile = item.id in myFiles,
            showAuthor = showAuthorLine,
            busy = item.id in busyIds,
            locked = busyIds.isNotEmpty() && item.id !in busyIds,
            busyLabel = busyLabel,
            busyProgress = busyProgress,
            downloadKey = downloadKey(item),
            onInstall = onInstall,
            onRemove = {
                it.localKey?.let { key -> LocalInstalls.forget(context, key) }
                onRemove(it)
            }
        )
    }

    Column(Modifier.fillMaxSize()) {
        // Top bar and author selector share the same fade as the main Settings header.
        GlassHeaderSurface {
            Column {
                Row(Modifier.fillMaxWidth().padding(start = 4.dp, end = 4.dp, top = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                    if (types.size > 1) {
                        IconButton(onClick = onOpenMenu) { Icon(Icons.Outlined.Menu, uiStr(R.string.l_cb_component_types)) }
                    } else {
                        Spacer(Modifier.width(12.dp))
                    }
                    Text(
                        L10nDict.t(type.title),
                        modifier = Modifier.weight(1f).padding(start = 4.dp),
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1
                    )
                    IconButton(onClick = onClose) { Icon(Icons.Outlined.Close, uiStr(R.string.l_qm_close)) }
                }

                // Author selector, scrolls sideways.
                if (authors.isNotEmpty()) LazyRow(
                    modifier = Modifier.fillMaxWidth().contentFadeEdges(end = 18.dp),
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp + railInset, top = 8.dp, bottom = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(authors, key = { it }) { name ->
                        val custom = customSources.firstOrNull { it.name == name }
                        AuthorChip(
                            label = name,
                            selected = name == selectedAuthor,
                            onClick = { author = name },
                            onLongClick = custom?.let { { removing = it } }
                        )
                    }
                    if (type.isGpuDriver) {
                        item(key = "+add") {
                            AuthorChip(label = "Add", icon = Icons.Outlined.Add, selected = false, onClick = { adding = true })
                        }
                    }
                }
            }
        }

        LazyColumn(
            modifier = Modifier.weight(1f).fillMaxWidth().contentFadeEdges(top = 10.dp, bottom = 14.dp),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp + railInset, top = 4.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            item(key = "local") {
                GlassButton(onClick = onLocalPackage, modifier = Modifier.fillMaxWidth(), style = GlassButtonStyle.Neutral) {
                    Icon(Icons.Outlined.FileOpen, null)
                    Spacer(Modifier.width(8.dp))
                    Text(
                        when {
                            type.isGpuDriver -> uiStr(R.string.l_cb_install_driver_from_file_zip)
                            type.isWrapper -> uiStr(R.string.l_cb_install_wrapper_from_file_tzst)
                            else -> uiStr(R.string.l_wrp_install_from_file)
                        }
                    )
                }
            }
            item(key = "header") { header() }
            when {
                shown.isNotEmpty() -> {
                    if (splitList) {
                        item(key = "h-installed") { SectionLabel("Installed") }
                        items(installedTop, key = { "top:" + it.id }) { item -> card(item, null) }
                        item(key = "h-all") { SectionLabel(if (selectedAuthor == AUTHOR_ALL) "All" else selectedAuthor) }
                    }
                    blocks.forEach { (family, members) ->
                        val head = members.first()
                        val rest = members.drop(1)
                        val isOpen = family in openGroups
                        item(key = head.id) {
                            card(head, if (rest.isEmpty()) null else GroupToggle(
                                more = rest.size,
                                installed = rest.count { it.installed },
                                expanded = isOpen,
                                onToggle = { openGroups = if (isOpen) openGroups - family else openGroups + family }
                            ))
                        }
                        if (isOpen) items(rest, key = { it.id }) { item ->
                            Box(Modifier.padding(start = 18.dp)) { card(item, null) }
                        }
                    }
                }
                else -> Unit
            }
            when {
                shown.isNotEmpty() -> Unit
                loading -> item(key = "loading") { Hint(uiStr(R.string.l_cb_loading_the_list)) }
                selectedAuthor == AUTHOR_ALL || selectedAuthor == AUTHOR_INSTALLED || selectedAuthor == AUTHOR_MY_FILES ->
                    item(key = "empty") { Hint(uiStr(R.string.l_cb_nothing_here_yet)) }
                else -> item(key = "empty") {
                    Hint(uiStr(R.string.l_cb_no_saved_list_from_1_s, selectedAuthor))
                }
            }
        }
    }

    if (adding) AddDriverSourceDialog(onDismiss = { adding = false }, onAdded = { author = it })
    removing?.let { RemoveDriverSourceDialog(it, onDismiss = { removing = null }) }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun AuthorChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    onLongClick: (() -> Unit)? = null,
    icon: ImageVector? = null
) {
    val scheme = MaterialTheme.colorScheme
    GlassChip(
        label = L10nDict.t(label),
        selected = selected,
        onClick = onClick,
        onLongClick = onLongClick,
        leadingIcon = icon?.let { { Icon(it, null, Modifier.size(18.dp)) } }
    )
}

/** Arrow on a family row: how many other versions it hides and whether they're shown. */
private class GroupToggle(val more: Int, val installed: Int, val expanded: Boolean, val onToggle: () -> Unit)

@Composable
private fun ItemCard(
    group: GroupToggle?,
    item: BrowserItem,
    gpuDriver: Boolean,
    fromFile: Boolean,
    showAuthor: Boolean,
    busy: Boolean,
    locked: Boolean,
    busyLabel: String?,
    busyProgress: Int,
    downloadKey: String?,
    onInstall: (BrowserItem) -> Unit,
    onRemove: (BrowserItem) -> Unit
) {
    val tracked = busy && downloadKey != null && com.winlator.cmod.core.DownloadTracker.states[downloadKey] != null
    GlassPreferenceCard(shape = RoundedCornerShape(14.dp)) {
        Column(Modifier.padding(12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Outlined.Extension, null, modifier = Modifier.size(24.dp))
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    // GPU drivers: clean title + what the build is for ("OneUI fix · Adreno 710–720").
                    val parsed = remember(item.name, gpuDriver) { if (gpuDriver) DriverNames.parse(item.name) else null }
                    Text(
                        parsed?.title ?: VersionGroups.title(item.name, item.type),
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 2,
                        softWrap = true,
                        overflow = TextOverflow.Ellipsis
                    )
                    val details = buildList {
                        parsed?.tags?.let { addAll(it) }
                        if (parsed == null) VersionGroups.note(item.name)?.let { add(it) }
                        addAll(item.details)
                        if (fromFile) add(uiStr(R.string.l_cb_from_your_files))
                        if (item.installed && isEmpty()) add(uiStr(R.string.l_wc_installed))
                        if (showAuthor && !item.installed) item.author?.let { add(it) }
                    }.joinToString(" · ")
                    val status = when {
                        tracked -> details
                        busy && busyProgress >= 0 -> "${busyLabel ?: uiStr(R.string.l_ob_installing)} • $busyProgress%"
                        busy -> busyLabel ?: uiStr(R.string.l_ob_working)
                        else -> details
                    }
                    if (status.isNotEmpty()) {
                        Text(status, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    if (item.inUse) {
                        Spacer(Modifier.height(6.dp))
                        GlassChip(
                            label = uiStr(R.string.l_ob_in_use),
                            selected = true,
                            onClick = {},
                            enabled = false
                        )
                    }
                    if (group != null) {
                        Text(
                            VersionGroups.moreLabel(group.more) + if (group.installed > 0) uiStr(R.string.l_cb_1_s_installed, group.installed) else "",
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
                when {
                    tracked -> {}
                    busy -> CircularProgressIndicator(Modifier.size(24.dp), strokeWidth = 3.dp)
                    item.inUse -> GlassButton(
                        onClick = {},
                        enabled = false,
                        style = GlassButtonStyle.Danger
                    ) {
                        Icon(Icons.Outlined.DeleteOutline, contentDescription = null)
                        Spacer(Modifier.width(5.dp))
                        Text(uiStr(R.string.l_set_delete))
                    }
                    item.installed && item.removable -> GlassButton(
                        onClick = { onRemove(item) },
                        enabled = !locked,
                        style = GlassButtonStyle.Danger
                    ) {
                        Icon(Icons.Outlined.DeleteOutline, contentDescription = null)
                        Spacer(Modifier.width(5.dp))
                        Text(uiStr(R.string.l_set_delete))
                    }
                    !item.installed -> GlassButton(onClick = { onInstall(item) }, enabled = !locked, style = GlassButtonStyle.Neutral) { Text(uiStr(R.string.l_lbl_download)) }
                    else -> Icon(Icons.Outlined.Check, null)
                }
                if (group != null) {
                    IconButton(onClick = group.onToggle) {
                        Icon(
                            if (group.expanded) Icons.Outlined.KeyboardArrowUp else Icons.Outlined.KeyboardArrowDown,
                            contentDescription = if (group.expanded) uiStr(R.string.l_cb_hide_versions) else uiStr(R.string.l_cb_show_versions),
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }
            if (tracked) {
                Spacer(Modifier.height(6.dp))
                DownloadProgress(downloadKey)
            } else if (busy) {
                Spacer(Modifier.height(9.dp))
                if (busyProgress >= 0) {
                    LinearProgressIndicator(progress = { busyProgress.coerceIn(0, 100) / 100f }, modifier = Modifier.fillMaxWidth())
                } else {
                    LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                }
            }
        }
    }
}

@Composable
private fun SectionLabel(text: String) {
    Text(
        L10nDict.t(text).uppercase(),
        modifier = Modifier.padding(start = 4.dp, top = 6.dp),
        style = MaterialTheme.typography.labelLarge,
        fontWeight = FontWeight.SemiBold,
        color = MaterialTheme.colorScheme.onSurfaceVariant
    )
}

@Composable
private fun Hint(text: String) {
    Text(
        text,
        modifier = Modifier.fillMaxWidth().padding(vertical = 18.dp, horizontal = 8.dp),
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant
    )
}

@Composable
private fun MaliNotice(hidden: Int, gpuDriver: Boolean) {
    if (hidden == 0) return
    val scheme = MaterialTheme.colorScheme
    GlassPreferenceCard(shape = RoundedCornerShape(12.dp)) {
        Text(
            uiStr(if (gpuDriver) R.string.l_cb_1_s_turnip_adreno_drivers_hidden else R.string.l_cb_1_s_adreno_only_versions_hidden, hidden),
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
            style = MaterialTheme.typography.bodySmall,
            color = scheme.onSurfaceVariant
        )
    }
}
