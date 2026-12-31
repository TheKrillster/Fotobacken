@file:OptIn(ExperimentalFoundationApi::class)

package se.krill.fotobacken.ui

import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.gestures.scrollBy
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Sort
import androidx.compose.material.icons.outlined.DragIndicator
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import coil.request.ImageRequest
import kotlinx.coroutines.launch
import se.krill.fotobacken.data.DbxFolder
import se.krill.fotobacken.data.Folder
import se.krill.fotobacken.data.Permissions

@Composable
fun MainTabs(vm: GalleryViewModel, active: Boolean) {
    val ctx = LocalContext.current
    var selection by remember { mutableStateOf(emptySet<String>()) }
    val photosList = rememberLazyListState()
    val foldersGrid = rememberLazyGridState()
    val hiddenPhotos by vm.prefs.hiddenPhotos.collectAsStateWithLifecycle()
    val currentDbxPath = vm.dbxPath.lastOrNull() ?: ""

    LaunchedEffect(vm.tab, currentDbxPath) {
        selection = emptySet()
        if (vm.tab != Tab.Folders) vm.sortingFolders = false
    }
    BackHandler(enabled = active && vm.sortingFolders) { vm.sortingFolders = false }

    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) {
        vm.refreshLocal()
    }
    val requestPermission = { launcher.launch(Permissions.toRequest()) }
    val openAppSettings = {
        ctx.startActivity(
            Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.fromParts("package", ctx.packageName, null))
        )
    }

    val toggle: (String) -> Unit = { k -> selection = if (k in selection) selection - k else selection + k }

    SelectionScaffold(
        vm = vm,
        selection = selection,
        onSelectionChange = { selection = it },
        active = active,
        allKeys = {
            when (vm.tab) {
                Tab.Photos -> vm.visiblePhotos.value.map { it.key }
                Tab.Dropbox -> (vm.dbxListings[currentDbxPath] as? DbxListing.Ready)
                    ?.content?.photos?.map { it.key }?.filter { it !in hiddenPhotos } ?: emptyList()
                Tab.Folders -> emptyList()
            }
        },
        topBar = {
            val inSubfolder = vm.tab == Tab.Dropbox && vm.dbxPath.size > 1
            if (vm.tab == Tab.Folders && vm.sortingFolders) {
                TopRow(onBack = { vm.sortingFolders = false }) {
                    TextAction("Återställ", { vm.resetFolderOrder() }, color = LocalFoto.current.muted)
                    TextAction("Klar", { vm.sortingFolders = false })
                }
            } else {
                val back: (() -> Unit)? = if (inSubfolder) { { vm.dropboxUp() } } else null
                TopRow(onBack = back) {
                    if (vm.tab == Tab.Folders) {
                        IconAction(Icons.AutoMirrored.Outlined.Sort, "Sortera mappar", { vm.sortingFolders = true })
                    }
                    IconAction(Icons.Outlined.Refresh, "Uppdatera", { vm.refresh() })
                    IconAction(Icons.Outlined.Settings, "Inställningar", { vm.push(Screen.Settings) })
                }
            }
        },
        bottomBar = { TabBar(vm.tab) { vm.tab = it } },
    ) { pad ->
        Box(Modifier.padding(pad).fillMaxSize()) {
            val hasPerm by vm.hasPermission.collectAsStateWithLifecycle()
            when (vm.tab) {
                Tab.Photos, Tab.Folders -> {
                    if (!hasPerm) {
                        CenterMessage(
                            icon = null,
                            title = "Ge Fotobacken tillgång till bilderna",
                            text = "Appen behöver läsa bilderna på mobilen och minneskortet för att kunna visa dem.",
                            action = "Ge åtkomst" to requestPermission,
                            secondary = "Öppna appinställningar" to openAppSettings,
                        )
                    } else {
                        Column(Modifier.fillMaxSize()) {
                            PartialAccessBanner(vm, requestPermission)
                            if (vm.tab == Tab.Photos) {
                                PhotosTab(vm, selection, toggle, photosList)
                            } else {
                                FoldersTab(vm, foldersGrid)
                            }
                        }
                    }
                }
                Tab.Dropbox -> DropboxTab(vm, selection, toggle, active)
            }
        }
    }
}

