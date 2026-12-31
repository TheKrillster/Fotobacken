package se.krill.fotobacken.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle

@Composable
fun FolderScreen(vm: GalleryViewModel, screen: Screen.Folder) {
    val all by vm.visiblePhotos.collectAsStateWithLifecycle()
    val cols by vm.prefs.columns.collectAsStateWithLifecycle()
    val photos = remember(all, screen.key) { all.filter { it.folderKey == screen.key } }
    val grouped by vm.prefs.groupFolders.collectAsStateWithLifecycle()
    val entries = remember(photos, grouped) { if (grouped) groupByMonth(photos) else flatEntries(photos) }
    var selection by remember { mutableStateOf(emptySet<String>()) }
    var confirmHide by remember { mutableStateOf(false) }
    val c = LocalFoto.current

    SelectionScaffold(
        vm = vm,
        selection = selection,
        onSelectionChange = { selection = it },
        allKeys = { photos.map { it.key } },
        topBar = {
            TopRow(onBack = { vm.pop() }) {
                IconAction(
                    Icons.Outlined.CalendarMonth,
                    if (grouped) "Visa utan datum" else "Dela upp efter månad",
                    { vm.prefs.setGroupFolders(!grouped) },
                    tint = if (grouped) c.accent else c.muted,
                )
                IconAction(Icons.Outlined.VisibilityOff, "Dölj mappen", { confirmHide = true })
            }
        },
    ) { pad ->
        Box(Modifier.padding(pad).fillMaxSize()) {
            if (photos.isEmpty()) {
                CenterMessage(
                    icon = null,
                    title = "Inga bilder att visa",
                    text = "Mappen är tom, eller så är alla bilder här dolda.",
                )
            } else {
                PhotoGrid(
                    entries = entries,
                    columns = cols,
                    selection = selection,
                    onOpen = { i -> vm.push(Screen.Viewer(photos, i)) },
                    onToggle = { k -> selection = if (k in selection) selection - k else selection + k },
                    topContent = { item(key = "rubrik") { BigHeading(screen.name, bilder(photos.size)) } },
                )
            }
        }
    }

    if (confirmHide) {
        HideFolderDialog(
            name = screen.name,
            onConfirm = {
                confirmHide = false
                vm.setFolderHidden(screen.key, true)
                vm.pop()
            },
            onDismiss = { confirmHide = false },
        )
    }
}
