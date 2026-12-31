@file:OptIn(ExperimentalFoundationApi::class)

package se.krill.fotobacken.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.SelectAll
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.LineHeightStyle
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import kotlinx.coroutines.launch
import se.krill.fotobacken.data.Photo
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

val swedish: Locale = Locale("sv", "SE")

/** Samma nyckel i rutnätet och visaren, så att miniatyren syns direkt när en bild öppnas. */
fun thumbCacheKey(p: Photo): String = "t:" + p.key

fun bilder(n: Int): String = if (n == 1) "1 bild" else "$n bilder"

/** Tunt mellanrum mellan bilderna. */
val PhotoGap: Dp = 2.dp

// ---------------------------------------------------------------- Text

/** Stor rubrik: spärrning -0,035 em, ordmellanrum +0,05 em, radhöjd 0,95. */
fun bigStyle(size: TextUnit, color: Color = Color.Unspecified) = TextStyle(
    fontFamily = Outfit,
    fontWeight = FontWeight.SemiBold,
    fontSize = size,
    letterSpacing = (-0.035).em,
    lineHeight = (size.value * 0.95f).sp,
    lineHeightStyle = LineHeightStyle(LineHeightStyle.Alignment.Center, LineHeightStyle.Trim.Both),
    color = color,
)

/** Compose saknar ordmellanrum, så mellanslagen får egen spärrning: -0,035 + 0,05 em. */
fun spaced(text: String): AnnotatedString = buildAnnotatedString {
    text.forEach { ch ->
        if (ch == ' ') {
            pushStyle(SpanStyle(letterSpacing = 0.015.em))
            append(ch)
            pop()
        } else append(ch)
    }
}

@Composable
fun BigText(
    text: String,
    size: TextUnit,
    modifier: Modifier = Modifier,
    color: Color = LocalFoto.current.ink,
    maxLines: Int = 1,
) {
    Text(
        spaced(text),
        style = bigStyle(size, color),
        maxLines = maxLines,
        softWrap = maxLines > 1,
        overflow = TextOverflow.Ellipsis,
        modifier = modifier,
    )
}

@Composable
fun Small(text: String, modifier: Modifier = Modifier, color: Color = LocalFoto.current.muted, size: TextUnit = 14.sp, maxLines: Int = 1) {
    Text(
        text,
        fontFamily = Outfit,
        fontWeight = FontWeight.Normal,
        fontSize = size,
        color = color,
        maxLines = maxLines,
        overflow = TextOverflow.Ellipsis,
        modifier = modifier,
    )
}

/** Siffrornas höjd i Outfit 600 (tusendelar av em). Runda siffror sticker annars upp och ner lite. */
private val digitBounds = mapOf(
    '0' to (-10 to 714), '1' to (0 to 703), '2' to (0 to 714), '3' to (-10 to 703), '4' to (0 to 703),
    '5' to (-10 to 703), '6' to (-10 to 703), '7' to (0 to 703), '8' to (-10 to 714), '9' to (0 to 714),
)
private const val DIGIT_TOP = 703f

/** Mycket stora siffror där alla är exakt lika höga, som rakaSiffror() i Hempanelen. */
@Composable
fun BigNumber(text: String, size: TextUnit, modifier: Modifier = Modifier, color: Color = LocalFoto.current.ink) {
    val measurer = rememberTextMeasurer()
    val density = LocalDensity.current
    val style = bigStyle(size, color)
    val full = remember(text, size, color) { measurer.measure(text, style) }
    val chars = remember(text, size, color) { text.map { measurer.measure(it.toString(), style) } }
    val u = with(density) { size.toPx() } / 1000f
    Canvas(
        modifier.size(with(density) { full.size.width.toDp() }, with(density) { full.size.height.toDp() })
    ) {
        val base = full.firstBaseline
        text.forEachIndexed { i, ch ->
            val x = full.getHorizontalPosition(i, usePrimaryDirection = true)
            val b = digitBounds[ch]
            if (b == null) {
                drawText(chars[i], topLeft = Offset(x, 0f))
            } else {
                val (yMin, yMax) = b
                val k = DIGIT_TOP / (yMax - yMin)
                if (k == 1f) {
                    drawText(chars[i], topLeft = Offset(x, 0f))
                } else {
                    val p = base + yMin * u * k / (1f - k)
                    scale(1f, k, pivot = Offset(x, p)) { drawText(chars[i], topLeft = Offset(x, 0f)) }
                }
            }
        }
    }
}