/** Flikarna som ord. Den valda har tunna beskärningsvinklar runt sig. */
@Composable
private fun TabBar(tab: Tab, onSelect: (Tab) -> Unit) {
    val c = LocalFoto.current
    Column(Modifier.background(c.paper).navigationBarsPadding()) {
        Box(Modifier.fillMaxWidth().height(1.dp).background(c.line))
        Row(Modifier.fillMaxWidth().height(60.dp), verticalAlignment = Alignment.CenterVertically) {
            listOf(Tab.Photos to "Bilder", Tab.Folders to "Mappar", Tab.Dropbox to "Dropbox").forEach { (t, name) ->
                val on = t == tab
                Box(
                    Modifier
                        .weight(1f)
                        .fillMaxSize()
                        .clickable(role = Role.Tab) { onSelect(t) },
                    contentAlignment = Alignment.Center,
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        if (on) CropMarks(Modifier.matchParentSize(), stroke = 1.5.dp, arm = 0.3f)
                        Text(
                            name,
                            fontFamily = Outfit,
                            fontWeight = if (on) FontWeight.SemiBold else FontWeight.Normal,
                            fontSize = 16.sp,
                            color = if (on) c.ink else c.muted,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun PartialAccessBanner(vm: GalleryViewModel, onRequest: () -> Unit) {
    val partial by vm.partialAccess.collectAsStateWithLifecycle()
    if (!partial) return
    val c = LocalFoto.current
    Column {
        Row(Modifier.padding(start = 16.dp, end = 4.dp), verticalAlignment = Alignment.CenterVertically) {
            Small("Appen ser bara de bilder du har valt.", modifier = Modifier.weight(1f))
            TextAction("Ändra", onRequest)
        }
        Box(Modifier.fillMaxWidth().height(1.dp).background(c.line))
    }
}

@Composable
private fun PhotosTab(
    vm: GalleryViewModel,
    selection: Set<String>,
    onToggle: (String) -> Unit,
    state: androidx.compose.foundation.lazy.LazyListState,
) {
    val photos by vm.visiblePhotos.collectAsStateWithLifecycle()
    val loaded by vm.localLoaded.collectAsStateWithLifecycle()
    val cols by vm.prefs.columns.collectAsStateWithLifecycle()
    val grouped by vm.prefs.groupPhotos.collectAsStateWithLifecycle()
    val entries = remember(photos, grouped) { if (grouped) groupByMonth(photos) else flatEntries(photos) }
    when {
        !loaded -> Loading()
        photos.isEmpty() -> CenterMessage(
            icon = null,
            title = "Inga bilder att visa",
            text = "Hittar inga bilder, eller så är alla mappar dolda. Mapparna väljer du under Inställningar.",
        )
        else -> PhotoGrid(
            entries = entries,
            columns = cols,
            selection = selection,
            onOpen = { i -> vm.push(Screen.Viewer(photos, i)) },
            onToggle = onToggle,
            state = state,
            topContent = {
                if (!grouped) item(key = "rubrik") { BigHeading("Bilder", bilder(photos.size)) }
            },
        )
    }
}

@Composable
fun Loading() {
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        CircularProgressIndicator(color = LocalFoto.current.muted, strokeWidth = 1.5.dp, modifier = Modifier.size(28.dp))
    }
}

/** Enorm rubrik med liten text bredvid, inne i en lista. */
@Composable
fun BigHeading(title: String, sub: String?, subAccent: Boolean = true) {
    val c = LocalFoto.current
    Row(Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 18.dp), verticalAlignment = Alignment.Bottom) {
        BigText(title, 48.sp, modifier = Modifier.weight(1f, fill = false))
        if (sub != null) {
            Spacer(Modifier.width(10.dp))
            Small(sub, color = if (subAccent) c.accent else c.muted, modifier = Modifier.padding(bottom = 5.dp))
        }
    }
}

@Composable
private fun FoldersTab(vm: GalleryViewModel, state: LazyGridState) {
    val folders by vm.folders.collectAsStateWithLifecycle()
    val favs by vm.favoritePhotoList.collectAsStateWithLifecycle()
    val loaded by vm.localLoaded.collectAsStateWithLifecycle()
    var confirm by remember { mutableStateOf<Folder?>(null) }
    val sorting = vm.sortingFolders
    val haptic = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()
    val fixed = setOf("rubrik", "favoriter")

    // Arbetskopia som ändras medan man drar, sparas när man släpper.
    var working by remember { mutableStateOf(folders) }
    var draggingKey by remember { mutableStateOf<String?>(null) }
    var dragOffset by remember { mutableStateOf(Offset.Zero) }
    LaunchedEffect(folders) { if (draggingKey == null) working = folders }

    fun itemAt(p: Offset) = state.layoutInfo.visibleItemsInfo.firstOrNull {
        p.x >= it.offset.x && p.x <= it.offset.x + it.size.width &&
            p.y >= it.offset.y && p.y <= it.offset.y + it.size.height
    }

    fun endDrag() {
        if (draggingKey != null) vm.saveFolderOrder(working.map { it.key })
        draggingKey = null
        dragOffset = Offset.Zero
    }

    when {
        !loaded -> Loading()
        folders.isEmpty() && working.isEmpty() && favs.isEmpty() -> CenterMessage(
            icon = null,
            title = "Inga mappar att visa",
            text = "Alla mappar är dolda eller tomma. Välj vilka som visas under Inställningar › Mappar som visas.",
        )
        else -> LazyVerticalGrid(
            columns = GridCells.Fixed(2),
            state = state,
            contentPadding = PaddingValues(bottom = 32.dp),
            horizontalArrangement = Arrangement.spacedBy(PhotoGap),
            verticalArrangement = Arrangement.spacedBy(22.dp),
            modifier = Modifier
                .fillMaxSize()
                .pointerInput(sorting) {
                    if (!sorting) return@pointerInput
                    detectDragGesturesAfterLongPress(
                        onDragStart = { pos ->
                            val k = itemAt(pos)?.key as? String
                            if (k != null && k !in fixed) {
                                draggingKey = k
                                dragOffset = Offset.Zero
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            }
                        },
                        onDrag = { change, amount ->
                            val k = draggingKey ?: return@detectDragGesturesAfterLongPress
                            change.consume()
                            dragOffset += amount
                            val info = state.layoutInfo
                            val cur = info.visibleItemsInfo.firstOrNull { it.key == k } ?: return@detectDragGesturesAfterLongPress
                            val center = Offset(
                                cur.offset.x + cur.size.width / 2f + dragOffset.x,
                                cur.offset.y + cur.size.height / 2f + dragOffset.y,
                            )
                            val target = itemAt(center)
                            val tk = target?.key as? String
                            if (target != null && tk != null && tk != k && tk !in fixed) {
                                val from = working.indexOfFirst { it.key == k }
                                val to = working.indexOfFirst { it.key == tk }
                                if (from >= 0 && to >= 0) {
                                    working = working.toMutableList().apply { add(to, removeAt(from)) }
                                    // Håll kortet under fingret när det byter plats.
                                    dragOffset += Offset(
                                        (cur.offset.x - target.offset.x).toFloat(),
                                        (cur.offset.y - target.offset.y).toFloat(),
                                    )
                                }
                            }
                            // Scrolla när man drar nära kanten.
                            val edge = 120f
                            val step = when {
                                center.y > info.viewportEndOffset - edge -> 18f
                                center.y < info.viewportStartOffset + edge -> -18f
                                else -> 0f
                            }
                            if (step != 0f) scope.launch {
                                val moved = state.scrollBy(step)
                                dragOffset += Offset(0f, moved)
                            }
                        },
                        onDragEnd = { endDrag() },
                        onDragCancel = { endDrag() },
                    )
                },
        ) {
            item(key = "rubrik", span = { GridItemSpan(maxLineSpan) }) {
                if (sorting) {
                    Column {
                        BigHeading("Sortera", null)
                        Small(
                            "Håll in en mapp och dra den dit du vill ha den.",
                            size = 16.sp,
                            maxLines = 2,
                            modifier = Modifier.padding(start = 16.dp, end = 16.dp, bottom = 16.dp),
                        )
                    }
                } else {
                    BigHeading("Mappar", "${working.size}", subAccent = false)
                }
            }
            if (favs.isNotEmpty()) {
                item(key = "favoriter") {
                    FolderCard(
                        folder = Folder("favoriter", "Favoriter", favs.size, favs.first(), false, null),
                        favorite = true,
                        clickable = !sorting,
                        onClick = { vm.push(Screen.Favorites) },
                        onLongClick = {},
                        modifier = Modifier.animateItem(),
                    )
                }
            }
            items(working, key = { it.key }) { f ->
                val dragging = f.key == draggingKey
                FolderCard(
                    folder = f,
                    clickable = !sorting,
                    showHandle = sorting,
                    onClick = { vm.push(Screen.Folder(f.key, f.name)) },
                    onLongClick = { confirm = f },
                    modifier = if (dragging) {
                        Modifier
                            .zIndex(1f)
                            .graphicsLayer {
                                translationX = dragOffset.x
                                translationY = dragOffset.y
                                scaleX = 1.04f
                                scaleY = 1.04f
                            }
                    } else {
                        Modifier.animateItem()
                    },
                )
            }
        }
    }

    confirm?.let { f ->
        HideFolderDialog(
            name = f.name,
            onConfirm = {
                vm.setFolderHidden(f.key, true)
                confirm = null
            },
            onDismiss = { confirm = null },
        )
    }
}

@Composable
fun HideFolderDialog(name: String, onConfirm: () -> Unit, onDismiss: () -> Unit) {
    FotoDialog(
        title = "Dölj mappen?",
        text = "”$name” visas inte längre i galleriet. Du kan visa den igen under Inställningar › Mappar som visas.",
        confirm = "Dölj",
        onConfirm = onConfirm,
        onDismiss = onDismiss,
    )
}

@Composable
private fun FolderCard(
    folder: Folder,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    modifier: Modifier = Modifier,
    favorite: Boolean = false,
    clickable: Boolean = true,
    showHandle: Boolean = false,
) {
    val c = LocalFoto.current
    val ctx = LocalContext.current
    Column(
        modifier.then(
            if (clickable) Modifier.combinedClickable(onClick = onClick, onLongClick = onLongClick) else Modifier
        )
    ) {
        Box(
            Modifier
                .fillMaxWidth()
                .aspectRatio(1f)
                .background(c.empty)
        ) {
            folder.cover?.let { p ->
                val req = remember(p.key) {
                    ImageRequest.Builder(ctx).data(p.thumb).memoryCacheKey(thumbCacheKey(p)).build()
                }
                AsyncImage(
                    model = req,
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                )
            }
        }
        Row(Modifier.padding(start = 12.dp, end = 8.dp, top = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            BigText(folder.name, 22.sp, modifier = Modifier.weight(1f))
            if (showHandle) {
                Icon(Icons.Outlined.DragIndicator, contentDescription = "Dra", tint = c.muted, modifier = Modifier.size(20.dp))
            }
        }
        val parts = buildList {
            add(if (favorite) bilder(folder.count) else "${folder.count}")
            if (folder.onSdCard) add("SD-kort")
        }
        Small(
            parts.joinToString(" · "),
            color = if (favorite) c.accent else c.muted,
            modifier = Modifier.padding(start = 12.dp, top = 2.dp),
        )
    }
}

@Composable
private fun DropboxTab(
    vm: GalleryViewModel,
    selection: Set<String>,
    onToggle: (String) -> Unit,
    active: Boolean,
) {
    val ctx = LocalContext.current
    val connected by vm.dropboxConnected.collectAsStateWithLifecycle()
    val hiddenPhotos by vm.prefs.hiddenPhotos.collectAsStateWithLifecycle()
    val hiddenFolders by vm.prefs.hiddenFolders.collectAsStateWithLifecycle()
    val cols by vm.prefs.columns.collectAsStateWithLifecycle()
    val path = vm.dbxPath.lastOrNull() ?: ""
    var confirm by remember { mutableStateOf<DbxFolder?>(null) }

    BackHandler(enabled = active && selection.isEmpty() && vm.dbxPath.size > 1) { vm.dropboxUp() }
    LaunchedEffect(path, connected) { if (connected) vm.loadDropbox(path) }

    if (!vm.dropboxConfigured) {
        CenterMessage(
            icon = null,
            title = "Dropbox är inte inställt än",
            text = "Appen behöver en nyckel från Dropbox som läggs in när appen byggs. Den här versionen saknar nyckel.",
        )
        return
    }
    if (!connected) {
        CenterMessage(
            icon = null,
            title = "Anslut Dropbox",
            text = "Logga in på ditt Dropbox-konto för att bläddra bland bilderna där. Appen kan bara läsa, aldrig ändra eller radera.",
            action = "Anslut Dropbox" to { vm.startDropboxAuth(ctx.findActivity() ?: ctx) },
        )
        return
    }

    val title = if (path.isEmpty()) "Dropbox" else path.substringAfterLast('/')
    when (val l = vm.dbxListings[path]) {
        null, DbxListing.Loading -> Loading()
        is DbxListing.Failed -> CenterMessage(
            icon = null,
            title = "Något gick fel",
            text = l.message,
            action = "Försök igen" to { vm.loadDropbox(path, force = true) },
        )
        is DbxListing.Ready -> {
            val folders = remember(l, hiddenFolders) { l.content.folders.filter { "df:${it.path}" !in hiddenFolders } }
            val photos = remember(l, hiddenPhotos) { l.content.photos.filter { it.key !in hiddenPhotos } }
            val entries = remember(photos) { flatEntries(photos) }
            if (folders.isEmpty() && photos.isEmpty()) {
                CenterMessage(
                    icon = null,
                    title = "Inga bilder här",
                    text = "Mappen har inga bilder eller undermappar att visa.",
                )
            } else {
                PhotoGrid(
                    entries = entries,
                    columns = cols,
                    selection = selection,
                    onOpen = { i -> vm.push(Screen.Viewer(photos, i)) },
                    onToggle = onToggle,
                    state = remember(path) { androidx.compose.foundation.lazy.LazyListState() },
                    topContent = {
                        item(key = "rubrik") {
                            BigHeading(title, if (photos.isNotEmpty()) bilder(photos.size) else null)
                        }
                        items(folders, key = { "f:" + it.path }, contentType = { 2 }) { f ->
                            DropboxFolderRow(
                                folder = f,
                                onClick = { vm.openDropboxFolder(f.path) },
                                onLongClick = { confirm = f },
                            )
                        }
                        if (folders.isNotEmpty() && photos.isNotEmpty()) {
                            item(key = "luft") { Spacer(Modifier.height(18.dp)) }
                        }
                    },
                )
            }
        }
    }

    confirm?.let { f ->
        HideFolderDialog(
            name = f.name,
            onConfirm = {
                vm.setFolderHidden("df:${f.path}", true)
                confirm = null
            },
            onDismiss = { confirm = null },
        )
    }
}

@Composable
private fun DropboxFolderRow(folder: DbxFolder, onClick: () -> Unit, onLongClick: () -> Unit) {
    val c = LocalFoto.current
    Column {
        Box(Modifier.fillMaxWidth().padding(horizontal = 16.dp).height(1.dp).background(c.line))
        Row(
            Modifier
                .fillMaxWidth()
                .combinedClickable(onClick = onClick, onLongClick = onLongClick)
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            BigText(folder.name, 26.sp, modifier = Modifier.weight(1f))
            Small("›", size = 22.sp)
        }
    }
}
