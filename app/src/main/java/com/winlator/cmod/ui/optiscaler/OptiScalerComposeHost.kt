package com.winlator.cmod.ui.optiscaler

import android.content.Context
import android.content.res.Configuration
import android.graphics.Color
import android.widget.Toast
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.ViewCompositionStrategy
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.winlator.cmod.MainActivity
import com.winlator.cmod.OptiScalerVersions
import com.winlator.cmod.R
import com.winlator.cmod.core.DownloadTracker
import com.winlator.cmod.ui.LandscapeMainNavigation
import com.winlator.cmod.ui.bottomNavigationContentInset
import com.winlator.cmod.ui.components.DownloadProgress
import com.winlator.cmod.ui.glass.GlassButton
import com.winlator.cmod.ui.glass.GlassCard
import com.winlator.cmod.ui.glass.GlassChip
import com.winlator.cmod.ui.glass.GlassHeaderScrim
import com.winlator.cmod.ui.glass.GlassIconPlate
import com.winlator.cmod.ui.glass.GlassPrefs
import com.winlator.cmod.ui.glass.GlassScreen
import com.winlator.cmod.ui.landscapeRailInset
import com.winlator.cmod.ui.theme.WinZTheme
import com.winlator.cmod.ui.uiStr
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private const val FILTER_ALL = "all"
private const val FILTER_INSTALLED = "installed"
private const val FILTER_STABLE = "stable"
private const val FILTER_PRERELEASE = "prerelease"