// ---------------------------------------------------------------- Formen: beskärningsvinklar

/** Fotobackens form: fyra tunna beskärningsvinklar. */
@Composable
fun CropMarks(modifier: Modifier = Modifier, color: Color = LocalFoto.current.accent, stroke: Dp = 1.5.dp, arm: Float = 0.38f) {
    Canvas(modifier) {
        val s = stroke.toPx()
        val h = s / 2
        val ax = size.width * arm
        val ay = size.height * arm
        val w = size.width
        val ht = size.height
        val st = Stroke(width = s)
        fun l(a: Offset, b: Offset, c: Offset) {
            val path = androidx.compose.ui.graphics.Path().apply { moveTo(a.x, a.y); lineTo(b.x, b.y); lineTo(c.x, c.y) }
            drawPath(path, color, style = st)
        }
        l(Offset(h, ay), Offset(h, h), Offset(ax, h))
        l(Offset(w - ax, h), Offset(w - h, h), Offset(w - h, ay))
        l(Offset(w - h, ht - ay), Offset(w - h, ht - h), Offset(w - ax, ht - h))
        l(Offset(ax, ht - h), Offset(h, ht - h), Offset(h, ht - ay))
    }
}

// ---------------------------------------------------------------- Rutnätet

sealed interface GridEntry {
    /** month = 1–12, eller null för "Okänt datum". */
    data class Header(val key: String, val month: Int?, val title: String, val count: Int) : GridEntry
    data class Item(val photo: Photo, val index: Int) : GridEntry
}

fun groupByMonth(photos: List<Photo>): List<GridEntry> {
    val fmt = SimpleDateFormat("LLLL yyyy", swedish)
    val cal = Calendar.getInstance()
    data class M(val key: String, val month: Int?, val title: String)
    val months = photos.map { p ->
        if (p.date > 0) {
            cal.timeInMillis = p.date
            val t = fmt.format(Date(p.date)).replaceFirstChar { it.uppercase() }
            M("${cal.get(Calendar.YEAR)}-${cal.get(Calendar.MONTH)}", cal.get(Calendar.MONTH) + 1, t)
        } else M("okant", null, "Okänt datum")
    }
    val counts = HashMap<String, Int>()
    months.forEach { counts[it.key] = (counts[it.key] ?: 0) + 1 }
    val out = ArrayList<GridEntry>(photos.size + 32)
    var last = ""
    photos.forEachIndexed { i, p ->
        val m = months[i]
        if (m.key != last) {
            out.add(GridEntry.Header(m.key, m.month, m.title, counts[m.key] ?: 0))
            last = m.key
        }
        out.add(GridEntry.Item(p, i))
    }
    return out
}

fun flatEntries(photos: List<Photo>): List<GridEntry> = photos.mapIndexed { i, p -> GridEntry.Item(p, i) }

private sealed interface GridLine {
    data class Head(val h: GridEntry.Header) : GridLine
    data class Line(val items: List<GridEntry.Item>, val height: Float, val full: Boolean) : GridLine
}

