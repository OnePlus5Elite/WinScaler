package com.winlator.cmod.ui.optiscaler

import android.content.Context
import android.content.res.Configuration
import android.graphics.Color
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.ViewCompositionStrategy
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.winlator.cmod.MainActivity
import com.winlator.cmod.R
import com.winlator.cmod.ui.LandscapeMainNavigation
import com.winlator.cmod.ui.bottomNavigationContentInset
import com.winlator.cmod.ui.glass.GlassButton
import com.winlator.cmod.ui.glass.GlassCard
import com.winlator.cmod.ui.glass.GlassHeaderScrim
import com.winlator.cmod.ui.glass.GlassIconPlate
import com.winlator.cmod.ui.glass.GlassPrefs
import com.winlator.cmod.ui.glass.GlassScreen
import com.winlator.cmod.ui.landscapeRailInset
import com.winlator.cmod.ui.theme.WinZTheme
import com.winlator.cmod.ui.uiStr

class OptiScalerComposeHost(
    private val context: Context,
    private val onDownload: Runnable,
    private val onPickArchive: Runnable
) {
    private val packageName = mutableStateOf<String?>(null)

    fun createView(): ComposeView = ComposeView(context).apply {
        setBackgroundColor(Color.TRANSPARENT)
        setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnViewTreeLifecycleDestroyed)
        setContent {
            WinZTheme {
                GlassScreen {
                    OptiScalerScreen(
                        packageName = packageName.value,
                        onDownload = { onDownload.run() },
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

    @Composable
    private fun OptiScalerScreen(
        packageName: String?,
        onDownload: () -> Unit,
        onPickArchive: () -> Unit
    ) {
        val context = LocalContext.current
        val configuration = LocalConfiguration.current
        val landscape = configuration.screenWidthDp > configuration.screenHeightDp
        val activity = context as? MainActivity
        val glass = GlassPrefs.enabled()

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
                item("release-title") {
                    SectionTitle(uiStr(R.string.l_os_title), topPadding = if (landscape) 4.dp else 10.dp)
                }
                item("release") {
                    GlassCard(shape = RoundedCornerShape(16.dp)) {
                        Row(
                            Modifier.fillMaxWidth().padding(16.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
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
                                    uiStr(R.string.l_os_download_desc),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(top = 3.dp)
                                )
                            }
                        }
                    }
                }

                item("install-title") {
                    SectionTitle(uiStr(R.string.l_os_section_install), topPadding = 4.dp)
                }
                item("install") {
                    GlassCard(shape = RoundedCornerShape(16.dp)) {
                        Column(Modifier.fillMaxWidth().padding(16.dp)) {
                            GlassButton(
                                onClick = onDownload,
                                modifier = Modifier.fillMaxWidth(),
                                strong = true
                            ) {
                                Icon(
                                    painterResource(R.drawable.ic_download),
                                    contentDescription = null,
                                    modifier = Modifier.size(20.dp)
                                )
                                Spacer(Modifier.width(10.dp))
                                Text(uiStr(R.string.l_os_download))
                            }
                            GlassButton(
                                onClick = onPickArchive,
                                modifier = Modifier.fillMaxWidth().padding(top = 10.dp),
                                strong = false
                            ) {
                                Icon(
                                    painterResource(R.drawable.ic_folder_open),
                                    contentDescription = null,
                                    modifier = Modifier.size(20.dp)
                                )
                                Spacer(Modifier.width(10.dp))
                                Text(uiStr(R.string.l_os_pick_package))
                            }
                            GlassCard(
                                modifier = Modifier.fillMaxWidth().padding(top = 14.dp),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Row(
                                    Modifier.fillMaxWidth().padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        painterResource(R.drawable.ic_fm_archive),
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Text(
                                        if (packageName.isNullOrEmpty()) uiStr(R.string.l_os_no_package)
                                        else uiStr(R.string.l_os_package, packageName),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.weight(1f).padding(start = 10.dp)
                                    )
                                }
                            }
                        }
                    }
                }

                item("howto-title") {
                    SectionTitle(uiStr(R.string.l_os_howto_title), topPadding = 4.dp)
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