class OptiScalerComposeHost(
    private val context: Context,
    private val onOpenRelease: Runnable,
    private val onPickArchive: Runnable
) {
    private val packageName = mutableStateOf<String?>(null)
    private val externalRefresh = mutableStateOf(0)

    fun createView(): ComposeView = ComposeView(context).apply {
        setBackgroundColor(Color.TRANSPARENT)
        setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnViewTreeLifecycleDestroyed)
        setContent {
            WinZTheme {
                GlassScreen {
                    OptiScalerScreen(
                        packageName = packageName.value,
                        refreshTick = externalRefresh.value,
                        onOpenRelease = { onOpenRelease.run() },
                        onPickArchive = { onPickArchive.run() }
                    )
                    val configuration = LocalConfiguration.current
                    if (GlassPrefs.enabled() && configuration.screenWidthDp <= configuration.screenHeightDp) {
                        GlassHeaderScrim(Modifier.align(Alignment.TopCenter))
                    }
                }
            }
        }
    }

    fun submitPackage(name: String?) {
        packageName.value = name
    }

    /** Re-reads the installed / active versions, e.g. after a file was imported. */
    fun refresh() {
        externalRefresh.value++
    }

    @Composable
    private fun OptiScalerScreen(
        packageName: String?,
        refreshTick: Int,
        onOpenRelease: () -> Unit,
        onPickArchive: () -> Unit
    ) {
        val context = LocalContext.current
        val configuration = LocalConfiguration.current
        val landscape = configuration.screenWidthDp > configuration.screenHeightDp
        val activity = context as? MainActivity
        val glass = GlassPrefs.enabled()
        val scope = rememberCoroutineScope()

        var versions by remember { mutableStateOf<List<OptiScalerVersions.Version>>(emptyList()) }
        var installed by remember { mutableStateOf<Set<String>>(emptySet()) }
        var active by remember { mutableStateOf<String?>(OptiScalerVersions.activeTag(context)) }
        var loading by remember { mutableStateOf(true) }
        var error by remember { mutableStateOf<String?>(null) }
        var filter by rememberSaveable { mutableStateOf(FILTER_ALL) }
        var expanded by rememberSaveable { mutableStateOf<String?>(null) }
        var reload by remember { mutableStateOf(0) }

        DisposableEffect(activity, landscape) {
            if (landscape) {
                activity?.setBottomNavigationVisible(false)
                activity?.setMainToolbarVisible(false)
            }
            onDispose {
                if (landscape && activity?.resources?.configuration?.orientation != Configuration.ORIENTATION_LANDSCAPE) {
                    activity?.setBottomNavigationVisible(true)
                    activity?.setMainToolbarVisible(true)
                }
            }
        }

        LaunchedEffect(reload, refreshTick) {
            loading = true
            val cached = withContext(Dispatchers.IO) { OptiScalerVersions.cached(context) }
            val firstInstalled = withContext(Dispatchers.IO) { OptiScalerVersions.installedTags(context) }
            if (cached.isNotEmpty()) versions = mergeVersions(cached, firstInstalled)
            val result = withContext(Dispatchers.IO) {
                runCatching { OptiScalerVersions.versions(context, force = reload > 0) }
            }
            result.onSuccess { remote ->
                val nowInstalled = withContext(Dispatchers.IO) { OptiScalerVersions.installedTags(context) }
                versions = mergeVersions(remote, nowInstalled)
                installed = nowInstalled
                error = null
            }.onFailure { throwable ->
                if (versions.isEmpty()) error = throwable.message ?: "NETWORK"
            }
            installed = withContext(Dispatchers.IO) { OptiScalerVersions.installedTags(context) }
            active = OptiScalerVersions.activeTag(context)
            loading = false
        }

        fun download(version: OptiScalerVersions.Version) {
            scope.launch {
                try {
                    withContext(Dispatchers.IO) { OptiScalerVersions.install(context, version) }
                    Toast.makeText(
                        context,
                        context.getString(R.string.l_os_version_active, version.tag),
                        Toast.LENGTH_SHORT
                    ).show()
                } catch (e: Exception) {
                    val message = when (e.message) {
                        "NO_7Z", "BAD_ARCHIVE" -> context.getString(R.string.l_os_bad_archive)
                        "DOWNLOAD_FAILED" -> context.getString(R.string.l_os_install_failed, e.message ?: "")
                        else -> context.getString(R.string.l_os_install_failed, e.message ?: "")
                    }
                    Toast.makeText(context, message, Toast.LENGTH_LONG).show()
                } finally {
                    active = OptiScalerVersions.activeTag(context)
                    installed = withContext(Dispatchers.IO) { OptiScalerVersions.installedTags(context) }
                }
            }
        }

        val visible = remember(versions, filter, installed) {
            when (filter) {
                FILTER_INSTALLED -> versions.filter { it.tag in installed }
                FILTER_STABLE -> versions.filter { !it.prerelease }
                FILTER_PRERELEASE -> versions.filter { it.prerelease }
                else -> versions
            }
        }

        Column(Modifier.fillMaxSize()) {
            if (landscape) {
                LandscapeMainNavigation(activity, R.id.main_menu_optiscaler, uiStr(R.string.l_os_title))
            }
            LazyColumn(
                modifier = Modifier.fillMaxWidth().weight(1f),
                contentPadding = PaddingValues(
                    start = 16.dp,
                    end = 16.dp + landscapeRailInset(),
                    top = when {
                        landscape -> 0.dp
                        glass -> 70.dp
                        else -> 10.dp
                    },
                    bottom = 104.dp + bottomNavigationContentInset()
                ),
                verticalArrangement = Arrangement.spacedBy(7.dp)
            ) {
                item("versions-title") {
                    SectionTitle(uiStr(R.string.l_os_title), topPadding = if (landscape) 4.dp else 10.dp)
                }
                item("status") {
                    StatusCard(
                        activeTag = active,
                        legacyPackage = packageName,
                        onOpenRelease = onOpenRelease,
                        onPickArchive = onPickArchive
                    )
                }
                item("filters") {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        item { FilterChip(uiStr(R.string.l_os_filter_all), filter == FILTER_ALL) { filter = FILTER_ALL } }
                        item { FilterChip(uiStr(R.string.l_os_filter_installed), filter == FILTER_INSTALLED) { filter = FILTER_INSTALLED } }
                        item { FilterChip(uiStr(R.string.l_os_filter_stable), filter == FILTER_STABLE) { filter = FILTER_STABLE } }
                        item { FilterChip(uiStr(R.string.l_os_filter_prerelease), filter == FILTER_PRERELEASE) { filter = FILTER_PRERELEASE } }
                    }
                }

                when {
                    loading && versions.isEmpty() -> item("loading") {
                        Row(
                            Modifier.fillMaxWidth().padding(vertical = 24.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center
                        ) {
                            CircularProgressIndicator(Modifier.size(22.dp), strokeWidth = 2.dp)
                            Spacer(Modifier.width(12.dp))
                            Text(
                                uiStr(R.string.l_os_loading_versions),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    error != null && versions.isEmpty() -> item("error") {
                        GlassCard(shape = RoundedCornerShape(14.dp)) {
                            Column(Modifier.fillMaxWidth().padding(16.dp)) {
                                Text(
                                    uiStr(R.string.l_os_versions_error),
                                    style = MaterialTheme.typography.bodyMedium
                                )
                                TextButton(onClick = { reload++ }) { Text(uiStr(R.string.l_os_retry)) }
                            }
                        }
                    }

                    visible.isEmpty() -> item("empty") {
                        Text(
                            uiStr(R.string.l_os_no_versions),
                            modifier = Modifier.fillMaxWidth().padding(vertical = 20.dp, horizontal = 4.dp),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    else -> items(visible, key = { it.tag }) { version ->
                        VersionCard(
                            version = version,
                            installed = version.tag in installed,
                            active = active == version.tag,
                            expanded = expanded == version.tag,
                            onToggleExpand = { expanded = if (expanded == version.tag) null else version.tag },
                            onDownload = { download(version) },
                            onUse = {
                                OptiScalerVersions.setActive(context, version.tag)
                                active = version.tag
                            },
                            onRemove = {
                                scope.launch {
                                    withContext(Dispatchers.IO) { OptiScalerVersions.remove(context, version.tag) }
                                    active = OptiScalerVersions.activeTag(context)
                                    installed = withContext(Dispatchers.IO) { OptiScalerVersions.installedTags(context) }
                                }
                            }
                        )
                    }
                }

                item("howto-title") {
                    SectionTitle(uiStr(R.string.l_os_howto_title), topPadding = 8.dp)
                }
                item("howto") {
                    GlassCard(shape = RoundedCornerShape(16.dp)) {
                        Column(Modifier.fillMaxWidth().padding(16.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    painterResource(R.drawable.icon_info),
                                    contentDescription = null,
                                    modifier = Modifier.size(20.dp)
                                )
                                Text(
                                    uiStr(R.string.l_os_howto_title),
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(start = 10.dp)
                                )
                            }
                            Text(
                                uiStr(R.string.l_os_howto),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                lineHeight = 20.sp,
                                modifier = Modifier.padding(top = 12.dp)
                            )
                        }
                    }
                }
            }
        }
    }

    @Composable
    private fun StatusCard(
        activeTag: String?,
        legacyPackage: String?,
        onOpenRelease: () -> Unit,
        onPickArchive: () -> Unit
    ) {
        GlassCard(shape = RoundedCornerShape(16.dp)) {
            Column(Modifier.fillMaxWidth().padding(16.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    GlassIconPlate(Modifier.size(42.dp)) {
                        Icon(
                            painterResource(R.drawable.ic_optiscaler),
                            contentDescription = null,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                    Spacer(Modifier.width(13.dp))
                    Column(Modifier.weight(1f)) {
                        Text(
                            uiStr(R.string.l_os_title),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            when {
                                activeTag != null -> uiStr(R.string.l_os_active_version, activeTag)
                                !legacyPackage.isNullOrEmpty() -> uiStr(R.string.l_os_package, legacyPackage)
                                else -> uiStr(R.string.l_os_no_active_version)
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(top = 3.dp)
                        )
                    }
                    if (activeTag != null) {
                        Icon(
                            Icons.Outlined.Check,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }
                GlassButton(
                    onClick = onPickArchive,
                    modifier = Modifier.fillMaxWidth().padding(top = 14.dp),
                    style = com.winlator.cmod.ui.glass.GlassButtonStyle.Neutral
                ) {
                    Icon(
                        painterResource(R.drawable.ic_folder_open),
                        contentDescription = null,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(Modifier.width(10.dp))
                    Text(uiStr(R.string.l_os_pick_file))
                }
                TextButton(onClick = onOpenRelease, modifier = Modifier.fillMaxWidth()) {
                    Text(uiStr(R.string.l_os_open_release))
                }
            }
        }
    }

    @Composable
    private fun FilterChip(label: String, selected: Boolean, onClick: () -> Unit) {
        GlassChip(label = label, selected = selected, onClick = onClick)
    }

    @Composable
    private fun VersionCard(
        version: OptiScalerVersions.Version,
        installed: Boolean,
        active: Boolean,
        expanded: Boolean,
        onToggleExpand: () -> Unit,
        onDownload: () -> Unit,
        onUse: () -> Unit,
        onRemove: () -> Unit
    ) {
        val key = OptiScalerVersions.downloadKey(version.tag)
        val tracked = DownloadTracker.states[key] != null
        GlassCard(shape = RoundedCornerShape(14.dp)) {
            Column(Modifier.fillMaxWidth().padding(14.dp)) {
                Row(verticalAlignment = Alignment.Top) {
                    Column(Modifier.weight(1f)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                version.tag,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f, fill = false)
                            )
                            if (version.prerelease) {
                                Spacer(Modifier.width(6.dp))
                                LabelChip(uiStr(R.string.l_os_prerelease_short), primary = false)
                            }
                            if (active) {
                                Spacer(Modifier.width(6.dp))
                                LabelChip(uiStr(R.string.l_ob_in_use), primary = true)
                            }
                        }
                        val meta = metaLine(version, installed)
                        if (meta.isNotEmpty()) {
                            Text(
                                meta,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(top = 3.dp)
                            )
                        }
                    }
                    Spacer(Modifier.width(8.dp))
                    when {
                        tracked -> CircularProgressIndicator(Modifier.size(24.dp), strokeWidth = 3.dp)
                        active -> {}
                        installed -> GlassButton(
                            onClick = onUse,
                            style = com.winlator.cmod.ui.glass.GlassButtonStyle.Neutral
                        ) { Text(uiStr(R.string.l_os_use_version)) }
                        version.assetUrl.isNotEmpty() -> GlassButton(onClick = onDownload) {
                            Icon(Icons.Outlined.Download, null, Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(uiStr(R.string.l_os_download_version))
                        }
                        else -> {}
                    }
                    if (installed && !tracked) {
                        IconButton(onClick = onRemove) {
                            Icon(
                                Icons.Outlined.DeleteOutline,
                                uiStr(R.string.l_os_delete_version),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                if (tracked) {
                    Spacer(Modifier.height(8.dp))
                    DownloadProgress(key)
                }

                if (version.body.isNotBlank()) {
                    val needsToggle = version.body.length > 180 || version.body.count { it == '\n' } > 3
                    Text(
                        version.body,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = if (expanded) 15 else 3,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(top = 8.dp)
                    )
                    if (needsToggle) {
                        TextButton(
                            onClick = onToggleExpand,
                            contentPadding = PaddingValues(horizontal = 0.dp, vertical = 2.dp)
                        ) {
                            Text(
                                uiStr(if (expanded) R.string.l_os_hide_details else R.string.l_os_show_details),
                                style = MaterialTheme.typography.labelMedium
                            )
                        }
                    }
                }
            }
        }
    }

    @Composable
    private fun LabelChip(text: String, primary: Boolean) {
        GlassChip(
            label = text,
            selected = primary,
            onClick = {},
            enabled = false
        )
    }

    @Composable
    private fun SectionTitle(text: String, topPadding: Dp) {
        Text(
            text.uppercase(),
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(start = 4.dp, top = topPadding, bottom = 1.dp)
        )
    }
}

private fun mergeVersions(
    remote: List<OptiScalerVersions.Version>,
    installed: Set<String>
): List<OptiScalerVersions.Version> {
    val known = remote.map { it.tag }.toSet()
    val localOnly = installed.filter { it !in known }.map { tag ->
        OptiScalerVersions.Version(
            tag = tag,
            title = tag,
            publishedAt = 0L,
            prerelease = false,
            body = "",
            size = 0L,
            assetUrl = "",
            assetName = ""
        )
    }
    return (remote + localOnly).sortedByDescending { it.publishedAt }
}

private fun metaLine(version: OptiScalerVersions.Version, installed: Boolean): String {
    val parts = ArrayList<String>(3)
    if (version.publishedAt > 0) {
        val fmt = SimpleDateFormat("d MMM yyyy", Locale.getDefault())
        parts += fmt.format(Date(version.publishedAt))
    }
    if (version.size > 0) parts += sizeMb(version.size)
    if (installed) parts += com.winlator.cmod.ui.UiStrings.get(R.string.l_wc_installed)
    return parts.joinToString(" · ")
}

private fun sizeMb(bytes: Long): String {
    val mb = bytes / (1024.0 * 1024.0)
    return String.format(Locale.US, "%.1f MB", mb)
}
