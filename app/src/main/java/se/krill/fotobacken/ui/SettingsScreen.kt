package se.krill.fotobacken.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import se.krill.fotobacken.BuildConfig

@Composable
fun SettingsScreen(vm: GalleryViewModel) {
    val ctx = LocalContext.current
    val c = LocalFoto.current
    val hiddenList by vm.hiddenPhotoList.collectAsStateWithLifecycle()
    val lock by vm.prefs.lockHidden.collectAsStateWithLifecycle()
    val cols by vm.prefs.columns.collectAsStateWithLifecycle()
    val connected by vm.dropboxConnected.collectAsStateWithLifecycle()
    val themeId by vm.prefs.theme.collectAsStateWithLifecycle()
    val mode by vm.prefs.mode.collectAsStateWithLifecycle()
    val startTab by vm.prefs.startTab.collectAsStateWithLifecycle()
    val groupPhotos by vm.prefs.groupPhotos.collectAsStateWithLifecycle()
    val groupFolders by vm.prefs.groupFolders.collectAsStateWithLifecycle()
    val effect by vm.prefs.swipeEffect.collectAsStateWithLifecycle()
    val haptic = LocalHapticFeedback.current
    var easterEgg by remember { mutableStateOf(false) }

    Box(Modifier.fillMaxSize().background(c.paper)) {
        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).navigationBarsPadding()) {
            ScreenHeader("Inställningar", onBack = { vm.pop() })

            SectionTitle("Utseende")
            SettingRow("Läge", value = "System följer mobilens inställning")
            OptionRow(
                options = listOf("system" to "System", "ljust" to "Ljust", "morkt" to "Mörkt"),
                selected = mode,
                onSelect = { vm.prefs.setMode(it) },
            )
            SettingRow("Färg", value = themeById(themeId).name)
            Row(
                Modifier
                    .horizontalScroll(rememberScrollState())
                    .padding(start = 16.dp, end = 16.dp, bottom = 14.dp),
                horizontalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                appThemes.forEach { t ->
                    ThemeSwatch(t, dark = c.dark, selected = t.id == themeId) { vm.prefs.setTheme(t.id) }
                }
            }
            SettingRow("Bläddring", value = "Animation när du sveper mellan bilder")
            OptionRow(
                options = listOf("av" to "Av", "mjuk" to "Mjuk", "kub" to "Kub", "stapel" to "Stapel"),
                selected = effect,
                onSelect = { vm.prefs.setSwipeEffect(it) },
            )
            SettingRow("Dela upp Bilder efter månad") {
                Toggle(groupPhotos) { vm.prefs.setGroupPhotos(it) }
            }
            SettingRow("Dela upp mappar efter månad", value = "Går också att ändra med kalenderknappen i en mapp") {
                Toggle(groupFolders) { vm.prefs.setGroupFolders(it) }
            }

            SectionTitle("Galleri")
            SettingRow("Starta i", value = "Fliken som visas när appen öppnas")
            OptionRow(
                options = listOf("bilder" to "Bilder", "mappar" to "Mappar", "dropbox" to "Dropbox"),
                selected = startTab,
                onSelect = { vm.prefs.setStartTab(it) },
            )
            SettingRow("Bilder per rad", value = "Ungefär, raderna fylls med bilderna i sitt eget format")
            OptionRow(
                options = listOf("3" to "3", "4" to "4", "5" to "5"),
                selected = "$cols",
                onSelect = { vm.prefs.setColumns(it.toInt()) },
            )
            SettingRow("Mappar som visas", value = "Välj vilka mappar som syns i galleriet", onClick = { vm.push(Screen.FolderSettings) }) {
                Small("›", size = 22.sp)
            }
            SettingRow(
                "Dolda bilder",
                value = bilder(hiddenList.size),
                onClick = {
                    val activity = ctx.findActivity()
                    if (lock && activity != null) unlock(activity) { vm.push(Screen.Hidden) }
                    else vm.push(Screen.Hidden)
                },
            ) { Small("›", size = 22.sp) }
            SettingRow("Lås dolda bilder", value = "Kräv fingeravtryck eller PIN för att se dem") {
                Toggle(lock) { vm.prefs.setLockHidden(it) }
            }

            SectionTitle("Dropbox")
            when {
                !vm.dropboxConfigured -> SettingRow("Inte inställt", value = "Den här versionen är byggd utan Dropbox-nyckel")
                connected -> SettingRow("Ansluten", value = "Appen kan läsa dina bilder i Dropbox") {
                    TextAction("Koppla från", { vm.disconnectDropbox() })
                }
                else -> SettingRow("Inte ansluten") {
                    TextAction("Anslut", { vm.startDropboxAuth(ctx.findActivity() ?: ctx) })
                }
            }

            // Håll in versionsraden för hjärtat.
            Box(Modifier.fillMaxWidth().padding(top = 36.dp)) {
                SettingRow(
                    "Fotobacken",
                    value = "Version ${BuildConfig.VERSION_NAME}",
                    onClick = {},
                    onLongClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        easterEgg = true
                    },
                ) { CropMarks(Modifier.size(22.dp, 17.dp)) }
            }
            Spacer(Modifier.height(32.dp))
        }
        if (easterEgg) HeartEasterEgg { easterEgg = false }
    }
}