/** Fyller raderna med bilderna i sitt eget format, så att inget beskärs fult. */
private fun buildLines(entries: List<GridEntry>, width: Float, gap: Float, target: Float): List<GridLine> {
    val out = ArrayList<GridLine>(entries.size / 2 + 8)
    val cur = ArrayList<GridEntry.Item>(8)
    var sum = 0f
    fun flushPartial() {
        if (cur.isNotEmpty()) out.add(GridLine.Line(ArrayList(cur), target, full = false))
        cur.clear(); sum = 0f
    }
    for (e in entries) {
        when (e) {
            is GridEntry.Header -> { flushPartial(); out.add(GridLine.Head(e)) }
            is GridEntry.Item -> {
                cur.add(e)
                sum += e.photo.aspect
                val rowWidth = sum * target + gap * (cur.size - 1)
                if (rowWidth >= width) {
                    val h = (width - gap * (cur.size - 1)) / sum
                    out.add(GridLine.Line(ArrayList(cur), h, full = true))
                    cur.clear(); sum = 0f
                }
            }
        }
    }
    flushPartial()
    return out
}

@Composable
fun MonthHeader(h: GridEntry.Header) {
    val c = LocalFoto.current
    Row(
        Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, top = 30.dp, bottom = 12.dp),
        verticalAlignment = Alignment.Bottom,
    ) {
        if (h.month != null) {
            BigNumber("${h.month}", 72.sp)
            Spacer(Modifier.width(12.dp))
            Column(Modifier.padding(bottom = 4.dp)) {
                Small(h.title, color = c.muted)
                Small(bilder(h.count), color = c.accent)
            }
        } else {
            BigText(h.title, 40.sp)
            Spacer(Modifier.width(12.dp))
            Small(bilder(h.count), color = c.accent, modifier = Modifier.padding(bottom = 4.dp))
        }
    }
}

@Composable
fun PhotoTile(
    photo: Photo,
    selected: Boolean,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val ctx = LocalContext.current
    val c = LocalFoto.current
    val request = remember(photo.key) {
        ImageRequest.Builder(ctx)
            .data(photo.thumb)
            .memoryCacheKey(thumbCacheKey(photo))
            .build()
    }
    val pad by animateDpAsState(if (selected) 12.dp else 0.dp, tween(180), label = "tilePad")
    Box(
        modifier
            .background(c.empty)
            .combinedClickable(onClick = onClick, onLongClick = onLongClick)
    ) {
        AsyncImage(
            model = request,
            contentDescription = photo.name,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize().padding(pad),
        )
        if (selected) CropMarks(Modifier.fillMaxSize().padding(3.dp), stroke = 2.dp, arm = 0.22f)
    }
}

@Composable
fun PhotoGrid(
    entries: List<GridEntry>,
    columns: Int,
    selection: Set<String>,
    onOpen: (Int) -> Unit,
    onToggle: (String) -> Unit,
    modifier: Modifier = Modifier,
    state: LazyListState = rememberLazyListState(),
    topContent: (LazyListScope.() -> Unit)? = null,
) {
    BoxWithConstraints(modifier.fillMaxSize()) {
        val width = maxWidth.value
        val gap = PhotoGap.value
        val target = (width - gap * (columns - 1)) / columns
        val lines = remember(entries, width, columns) { buildLines(entries, width, gap, target) }
        LazyColumn(
            state = state,
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(PhotoGap),
        ) {
            topContent?.invoke(this)
            items(
                items = lines,
                key = { l ->
                    when (l) {
                        is GridLine.Head -> "h:" + l.h.key
                        is GridLine.Line -> "r:" + l.items.first().photo.key
                    }
                },
                contentType = { l -> if (l is GridLine.Head) 0 else 1 },
            ) { l ->
                when (l) {
                    is GridLine.Head -> MonthHeader(l.h)
                    is GridLine.Line -> Row(
                        Modifier.fillMaxWidth().height(l.height.dp),
                        horizontalArrangement = Arrangement.spacedBy(PhotoGap),
                    ) {
                        l.items.forEach { e ->
                            val m = if (l.full) Modifier.weight(e.photo.aspect).fillMaxSize()
                            else Modifier.width((e.photo.aspect * l.height).dp).fillMaxSize()
                            PhotoTile(
                                photo = e.photo,
                                selected = e.photo.key in selection,
                                onClick = { if (selection.isNotEmpty()) onToggle(e.photo.key) else onOpen(e.index) },
                                onLongClick = { onToggle(e.photo.key) },
                                modifier = m,
                            )
                        }
                    }
                }
            }
        }
    }
}

