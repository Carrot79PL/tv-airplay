package io.github.jqssun.airplay.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.input.key.*
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.jqssun.airplay.Pref
import io.github.jqssun.airplay.Prefs
import io.github.jqssun.airplay.service.AirPlayService.ServerState
import io.github.jqssun.airplay.viewmodel.LocalNetworkAccess
import io.github.jqssun.airplay.viewmodel.MainViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private val PL = Locale("pl")

/** Waiting screen, or the music player when only sound is sent. */
@Composable
fun HomeScreen(viewModel: MainViewModel, onLocalNetwork: () -> Unit) {
    val state by viewModel.serverState.collectAsState()
    val connections by viewModel.connectionCount.collectAsState()
    val audioOnly by viewModel.audioOnly.collectAsState()
    val wallpaper by viewModel.pref(Prefs.WALLPAPER).collectAsState()
    val wall = rememberWall(wallpaper)
    val music = audioOnly && connections > 0 && state == ServerState.RUNNING
    var sheet by remember { mutableStateOf(false) }

    Box(Modifier.fillMaxSize().background(Color.Black)) {
        Crossfade(wall, animationSpec = tween(600), label = "wall") { w ->
            if (w != null) Image(w.image, null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
        }
        Crossfade(music, label = "mode") { m ->
            if (m) NowPlaying(viewModel) else Waiting(viewModel, wall, sheet, onLocalNetwork) { sheet = true }
        }
        AnimatedVisibility(
            sheet && !music,
            enter = slideInHorizontally(tween(260)) { it / 3 } + fadeIn(tween(200)),
            exit = slideOutHorizontally(tween(200)) { it / 3 } + fadeOut(tween(160)),
            modifier = Modifier.align(Alignment.CenterEnd)
        ) { SettingsSheet(viewModel, wall) { sheet = false } }
    }
}

@Composable
private fun Waiting(viewModel: MainViewModel, wall: Wall?, sheet: Boolean, onLocalNetwork: () -> Unit, openSettings: () -> Unit) {
    val state by viewModel.serverState.collectAsState()
    val network by viewModel.localNetwork.collectAsState()
    val connections by viewModel.connectionCount.collectAsState()
    val name by viewModel.pref(Prefs.SERVER_NAME).collectAsState()
    val blocked = state != ServerState.RUNNING && network != LocalNetworkAccess.GRANTED
    val first = remember { FocusRequester() }
    LaunchedEffect(sheet, state) { if (!sheet) first.requestFocusUntilLanded() }
    // a passing question from a sender is not a connection yet
    var joining by remember { mutableStateOf(false) }
    LaunchedEffect(connections > 0) { joining = false; if (connections > 0) { delay(700); joining = true } }

    Box(Modifier.fillMaxSize()) {
        Clock(Modifier.align(Alignment.TopCenter).padding(top = 58.dp))
        Column(
            Modifier.align(Alignment.BottomCenter).padding(bottom = 46.dp).width(500.dp).glass(wall?.glass).padding(24.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                AirTile(58.dp)
                Spacer(Modifier.width(18.dp))
                Column(Modifier.weight(1f)) {
                    Text(name, color = Color.White, fontSize = 23.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Spacer(Modifier.height(3.dp))
                    val (dot, label) = when {
                        blocked -> Color(0xFFFF9F0A) to "Brak dostępu do sieci domowej"
                        state == ServerState.ERROR -> Color(0xFFFF453A) to "Nie udało się uruchomić odbiornika"
                        state != ServerState.RUNNING -> Color(0xFF98989D) to "AirPlay wyłączony"
                        joining -> Color(0xFF0A84FF) to "Łączenie…"
                        else -> MacGreen to "Gotowy do połączenia"
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(Modifier.size(8.dp).background(dot, CircleShape))
                        Spacer(Modifier.width(8.dp))
                        Text(label, color = Soft, fontSize = 14.sp)
                    }
                }
            }
            if (state == ServerState.RUNNING) {
                Spacer(Modifier.height(18.dp))
                Hint(Icons.Rounded.LaptopMac, "Mac", "Centrum sterowania  ›  Klonowanie ekranu  ›  $name")
                Spacer(Modifier.height(8.dp))
                Hint(Icons.Rounded.PhoneIphone, "iPhone", "Centrum sterowania  ›  Klonowanie ekranu  ›  $name")
            }
            Spacer(Modifier.height(20.dp))
            Row(Modifier.focusProperties { canFocus = !sheet }, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                if (blocked) MacButton("Zezwól", Icons.Rounded.Wifi, onLocalNetwork, Modifier.focusRequester(first))
                else if (state != ServerState.RUNNING) MacButton("Włącz AirPlay", Icons.Rounded.PlayArrow, viewModel::startServer, Modifier.focusRequester(first))
                MacButton(
                    "Ustawienia", Icons.Rounded.Settings, openSettings,
                    if (state == ServerState.RUNNING) Modifier.focusRequester(first) else Modifier
                )
            }
        }
    }
}

@Composable
private fun Hint(icon: androidx.compose.ui.graphics.vector.ImageVector, who: String, how: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(icon, null, tint = Soft, modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(10.dp))
        Text(who, color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.Medium, modifier = Modifier.width(54.dp))
        Text(how, color = Soft, fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

@Composable
private fun Clock(modifier: Modifier) {
    var now by remember { mutableStateOf(Date()) }
    LaunchedEffect(Unit) { while (true) { now = Date(); delay(60_000 - System.currentTimeMillis() % 60_000 + 20) } }
    val soft = Shadow(Color(0x59000000), blurRadius = 14f)
    Column(modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            SimpleDateFormat("EEEE, d MMMM", PL).format(now).replaceFirstChar { it.uppercase(PL) },
            color = Color.White, style = TextStyle(fontFamily = Inter, fontSize = 20.sp, fontWeight = FontWeight.Medium, shadow = soft)
        )
        Text(
            SimpleDateFormat("HH:mm", PL).format(now),
            color = Color.White, style = TextStyle(fontFamily = Inter, fontSize = 104.sp, fontWeight = FontWeight.SemiBold, lineHeight = 112.sp, shadow = soft)
        )
    }
}

// ---- music

@Composable
private fun NowPlaying(viewModel: MainViewModel) {
    val track by viewModel.trackInfo.collectAsState()
    val cover = track.coverArt
    val back by produceState<androidx.compose.ui.graphics.ImageBitmap?>(null, cover) {
        value = cover?.let { withContext(Dispatchers.Default) { runCatching { glassOf(it, 0x66000000) }.getOrNull() } }
    }
    var position by remember { mutableLongStateOf(0L) }
    var duration by remember { mutableLongStateOf(0L) }
    var playing by remember { mutableStateOf(true) }
    LaunchedEffect(Unit) {
        while (true) {
            viewModel.dacpPlayer?.let {
                position = it.currentPosition.coerceAtLeast(0)
                duration = it.duration.coerceAtLeast(0)
                playing = it.playWhenReady
            }
            delay(500)
        }
    }
    val play = remember { FocusRequester() }
    LaunchedEffect(Unit) { play.requestFocusUntilLanded(30) }

    Box(Modifier.fillMaxSize().background(Color(0xFF17171A))) {
        Crossfade(back, animationSpec = tween(700), label = "cover") { b ->
            if (b != null) Image(b, null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop, filterQuality = FilterQuality.Low)
        }
        Row(Modifier.fillMaxSize().padding(horizontal = 74.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier.size(330.dp).shadow(26.dp, RoundedCornerShape(18.dp)).clip(RoundedCornerShape(18.dp)).background(Color(0xFF2C2C30)),
                contentAlignment = Alignment.Center
            ) {
                if (cover != null) Image(cover.asImageBitmap(), "Okładka", Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
                else Icon(Icons.Rounded.MusicNote, null, tint = Color(0x66FFFFFF), modifier = Modifier.size(110.dp))
            }
            Spacer(Modifier.width(52.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    track.title.ifEmpty { "Dźwięk przez AirPlay" }, color = Color.White, fontSize = 33.sp, lineHeight = 39.sp,
                    fontWeight = FontWeight.SemiBold, maxLines = 2, overflow = TextOverflow.Ellipsis
                )
                if (track.artist.isNotEmpty()) {
                    Spacer(Modifier.height(6.dp))
                    Text(track.artist, color = Color(0xD9FFFFFF), fontSize = 20.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                if (track.album.isNotEmpty()) {
                    Spacer(Modifier.height(2.dp))
                    Text(track.album, color = Color(0x99FFFFFF), fontSize = 16.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                if (duration > 0) {
                    Spacer(Modifier.height(30.dp))
                    Box(Modifier.fillMaxWidth().height(5.dp).clip(CircleShape).background(Color(0x40FFFFFF))) {
                        Box(Modifier.fillMaxWidth((position.toFloat() / duration).coerceIn(0f, 1f)).fillMaxHeight().background(Color.White, CircleShape))
                    }
                    Spacer(Modifier.height(8.dp))
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(formatVideoTime(position), color = Soft, fontSize = 13.sp)
                        Text("-" + formatVideoTime((duration - position).coerceAtLeast(0)), color = Soft, fontSize = 13.sp)
                    }
                }
                Spacer(Modifier.height(24.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(16.dp), verticalAlignment = Alignment.CenterVertically) {
                    MacRound(Icons.Rounded.SkipPrevious, "Poprzedni", 52.dp, { viewModel.dacpPlayer?.seekToPrevious() })
                    MacRound(
                        if (playing) Icons.Rounded.Pause else Icons.Rounded.PlayArrow, "Odtwórz lub wstrzymaj", 66.dp,
                        { viewModel.dacpPlayer?.let { p -> if (p.playWhenReady) p.pause() else p.play() }; playing = !playing },
                        Modifier.focusRequester(play)
                    )
                    MacRound(Icons.Rounded.SkipNext, "Następny", 52.dp, { viewModel.dacpPlayer?.seekToNext() })
                }
            }
        }
    }
}

// ---- the picture of the sender, over the whole screen

@Composable
fun Mirroring(viewModel: MainViewModel, video: @Composable () -> Unit, onPip: () -> Unit) {
    val resolution by viewModel.videoResolution.collectAsState()
    val sender by viewModel.senderName.collectAsState()
    val debug by viewModel.pref(Prefs.DEBUG_ENABLED).collectAsState()
    val info by viewModel.debugInfo.collectAsState()
    var bar by remember { mutableStateOf(false) }
    var tick by remember { mutableIntStateOf(0) }
    val root = remember { FocusRequester() }
    val first = remember { FocusRequester() }
    LaunchedEffect(bar, tick) { if (bar) { delay(6000); bar = false } }
    LaunchedEffect(bar) { (if (bar) first else root).requestFocusUntilLanded(20) }
    var hello by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { delay(900); hello = true; delay(3200); hello = false }
    BackHandler { bar = !bar }

    Box(
        Modifier.fillMaxSize().background(Color.Black)
            .onPreviewKeyEvent {
                if (it.type == KeyEventType.KeyDown) tick++
                if (!bar && (it.key == Key.DirectionCenter || it.key == Key.Enter || it.key == Key.NumPadEnter)) {
                    if (it.type == KeyEventType.KeyUp) bar = true // on release, so the same press cannot reach the buttons
                    true
                } else false
            }
            .focusRequester(root).focusable(!bar),
        contentAlignment = Alignment.Center
    ) {
        video()
        AnimatedVisibility(
            hello, Modifier.align(Alignment.TopCenter).padding(top = 26.dp),
            enter = slideInVertically(tween(320)) { -it } + fadeIn(tween(240)), exit = slideOutVertically(tween(260)) { -it } + fadeOut(tween(200))
        ) {
            Row(
                Modifier.glass(null, 26.dp, OverVideo, 0.dp).padding(start = 10.dp, end = 22.dp, top = 9.dp, bottom = 9.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                AirTile(34.dp)
                Spacer(Modifier.width(12.dp))
                Column {
                    Text(sender ?: "AirPlay", color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                    Text(if (resolution.isEmpty()) "Połączono" else "Połączono · ${resolution.replace("x", " × ")}", color = Soft, fontSize = 12.sp)
                }
            }
        }
        AnimatedVisibility(
            bar, Modifier.align(Alignment.BottomCenter).padding(bottom = 34.dp),
            enter = slideInVertically(tween(260)) { it / 2 } + fadeIn(tween(200)), exit = slideOutVertically(tween(200)) { it / 2 } + fadeOut(tween(160))
        ) {
            Row(Modifier.glass(null, 34.dp, OverVideo, 0.dp).padding(11.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                MacButton("Mały obraz", Icons.Rounded.PictureInPictureAlt, { bar = false; onPip() }, Modifier.focusRequester(first))
                MacButton("Rozłącz", Icons.Rounded.Close, { bar = false; viewModel.disconnect() })
            }
        }
        if (debug) DebugOverlay(info, Modifier.align(Alignment.TopStart).padding(16.dp))
    }
}

@Composable
fun PinPanel(pin: String, onDismiss: () -> Unit) {
    BackHandler(onBack = onDismiss)
    Box(Modifier.fillMaxSize().background(Color(0x66000000)), contentAlignment = Alignment.Center) {
        Column(Modifier.width(400.dp).glass(null).padding(30.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            AirTile(54.dp)
            Spacer(Modifier.height(16.dp))
            Text("Wpisz ten kod na swoim urządzeniu", color = Soft, fontSize = 15.sp, textAlign = TextAlign.Center)
            Spacer(Modifier.height(10.dp))
            Text(pin.toList().joinToString(" "), color = Color.White, fontSize = 58.sp, fontWeight = FontWeight.SemiBold)
        }
    }
}

// ---- settings

private enum class Page(val title: String) { MAIN("AirPlay"), NAME("Nazwa na liście"), MORE("Zaawansowane"), LOG("Dziennik") }

@Composable
private fun SettingsSheet(viewModel: MainViewModel, wall: Wall?, onClose: () -> Unit) {
    val stack = remember { mutableStateListOf(Page.MAIN) }
    val page = stack.last()
    val back = { if (stack.size > 1) stack.removeAt(stack.lastIndex) else onClose(); Unit }
    val open = { p: Page -> stack.add(p); Unit }
    BackHandler(onBack = back)
    Column(
        Modifier.padding(22.dp).width(400.dp).fillMaxHeight().glass(wall?.glass).padding(horizontal = 10.dp, vertical = 12.dp)
    ) {
        Text(
            if (page == Page.MAIN) page.title else "‹  ${page.title}", color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.SemiBold,
            modifier = Modifier.padding(start = 14.dp, top = 6.dp, bottom = 10.dp)
        )
        key(page) {
            val first = remember { FocusRequester() }
            LaunchedEffect(Unit) { first.requestFocusUntilLanded(20) }
            Column(Modifier.weight(1f).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                when (page) {
                    Page.MAIN -> MainPage(viewModel, first, open)
                    Page.NAME -> NamePage(viewModel, first, back)
                    Page.MORE -> MorePage(viewModel, first, open)
                    Page.LOG -> LogPage(viewModel, first)
                }
            }
        }
    }
}

@Composable
private fun Toggle(viewModel: MainViewModel, pref: Pref<Boolean>, title: String, note: String? = null, modifier: Modifier = Modifier) {
    val on by viewModel.pref(pref).collectAsState()
    MacRow(title, { viewModel.set(pref, !on) }, modifier, on = on, note = note)
}

/** OK steps to the next choice. */
@Composable
private fun <T : Any> Choice(viewModel: MainViewModel, pref: Pref<T>, title: String, options: List<Pair<T, String>>, note: String? = null, modifier: Modifier = Modifier) {
    val v by viewModel.pref(pref).collectAsState()
    val i = options.indexOfFirst { it.first == v }
    MacRow(title, { viewModel.set(pref, options[(i + 1) % options.size].first) }, modifier, value = options.getOrNull(i)?.second ?: v.toString(), note = note)
}

@Composable
private fun MainPage(viewModel: MainViewModel, first: FocusRequester, open: (Page) -> Unit) {
    val state by viewModel.serverState.collectAsState()
    val name by viewModel.pref(Prefs.SERVER_NAME).collectAsState()
    val running = state == ServerState.RUNNING
    MacRow("Odbiornik AirPlay", { if (running) viewModel.stopServer() else viewModel.startServer() }, Modifier.focusRequester(first), on = running)
    MacRow("Nazwa na liście", { open(Page.NAME) }, value = "$name  ›")
    Toggle(viewModel, Prefs.REQUIRE_PIN, "Wymagaj kodu PIN", "Kod pojawi się na telewizorze przy łączeniu")
    Toggle(viewModel, Prefs.LAUNCH_ON_CONNECT, "Otwieraj po połączeniu")
    Toggle(viewModel, Prefs.RETURN_ON_END, "Wracaj po rozłączeniu", "Do tego, co było wcześniej na ekranie")
    Toggle(viewModel, Prefs.BOOT_AUTO_START, "Uruchamiaj z telewizorem")
    Choice(viewModel, Prefs.RESOLUTION, "Rozdzielczość", listOf(Prefs.AUTO to "Automatyczna", "1920x1080" to "1080p", "3840x2160" to "4K"))
    Choice(viewModel, Prefs.MAX_FPS, "Płynność", listOf(60 to "60 kl./s", 30 to "30 kl./s"))
    val w by viewModel.pref(Prefs.WALLPAPER).collectAsState()
    MacRow("Tapeta", { viewModel.set(Prefs.WALLPAPER, (w + 1) % WALLS) }, value = "${w + 1} z $WALLS")
    MacRow("Zaawansowane", { open(Page.MORE) }, value = "›")
}

@Composable
private fun NamePage(viewModel: MainViewModel, first: FocusRequester, done: () -> Unit) {
    val name by viewModel.pref(Prefs.SERVER_NAME).collectAsState()
    listOf(Prefs.TV_NAME, "Salon", "Sypialnia", "Telewizor").distinct().forEachIndexed { i, n ->
        MacRow(n, { viewModel.set(Prefs.SERVER_NAME, n); done() }, if (i == 0) Modifier.focusRequester(first) else Modifier, value = if (n == name) "✓" else null)
    }
    var typing by remember { mutableStateOf(false) }
    if (!typing) MacRow("Własna nazwa…", { typing = true })
    else {
        var text by remember { mutableStateOf(name) }
        val field = remember { FocusRequester() }
        LaunchedEffect(Unit) { field.requestFocusUntilLanded(20) }
        BasicTextField(
            text, { text = it.take(40) }, Modifier.fillMaxWidth().padding(4.dp).background(Color(0x33FFFFFF), RoundedCornerShape(12.dp)).padding(14.dp).focusRequester(field),
            singleLine = true, textStyle = TextStyle(color = Color.White, fontSize = 15.sp, fontFamily = Inter), cursorBrush = SolidColor(Color.White),
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
            keyboardActions = KeyboardActions(onDone = { if (text.isNotBlank()) viewModel.set(Prefs.SERVER_NAME, text.trim()); done() })
        )
    }
}

@Composable
private fun MorePage(viewModel: MainViewModel, first: FocusRequester, open: (Page) -> Unit) {
    Choice(viewModel, Prefs.H265, "Kodek HEVC", listOf(Prefs.AUTO to "Automatycznie", Prefs.ON to "Tak", Prefs.OFF to "Nie"), "Potrzebny do obrazu 4K", Modifier.focusRequester(first))
    Toggle(viewModel, Prefs.LOW_LATENCY, "Małe opóźnienie obrazu", "Szybciej, ale może rwać na słabszym telewizorze")
    Toggle(viewModel, Prefs.KEY_ALLOW_FRAME_DROP, "Pomijaj spóźnione klatki")
    Toggle(viewModel, Prefs.ENFORCE_SDR, "Zawsze zwykłe kolory (SDR)")
    Toggle(viewModel, Prefs.AUDIO_AUTO_BUFFER, "Automatyczny bufor dźwięku")
    Choice(viewModel, Prefs.AUDIO_ADAPTIVE_STEP, "Dźwięk", listOf(0 to "Najszybszy", 1 to "Szybki", 2 to "Pośredni", 3 to "Stabilny", 4 to "Najstabilniejszy"), "Stabilniejszy znaczy większe opóźnienie")
    Toggle(viewModel, Prefs.SYNC_CLIENT_VOLUME, "Głośność z Maca lub iPhone'a")
    Toggle(viewModel, Prefs.OVERSCANNED, "Pomniejsz obraz do krawędzi")
    Toggle(viewModel, Prefs.KEEP_SCREEN_ON, "Nie wygaszaj podczas połączenia")
    Toggle(viewModel, Prefs.DEBUG_ENABLED, "Statystyki na ekranie")
    MacRow("Dziennik", { open(Page.LOG) }, value = "›")
}

@Composable
private fun LogPage(viewModel: MainViewModel, first: FocusRequester) {
    val logs by viewModel.logs.collectAsState()
    MacRow("Wyczyść", viewModel::clearLogs, Modifier.focusRequester(first))
    logs.takeLast(200).asReversed().chunked(8).forEach { part ->
        Pressable({}, Modifier.fillMaxWidth()) { ink ->
            Text(part.joinToString("\n"), color = ink.copy(alpha = 0.75f), fontSize = 10.sp, lineHeight = 14.sp, modifier = Modifier.padding(12.dp, 8.dp))
        }
    }
}