/** Färgrutor: raka, med beskärningsvinklar runt den valda. */
@Composable
private fun ThemeSwatch(theme: AppTheme, dark: Boolean, selected: Boolean, onClick: () -> Unit) {
    val c = LocalFoto.current
    val color = (if (dark) theme.night else theme.day) ?: c.ink
    Column(
        Modifier
            .width(64.dp)
            .clickable(role = Role.RadioButton, onClick = onClick),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(Modifier.size(48.dp), contentAlignment = Alignment.Center) {
            if (selected) CropMarks(Modifier.size(48.dp), color = c.ink, stroke = 1.5.dp, arm = 0.3f)
            Box(Modifier.size(32.dp).background(color))
        }
        Spacer(Modifier.height(4.dp))
        Small(theme.name, color = if (selected) c.ink else c.muted, size = 13.sp)
    }
}

@Composable
fun FolderSettingsScreen(vm: GalleryViewModel) {
    val c = LocalFoto.current
    val folders by vm.allFolders.collectAsStateWithLifecycle()
    val hidden by vm.prefs.hiddenFolders.collectAsStateWithLifecycle()
    val auto by vm.prefs.autoShowNew.collectAsStateWithLifecycle()
    val hasPerm by vm.hasPermission.collectAsStateWithLifecycle()
    val dbxHidden = hidden.filter { it.startsWith("df:") }.sorted()
    val shown = folders.count { it.key !in hidden }

    LazyColumn(Modifier.fillMaxSize().background(c.paper).navigationBarsPadding()) {
        item { ScreenHeader("Mappar", sub = "$shown av ${folders.size} visas", onBack = { vm.pop() }) }
        item {
            SettingRow("Visa nya mappar automatiskt", value = "Annars är nya mappar dolda tills du slår på dem här") {
                Toggle(auto) { vm.prefs.setAutoShowNew(it) }
            }
        }
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                SectionTitle("På mobilen", Modifier.weight(1f))
                if (folders.isNotEmpty()) {
                    TextAction("Visa alla", {
                        vm.prefs.updateHiddenFolders { set -> set.filterNot { it.startsWith("lf:") }.toSet() }
                    })
                    TextAction("Dölj alla", {
                        vm.prefs.updateHiddenFolders { set -> set + folders.map { it.key } }
                    }, color = c.muted)
                }
            }
        }
        if (!hasPerm) {
            item {
                Small(
                    "Appen har inte tillgång till bilderna på mobilen än.",
                    size = 16.sp,
                    maxLines = 3,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                )
            }
        }
        items(folders, key = { it.key }) { f ->
            val visible = f.key !in hidden
            Column {
                Box(Modifier.fillMaxWidth().padding(horizontal = 16.dp).height(1.dp).background(c.line))
                Row(
                    Modifier
                        .fillMaxWidth()
                        .clickable { vm.setFolderHidden(f.key, visible) }
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(Modifier.size(52.dp).background(c.empty)) {
                        f.cover?.let {
                            AsyncImage(
                                model = it.thumb,
                                contentDescription = null,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize(),
                            )
                        }
                    }
                    Spacer(Modifier.width(14.dp))
                    Column(Modifier.weight(1f)) {
                        BigText(f.name, 22.sp, color = if (visible) c.ink else c.muted)
                        val parts = buildList {
                            if (f.onSdCard) add("SD-kort")
                            add(bilder(f.count))
                            f.location?.takeIf { it.isNotBlank() }?.let { add(it) }
                        }
                        Small(parts.joinToString(" · "), size = 13.sp)
                    }
                    Spacer(Modifier.width(10.dp))
                    Toggle(visible) { vm.setFolderHidden(f.key, !it) }
                }
            }
        }
        item { SectionTitle("Dolda Dropbox-mappar") }
        if (dbxHidden.isEmpty()) {
            item {
                Small(
                    "Inga. Dölj en Dropbox-mapp genom att hålla in den i Dropbox-fliken.",
                    size = 16.sp,
                    maxLines = 3,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                )
            }
        }
        items(dbxHidden, key = { it }) { k ->
            val path = k.removePrefix("df:")
            SettingRow(path.substringAfterLast('/').ifEmpty { "Dropbox" }, value = path) {
                TextAction("Visa igen", { vm.setFolderHidden(k, false) })
            }
        }
        item { Spacer(Modifier.height(32.dp)) }
    }
}