// ---------------------------------------------------------------- Raka knappar och rader

@Composable
fun IconAction(icon: ImageVector, description: String, onClick: () -> Unit, tint: Color = LocalFoto.current.ink) {
    Box(
        Modifier
            .size(48.dp)
            .clickable(role = Role.Button, onClickLabel = description, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(icon, contentDescription = description, tint = tint, modifier = Modifier.size(22.dp))
    }
}

@Composable
fun BackButton(onClick: () -> Unit) {
    IconAction(Icons.AutoMirrored.Outlined.ArrowBack, "Tillbaka", onClick)
}

/** Textknapp utan ram. */
@Composable
fun TextAction(text: String, onClick: () -> Unit, color: Color = LocalFoto.current.ink, modifier: Modifier = Modifier) {
    Box(
        modifier
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 12.dp),
    ) {
        Text(text, fontFamily = Outfit, fontWeight = FontWeight.SemiBold, fontSize = 15.sp, color = color)
    }
}

/** Rak knapp med tunn linje, eller fylld med textfärgen. */
@Composable
fun LineButton(text: String, onClick: () -> Unit, filled: Boolean = false) {
    val c = LocalFoto.current
    Box(
        Modifier
            .then(if (filled) Modifier.background(c.ink) else Modifier.border(1.dp, c.ink))
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 20.dp, vertical = 12.dp),
    ) {
        Text(text, fontFamily = Outfit, fontWeight = FontWeight.SemiBold, fontSize = 15.sp, color = if (filled) c.paper else c.ink)
    }
}

/** Raka strömbrytare: en ruta som glider, ingen pille. */
@Composable
fun Toggle(checked: Boolean, onCheckedChange: (Boolean) -> Unit) {
    val c = LocalFoto.current
    val x by animateFloatAsState(if (checked) 1f else 0f, tween(160), label = "toggle")
    Box(
        Modifier
            .size(width = 44.dp, height = 24.dp)
            .then(if (checked) Modifier.background(c.ink) else Modifier.border(1.dp, c.muted))
            .clickable(role = Role.Switch) { onCheckedChange(!checked) }
            .padding(3.dp),
    ) {
        Box(
            Modifier
                .offset(x = (20 * x).dp)
                .size(18.dp)
                .background(if (checked) c.paper else c.muted)
        )
    }
}

/** Val som ord på en rad: det valda i textfärg med en linje under, resten dämpat. */
@Composable
fun OptionRow(options: List<Pair<String, String>>, selected: String, onSelect: (String) -> Unit) {
    val c = LocalFoto.current
    Row(
        Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, bottom = 10.dp),
        horizontalArrangement = Arrangement.spacedBy(20.dp),
    ) {
        options.forEach { (id, name) ->
            val on = id == selected
            Column(
                Modifier
                    .clickable(role = Role.RadioButton) { onSelect(id) }
                    .padding(vertical = 6.dp),
            ) {
                Text(name, fontFamily = Outfit, fontWeight = if (on) FontWeight.SemiBold else FontWeight.Normal, fontSize = 16.sp, color = if (on) c.ink else c.muted)
                Spacer(Modifier.height(4.dp))
                Box(Modifier.width(if (on) 18.dp else 0.dp).height(1.5.dp).background(c.ink))
            }
        }
    }
}

/** Inställningsrad med tunn linje ovanför. */
@Composable
fun SettingRow(
    title: String,
    modifier: Modifier = Modifier,
    value: String? = null,
    onClick: (() -> Unit)? = null,
    onLongClick: (() -> Unit)? = null,
    trailing: @Composable (RowScope.() -> Unit)? = null,
) {
    val c = LocalFoto.current
    Column(modifier) {
        Box(Modifier.fillMaxWidth().padding(horizontal = 16.dp).height(1.dp).background(c.line))
        Row(
            Modifier
                .fillMaxWidth()
                .then(
                    if (onClick != null || onLongClick != null) Modifier.combinedClickable(onClick = { onClick?.invoke() }, onLongClick = onLongClick)
                    else Modifier
                )
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(Modifier.weight(1f)) {
                Text(title, fontFamily = Outfit, fontSize = 17.sp, color = c.ink)
                if (value != null) Small(value, maxLines = 2)
            }
            if (trailing != null) trailing()
        }
    }
}

@Composable
fun SectionTitle(text: String, modifier: Modifier = Modifier) {
    Small(text, color = LocalFoto.current.muted, modifier = modifier.padding(start = 16.dp, top = 28.dp, bottom = 8.dp), size = 14.sp)
}

// ---------------------------------------------------------------- Rubrikrader

/** Liten rad överst: tillbaka till vänster, små knappar till höger. Ingen ruta och ingen skugga. */
@Composable
fun TopRow(onBack: (() -> Unit)? = null, actions: @Composable RowScope.() -> Unit = {}) {
    Row(
        Modifier.fillMaxWidth().statusBarsPadding().height(52.dp).padding(horizontal = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (onBack != null) BackButton(onBack) else Spacer(Modifier.width(12.dp))
        Spacer(Modifier.weight(1f))
        actions()
    }
}

/** Rubrikrad med enorm titel och liten text bredvid. */
@Composable
fun ScreenHeader(title: String, sub: String? = null, onBack: (() -> Unit)? = null, actions: @Composable RowScope.() -> Unit = {}) {
    Column {
        TopRow(onBack, actions)
        Row(
            Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, bottom = 16.dp),
            verticalAlignment = Alignment.Bottom,
        ) {
            BigText(title, 44.sp, modifier = Modifier.weight(1f, fill = false))
            if (sub != null) {
                Spacer(Modifier.width(10.dp))
                Small(sub, color = LocalFoto.current.accent, modifier = Modifier.padding(bottom = 4.dp))
            }
        }
    }
}

@Composable
fun SelectionBar(
    count: Int,
    hiddenMode: Boolean,
    onClear: () -> Unit,
    onSelectAll: () -> Unit,
    onShare: (() -> Unit)?,
    onHide: () -> Unit,
) {
    Column {
        Row(
            Modifier.fillMaxWidth().statusBarsPadding().height(52.dp).padding(horizontal = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconAction(Icons.Outlined.Close, "Avbryt", onClear)
            Spacer(Modifier.weight(1f))
            IconAction(Icons.Outlined.SelectAll, "Markera alla", onSelectAll)
            if (onShare != null) IconAction(Icons.Outlined.Share, "Dela", onShare)
            IconAction(
                if (hiddenMode) Icons.Outlined.Visibility else Icons.Outlined.VisibilityOff,
                if (hiddenMode) "Visa igen" else "Dölj",
                onHide,
            )
        }
        Row(Modifier.padding(start = 16.dp, end = 16.dp, bottom = 16.dp), verticalAlignment = Alignment.Bottom) {
            BigNumber("$count", 44.sp)
            Spacer(Modifier.width(10.dp))
            Small("valda", modifier = Modifier.padding(bottom = 4.dp))
        }
    }
}

@Composable
fun FotoSnackbarHost(host: SnackbarHostState, modifier: Modifier = Modifier) {
    val c = LocalFoto.current
    SnackbarHost(host, modifier) { data ->
        Snackbar(
            data,
            shape = RectangleShape,
            containerColor = c.ink,
            contentColor = c.paper,
            actionColor = c.paper,
        )
    }
}

/**
 * Scaffold som byter till markeringsläge när bilder är markerade.
 * Sköter Dölj/Visa igen med Ångra och delning av bilder från mobilen.
 */
@Composable
fun SelectionScaffold(
    vm: GalleryViewModel,
    selection: Set<String>,
    onSelectionChange: (Set<String>) -> Unit,
    allKeys: () -> List<String>,
    topBar: @Composable () -> Unit,
    hiddenMode: Boolean = false,
    active: Boolean = true,
    bottomBar: @Composable () -> Unit = {},
    content: @Composable (PaddingValues) -> Unit,
) {
    val ctx = LocalContext.current
    val host = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    BackHandler(enabled = active && selection.isNotEmpty()) { onSelectionChange(emptySet()) }

    Scaffold(
        topBar = {
            if (selection.isNotEmpty()) {
                SelectionBar(
                    count = selection.size,
                    hiddenMode = hiddenMode,
                    onClear = { onSelectionChange(emptySet()) },
                    onSelectAll = { onSelectionChange(allKeys().toSet()) },
                    onShare = if (selection.all { it.startsWith("l:") }) {
                        { vm.share(ctx, selection) }
                    } else null,
                    onHide = {
                        val keys = selection
                        onSelectionChange(emptySet())
                        if (hiddenMode) vm.unhidePhotos(keys) else vm.hidePhotos(keys)
                        scope.launch {
                            host.currentSnackbarData?.dismiss()
                            val msg = if (hiddenMode) "${bilder(keys.size)} visas igen"
                            else if (keys.size == 1) "1 bild dold" else "${keys.size} bilder dolda"
                            val r = host.showSnackbar(msg, actionLabel = "Ångra", duration = SnackbarDuration.Short)
                            if (r == SnackbarResult.ActionPerformed) {
                                if (hiddenMode) vm.hidePhotos(keys) else vm.unhidePhotos(keys)
                            }
                        }
                    },
                )
            } else {
                topBar()
            }
        },
        bottomBar = bottomBar,
        snackbarHost = { FotoSnackbarHost(host) },
        containerColor = LocalFoto.current.paper,
        content = content,
    )
}

/** Tomt läge: stor rad, kort förklaring och en rak knapp. Ingen ikon. */
@Composable
fun CenterMessage(
    @Suppress("UNUSED_PARAMETER") icon: ImageVector?,
    title: String,
    text: String,
    modifier: Modifier = Modifier,
    action: Pair<String, () -> Unit>? = null,
    secondary: Pair<String, () -> Unit>? = null,
) {
    Box(modifier.fillMaxSize().padding(horizontal = 24.dp, vertical = 32.dp), contentAlignment = Alignment.CenterStart) {
        Column {
            CropMarks(Modifier.size(28.dp, 22.dp))
            Spacer(Modifier.height(18.dp))
            BigText(title, 34.sp, maxLines = 3)
            Spacer(Modifier.height(12.dp))
            Small(text, size = 16.sp, maxLines = 6)
            if (action != null) {
                Spacer(Modifier.height(24.dp))
                LineButton(action.first, action.second, filled = true)
            }
            if (secondary != null) {
                Spacer(Modifier.height(10.dp))
                LineButton(secondary.first, secondary.second)
            }
        }
    }
}

/** Raka dialoger på papperet. */
@Composable
fun FotoDialog(
    title: String,
    text: String,
    confirm: String,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
    dismiss: String? = "Avbryt",
) {
    val c = LocalFoto.current
    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RectangleShape,
        containerColor = c.paper,
        titleContentColor = c.ink,
        textContentColor = c.muted,
        title = { BigText(title, 28.sp, maxLines = 2) },
        text = { Small(text, size = 16.sp, maxLines = 8) },
        confirmButton = { TextAction(confirm, onConfirm) },
        dismissButton = { if (dismiss != null) TextAction(dismiss, onDismiss, color = c.muted) },
    )
}
