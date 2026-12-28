package com.adel.subha.ui

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.automirrored.filled.Undo
import androidx.compose.material.icons.outlined.BookmarkAdd
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.TextButton
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.layout.heightIn
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material.icons.filled.VolumeOff
import androidx.compose.material.icons.filled.MicNone
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.adel.subha.audio.VoiceCounter
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material.icons.automirrored.filled.VolumeDown
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.adel.subha.audio.Feedback
import com.adel.subha.data.AppState
import com.adel.subha.data.Dhikr
import com.adel.subha.data.Tick
import com.adel.subha.data.ar
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.abs

@Composable
fun MainScreen(state: AppState, fb: Feedback, onAdhkar: () -> Unit, onBeads: () -> Unit, onSettings: () -> Unit) {
    val snackbar = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val edge = edgeColor(state.background)
    val controllers = remember { mutableMapOf<Long, StrandController>() }
    val tipTargets = remember { TipTargets() }
    // زرّا الصوت أثناء ظهور الشاشة الرئيسية: إسقاط خرزة بحركتها
    DisposableEffect(Unit) {
        com.adel.subha.keys.VolumeKeys.onKey = { controllers[state.currentId]?.tap() }
        onDispose { com.adel.subha.keys.VolumeKeys.onKey = null }
    }
    val haptic = LocalHapticFeedback.current

    fun doReset() { state.reset() }

    // ───── العدّ بالصوت ─────
    var listening by remember { mutableStateOf(false) }
    var level by remember { mutableFloatStateOf(0f) }
    val reject = remember { Animatable(0f) }
    var enrollFor by remember { mutableStateOf<Dhikr?>(null) }
    val voice = remember {
        VoiceCounter(
            onUtterance = { controllers[state.currentId]?.tap() },
            onLevel = { level = it },
            onReject = { scope.launch { reject.snapTo(1f); reject.animateTo(0f, tween(600)) } },
        )
    }
    LaunchedEffect(state.voiceSensitivity) { voice.sensitivity = state.voiceSensitivity }
    LaunchedEffect(state.matchStrict) { voice.strict = state.strictValue }
    val context = LocalContext.current

    fun startListening() {
        if (!state.voices.has(state.currentId)) { enrollFor = state.current; return }
        voice.start(scope); listening = true
        scope.launch { snackbar.currentSnackbarData?.dismiss(); snackbar.showSnackbar("قل الذكر، وتسقط خرزة مع كل مرة يطابق فيها بصمتك") }
    }
    // بصمة الذكر الحالي وبصمات غيره (للمفاضلة)
    LaunchedEffect(state.currentId, state.voiceRev) {
        val id = state.currentId
        val ids = state.adhkar.map { it.id }
        val (cur, others) = withContext(Dispatchers.IO) {
            state.voices.get(id) to ids.filter { it != id }.mapNotNull { state.voices.get(it) }
        }
        voice.model = cur
        voice.others = others
        if (listening && cur == null) {
            voice.stop(); listening = false
            snackbar.currentSnackbarData?.dismiss()
            val r = snackbar.showSnackbar("لم تُسجَّل بصمة هذا الذكر بعد", actionLabel = "سجّلها")
            if (r == SnackbarResult.ActionPerformed) enrollFor = state.current
        }
    }
    val askMic = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { ok ->
        if (ok) startListening()
        else scope.launch { snackbar.showSnackbar("العدّ بالصوت يحتاج إذن الميكروفون") }
    }
    fun toggleVoice() {
        if (listening) { voice.stop(); listening = false; return }
        if (ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED) startListening()
        else askMic.launch(Manifest.permission.RECORD_AUDIO)
    }
    // فضل الذكر وتعديله
    var fadlFor by remember { mutableStateOf<Dhikr?>(null) }
    var showSaved by remember { mutableStateOf(false) }
    if (showSaved) SavedDialog(
        state,
        onSave = {
            val s = state.saveCurrent()
            showSaved = false
            scope.launch {
                snackbar.currentSnackbarData?.dismiss()
                snackbar.showSnackbar(if (s != null) "حُفظ: ${state.current.text} — ${s.count.ar()}" else "لا عدد لحفظه بعد")
            }
        },
        onResume = { s -> state.resume(s); showSaved = false },
        onDismiss = { showSaved = false },
    )
    var editFor by remember { mutableStateOf<Dhikr?>(null) }
    fadlFor?.let { d -> FadlDialog(state.adhkar.firstOrNull { it.id == d.id } ?: d, onDismiss = { fadlFor = null }, onEdit = { fadlFor = null; editFor = d }) }
    editFor?.let { d -> DhikrDialog(state.adhkar.firstOrNull { it.id == d.id } ?: d, state, onDismiss = { editFor = null }) }

    enrollFor?.let { d ->
        EnrollDialog(state, d) { saved ->
            enrollFor = null
            if (saved && d.id == state.currentId) {
                scope.launch {
                    voice.model = withContext(Dispatchers.IO) { state.voices.get(d.id) }
                    voice.start(scope); listening = true
                }
            }
        }
    }
    // يتوقف الاستماع إذا خرجتَ من الشاشة أو من التطبيق
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    DisposableEffect(lifecycle) {
        val obs = LifecycleEventObserver { _, e -> if (e == Lifecycle.Event.ON_STOP) { voice.stop(); listening = false } }
        lifecycle.addObserver(obs)
        onDispose { lifecycle.removeObserver(obs); voice.stop() }
    }

    ProvideTipTargets(tipTargets) {
    RoyalBackground(state.background) {
        AnimatedContent(
            targetState = state.currentId,
            transitionSpec = { fadeIn(tween(450)) togetherWith fadeOut(tween(300)) },
            label = "dhikr",
        ) { id ->
            val d = state.adhkar.firstOrNull { it.id == id } ?: return@AnimatedContent
            val art = rememberBeadArt(beadStyle(d.bead))
            val controller = remember(id) { controllers.getOrPut(id) { StrandController() } }
            Box(Modifier.fillMaxSize()) {
            Row(Modifier.fillMaxSize()) {
                // الخرز على اليمين (أول عنصر في الاتجاه من اليمين لليسار)
                BeadStrand(
                    art = art,
                    count = d.count,
                    bg = edge,
                    onDrop = {
                        val cur = state.current
                        if (state.autoNext && state.adhkar.size > 1 && cur.target > 0 && cur.count >= cur.target) {
                            // اكتمل الذكر واستمر المسبِّح: انتقل فورًا واحسبها للذكر التالي
                            state.goNext()
                            state.tick()
                        } else if (state.tick() == Tick.REACHED) {
                            val reachedId = state.currentId
                            scope.launch {
                                delay(380)
                                if (state.vibrate) fb.reached()
                                if (state.sound) fb.done()
                                if (state.autoNext && state.adhkar.size > 1) {
                                    delay(700)
                                    if (state.currentId == reachedId) state.goNext()
                                }
                            }
                        }
                    },
                    onLand = {
                        if (state.sound) fb.clack()
                        if (state.vibrate) fb.tick()
                    },
                    onTap = onBeads,
                    modifier = Modifier.fillMaxHeight().fillMaxWidth(0.40f).tipTarget("strand"),
                    controller = controller,
                    sway = state.sway,
                )
                DhikrPanel(
                    state, d, art.style.accent,
                    onAdhkar = {
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        onAdhkar()
                    },
                    onFadl = { fadlFor = d },
                    onHint = {
                        scope.launch {
                            snackbar.currentSnackbarData?.dismiss()
                            snackbar.showSnackbar("اضغط مطولًا لقائمة الأذكار، وانقر نقرتين لفضل الذكر")
                        }
                    },
                    modifier = Modifier.weight(1f).fillMaxHeight(),
                )
            }
            // زر النقر الكبير بلون الخرز في الزاوية اليسرى السفلى
            TapButton(
                art.style.id,
                art.style.button,
                count = state.current.count,
                onTap = { controller.tap() },
                onLongPress = {
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    doReset()
                },
                modifier = Modifier.align(Alignment.BottomEnd).windowInsetsPadding(WindowInsets.safeDrawing).padding(end = 26.dp, bottom = 62.dp).tipTarget("tap"),
            )
            // زر الميكروفون بجوار زر النقر
            MicButton(
                on = listening, level = level, reject = reject.value, color = art.style.button,
                onClick = { toggleVoice() },
                modifier = Modifier.align(Alignment.BottomEnd).windowInsetsPadding(WindowInsets.safeDrawing).padding(end = 150.dp, bottom = 60.dp).tipTarget("mic"),
            )
            // زر حفظ موضع الوقوف واستئنافه، في الطرف الأيسر فوق زر العدّ
            SaveButton(
                color = art.style.button,
                badge = state.saved.size,
                onClick = { showSaved = true },
                modifier = Modifier.align(Alignment.BottomEnd).windowInsetsPadding(WindowInsets.safeDrawing).padding(end = 18.dp, bottom = 205.dp).tipTarget("save"),
            )
            // زر التراجع فوق الميكروفون، والاثنان بجانب زر العدّ الكبير
            UndoButton(
                color = art.style.button,
                onClick = { if (state.undo()) haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove) },
                modifier = Modifier.align(Alignment.BottomEnd).windowInsetsPadding(WindowInsets.safeDrawing).padding(end = 150.dp, bottom = 120.dp).tipTarget("undo"),
            )
            }
        }

        // أزرار صغيرة في الزاوية اليسرى العليا
        Row(Modifier.align(Alignment.TopEnd).windowInsetsPadding(WindowInsets.safeDrawing).padding(4.dp)) {
            // زر تشغيل العدّ بزرَّي الصوت وإيقافه مباشرة
            val kctx = LocalContext.current
            val askN = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { _ ->
                state.changeVolumeKeys(true); com.adel.subha.keys.VolumeKeys.start(kctx)
                scope.launch { snackbar.currentSnackbarData?.dismiss(); snackbar.showSnackbar("العدّ بزرَّي الصوت: مفعَّل") }
            }
            IconButton(onClick = {
                if (state.volumeKeys) {
                    state.changeVolumeKeys(false); com.adel.subha.keys.VolumeKeys.stop(kctx)
                    scope.launch { snackbar.currentSnackbarData?.dismiss(); snackbar.showSnackbar("العدّ بزرَّي الصوت: متوقف") }
                } else if (android.os.Build.VERSION.SDK_INT >= 33 &&
                    ContextCompat.checkSelfPermission(kctx, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
                ) askN.launch(Manifest.permission.POST_NOTIFICATIONS)
                else {
                    state.changeVolumeKeys(true); com.adel.subha.keys.VolumeKeys.start(kctx)
                    scope.launch { snackbar.currentSnackbarData?.dismiss(); snackbar.showSnackbar("العدّ بزرَّي الصوت: مفعَّل") }
                }
            }, modifier = Modifier.tipTarget("keys")) {
                Icon(
                    if (state.volumeKeys) Icons.Default.VolumeUp else Icons.Default.VolumeOff,
                    contentDescription = if (state.volumeKeys) "إيقاف العدّ بزرَّي الصوت" else "تشغيل العدّ بزرَّي الصوت",
                    tint = if (state.volumeKeys) Gold else Cream.copy(alpha = 0.5f),
                )
            }
            IconButton(onClick = { doReset() }, modifier = Modifier.tipTarget("reset")) {
                Icon(Icons.Default.Refresh, contentDescription = "إعادة", tint = Cream.copy(alpha = 0.5f))
            }
            IconButton(onClick = onSettings, modifier = Modifier.tipTarget("settings")) { Icon(Icons.Outlined.Settings, contentDescription = "الإعدادات", tint = Cream.copy(alpha = 0.5f)) }
        }
        // شريط الصوت الشفاف أسفل الشاشة
        Row(
            Modifier.align(Alignment.BottomEnd).fillMaxWidth(0.60f)
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(start = 6.dp, end = 14.dp, bottom = 2.dp)
                .tipTarget("volume"),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(Icons.AutoMirrored.Filled.VolumeDown, contentDescription = null, tint = Cream.copy(alpha = 0.35f), modifier = Modifier.size(20.dp))
            Slider(
                value = state.volume,
                onValueChange = { state.changeVolume(it) },
                onValueChangeFinished = { if (state.sound) fb.clack() },
                modifier = Modifier.weight(1f).height(36.dp).semantics { contentDescription = "مستوى الصوت" },
                colors = SliderDefaults.colors(
                    thumbColor = Cream.copy(alpha = 0.75f),
                    activeTrackColor = Cream.copy(alpha = 0.32f),
                    inactiveTrackColor = Cream.copy(alpha = 0.10f),
                ),
            )
            Icon(Icons.AutoMirrored.Filled.VolumeUp, contentDescription = null, tint = Cream.copy(alpha = 0.35f), modifier = Modifier.size(20.dp))
        }
        SnackbarHost(snackbar, Modifier.align(Alignment.BottomCenter).windowInsetsPadding(WindowInsets.safeDrawing))

        // جولة التلميحات (أول مرة، وحتى يختار المستخدم ألّا تظهر)
        if (state.tipsPending) {
            var ready by remember { mutableStateOf(false) }
            LaunchedEffect(Unit) { delay(700); ready = true }
            if (ready) TipsOverlay(MAIN_TIPS, tipTargets) { never -> state.closeTips(never) }
        }
    }
    }
}

@Composable
private fun DhikrPanel(
    state: AppState, d: Dhikr, accent: Color,
    onAdhkar: () -> Unit, onFadl: () -> Unit, onHint: () -> Unit, modifier: Modifier,
) {
    val density = LocalDensity.current
    val done = d.target > 0 && d.count >= d.target
    val pop = remember { Animatable(1f) }
    LaunchedEffect(d.count) {
        if (d.count > 0) {
            pop.snapTo(1.06f)
            pop.animateTo(1f, spring(dampingRatio = Spring.DampingRatioMediumBouncy))
        }
    }

    Column(
        modifier
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(start = 4.dp, end = 20.dp)
            .pointerInput(d.id) {
                // سحب أفقي للتنقل بين الأذكار
                var acc = 0f
                detectHorizontalDragGestures(
                    onDragStart = { acc = 0f },
                    onDragEnd = {
                        val lim = with(density) { 70.dp.toPx() }
                        if (abs(acc) > lim) state.browse(if (acc < 0) 1 else -1)
                    },
                ) { ch, dx -> ch.consume(); acc += dx }
            },
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Spacer(Modifier.weight(0.7f))
        val fs = when {
            d.text.length <= 16 -> 42.sp
            d.text.length <= 30 -> 35.sp
            d.text.length <= 70 -> 28.sp
            else -> 23.sp
        }
        Column(
            // ضغطة مطولة: قائمة الأذكار · نقرتان: فضل الذكر · نقرة: تلميح
            Modifier.tipTarget("dhikr").combinedClickable(
                interactionSource = remember { MutableInteractionSource() }, indication = null,
                onClick = onHint, onDoubleClick = onFadl, onLongClick = onAdhkar,
            ),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(d.text, color = Cream, fontSize = fs, lineHeight = fs * 1.5f, textAlign = TextAlign.Center, fontWeight = FontWeight.Medium)
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(top = 2.dp)) {
                Text("مطوّلًا: الأذكار · نقرتان: الفضل", color = Cream.copy(alpha = 0.4f), style = MaterialTheme.typography.bodyMedium)
            }
        }
        Spacer(Modifier.height(18.dp))
        // حلقة بلون الخرز تمتلئ مع العدّ (وبلا حد: تمتلئ كل ٣٣ ثم تبدأ من جديد)
        val goal = if (d.target > 0) (d.count.toFloat() / d.target).coerceIn(0f, 1f)
            else if (d.count == 0) 0f else ((d.count - 1) % 33 + 1) / 33f
        val ring by animateFloatAsState(goal, tween(260), label = "ring")
        Box(Modifier.tipTarget("count").size(186.dp), contentAlignment = Alignment.Center) {
            Canvas(Modifier.fillMaxSize()) {
                val sw = 10.dp.toPx()
                val tl = Offset(sw / 2, sw / 2)
                val sz = Size(size.width - sw, size.height - sw)
                drawArc(accent.copy(alpha = 0.16f), 0f, 360f, false, topLeft = tl, size = sz, style = Stroke(sw))
                if (ring > 0f) drawArc(accent, -90f, 360f * ring, false, topLeft = tl, size = sz, style = Stroke(sw, cap = StrokeCap.Round))
            }
            Text(
                d.count.ar(),
                color = if (done) accent else Cream,
                fontSize = when { d.count < 100 -> 96.sp; d.count < 1000 -> 74.sp; else -> 56.sp },
                lineHeight = 100.sp,
                modifier = Modifier.scale(pop.value),
            )
        }
        // سؤال الزيادة على العدد: نقرة تفتح الفائدة
        var faida by remember { mutableStateOf(false) }
        Text(
            "هل يُزاد على القدر المحدد في الأذكار؟",
            color = accent.copy(alpha = 0.85f), fontSize = 15.sp, textAlign = TextAlign.Center, maxLines = 2,
            textDecoration = androidx.compose.ui.text.style.TextDecoration.Underline,
            modifier = Modifier.padding(top = 6.dp).clip(RoundedCornerShape(8.dp)).clickable { faida = true }.padding(horizontal = 6.dp, vertical = 4.dp).tipTarget("faida"),
        )
        if (faida) FaidaDialog { faida = false }
        Spacer(Modifier.height(2.dp))
        Text(
            if (d.target > 0) "من ${d.target.ar()}" else "بلا حد",
            color = Cream.copy(alpha = 0.5f), style = MaterialTheme.typography.titleMedium, letterSpacing = 2.sp,
        )
        Spacer(Modifier.height(12.dp))
        Diamonds(
            filled = if (d.target > 0) (d.count * 3 / d.target).coerceIn(0, 3) else (d.count / 33) % 4,
            color = accent,
        )
        Spacer(Modifier.height(12.dp))
        val today = state.todayOf(d)
        Text(
            when {
                done && d.target == 100 -> "مئةٌ اليوم"
                done -> "اكتمل الورد"
                else -> "اليوم: ${today.ar()}"
            },
            color = if (done) accent else Cream.copy(alpha = 0.4f),
            style = MaterialTheme.typography.titleMedium, letterSpacing = 1.sp,
        )
        Spacer(Modifier.weight(1f))
        Spacer(Modifier.height(176.dp)) // مكان زر النقر وشريط الصوت
    }
}

@Composable
private fun Diamonds(filled: Int, color: Color) {
    Canvas(Modifier.size(width = 66.dp, height = 14.dp)) {
        val r = size.height / 2.2f
        for (k in 0 until 3) {
            // من اليمين إلى اليسار
            val cx = size.width - (size.width / 6f) * (2 * k + 1)
            val c = Offset(cx, size.height / 2)
            val p = Path().apply {
                moveTo(c.x, c.y - r); lineTo(c.x + r * 0.8f, c.y); lineTo(c.x, c.y + r); lineTo(c.x - r * 0.8f, c.y); close()
            }
            if (k < filled) drawPath(p, color) else drawPath(p, color.copy(alpha = 0.6f), style = Stroke(1.dp.toPx()))
        }
    }
}

/** صور دوران خرزة زر العدّ: شريط من SPIN_FRAMES لقطة مربعة لكل نوع خرز (spin_<النوع>.webp). */
private const val SPIN_FRAMES = 16
private val spinCache = HashMap<String, ImageBitmap?>()

@Composable
private fun rememberSpin(styleId: String): ImageBitmap? {
    val ctx = LocalContext.current
    return remember(styleId) {
        spinCache.getOrPut(styleId) {
            val id = ctx.resources.getIdentifier("spin_$styleId", "drawable", ctx.packageName)
            if (id == 0) null else runCatching {
                android.graphics.BitmapFactory.decodeResource(ctx.resources, id, android.graphics.BitmapFactory.Options().apply { inScaled = false }).asImageBitmap()
            }.getOrNull()
        }
    }
}

/** زر العدّ: خرزة بشكل الخرز المختار. النقر يعدّ ويديرها قليلًا، والسحب أفقيًّا يديرها بيدك، والضغط المطوّل يصفّر. */
@Composable
private fun TapButton(styleId: String, color: Color, count: Int, onTap: () -> Unit, onLongPress: () -> Unit, modifier: Modifier = Modifier) {
    val press = remember { Animatable(1f) }
    val spin = remember { Animatable(0f) }          // بوحدة اللقطات
    val scope = rememberCoroutineScope()
    val tapCb by rememberUpdatedState(onTap)
    val longCb by rememberUpdatedState(onLongPress)
    val strip = rememberSpin(styleId)
    // كل زيادة في العدد (بالنقر أو بالخرز أو بالصوت أو بأزرار الصوت) تدير الخرزة ثُمن دورة
    var lastCount by remember { mutableStateOf(count) }
    LaunchedEffect(count) {
        if (count > lastCount) spin.animateTo(spin.targetValue + SPIN_FRAMES / 8f, tween(260))
        lastCount = count
    }
    Box(
        modifier
            .size(118.dp)
            .scale(press.value)
            .pointerInput(Unit) {
                var vel = 0f
                var lastT = 0L
                detectHorizontalDragGestures(
                    onDragStart = { scope.launch { spin.stop() }; vel = 0f; lastT = System.nanoTime() },
                    onDragEnd = {
                        val v = vel
                        scope.launch { spin.animateDecay(v, androidx.compose.animation.core.exponentialDecay(frictionMultiplier = 1.6f)) }
                    },
                ) { change, dx ->
                    change.consume()
                    val df = -dx / size.width * SPIN_FRAMES * 0.5f          // عرض الزر كله = نصف دورة
                    val now = System.nanoTime()
                    val dt = ((now - lastT) / 1e9f).coerceAtLeast(0.004f)
                    vel = 0.6f * vel + 0.4f * (df / dt)
                    lastT = now
                    scope.launch { spin.snapTo(spin.value + df) }
                }
            }
            .pointerInput(Unit) {
                detectTapGestures(
                    onPress = {
                        scope.launch { press.animateTo(0.9f, tween(70)) }
                        tryAwaitRelease()
                        scope.launch { press.animateTo(1f, spring(dampingRatio = Spring.DampingRatioMediumBouncy)) }
                    },
                    onTap = { tapCb() },
                    onLongPress = { longCb() },
                )
            }
            .semantics { contentDescription = "تسبيحة (اضغط مطولًا للتصفير، واسحب أفقيًّا لتديرها)" },
    ) {
        Canvas(Modifier.fillMaxSize()) {
            // ظل ناعم تحت الخرزة
            drawOval(
                Brush.radialGradient(listOf(Color.Black.copy(alpha = 0.55f), Color.Transparent), center = Offset(size.width / 2, size.height * 0.93f), radius = size.width * 0.42f),
                topLeft = Offset(size.width * 0.12f, size.height * 0.84f), size = Size(size.width * 0.76f, size.height * 0.16f),
            )
            val img = strip
            if (img == null) {
                drawCircle(Brush.radialGradient(listOf(lerp(color, Color.White, 0.45f), color, lerp(color, Color.Black, 0.55f)), center = Offset(size.width * 0.35f, size.height * 0.3f), radius = size.width * 0.9f))
            } else {
                val fs = img.height
                val f = ((kotlin.math.floor(spin.value).toInt() % SPIN_FRAMES) + SPIN_FRAMES) % SPIN_FRAMES
                drawImage(
                    img,
                    srcOffset = IntOffset(f * fs, 0), srcSize = IntSize(fs, fs),
                    dstOffset = IntOffset(0, 0), dstSize = IntSize(size.width.toInt(), size.height.toInt()),
                    filterQuality = FilterQuality.High,
                )
            }
        }
    }
}

@Composable
private fun MicButton(on: Boolean, level: Float, reject: Float, color: Color, onClick: () -> Unit, modifier: Modifier = Modifier) {
    Box(modifier.size(56.dp), contentAlignment = Alignment.Center) {
        if (on) {
            // حلقة تنبض مع مستوى الصوت، وتومض رمادية إذا سُمع كلام لا يطابق الذكر
            Canvas(Modifier.fillMaxSize()) {
                drawCircle(color.copy(alpha = 0.25f + 0.5f * level), radius = size.minDimension / 2 * (0.78f + 0.22f * level))
                if (reject > 0f) drawCircle(Color(0xFF9E9E9E).copy(alpha = 0.8f * reject), radius = size.minDimension / 2, style = Stroke(3.dp.toPx()))
            }
        }
        Box(
            Modifier.size(46.dp).clip(CircleShape)
                .background(if (on) color else Color.White.copy(alpha = 0.07f))
                .border(1.dp, color.copy(alpha = if (on) 0.9f else 0.5f), CircleShape)
                .clickable(onClick = onClick)
                .semantics { contentDescription = if (on) "إيقاف العدّ بالصوت" else "العدّ بالصوت" },
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                if (on) Icons.Default.Mic else Icons.Default.MicNone, contentDescription = null,
                tint = if (on) lerp(color, Color.Black, 0.65f) else Cream.copy(alpha = 0.7f),
                modifier = Modifier.size(24.dp),
            )
        }
    }
}

@Composable
private fun UndoButton(color: Color, onClick: () -> Unit, modifier: Modifier = Modifier) {
    Box(modifier.size(56.dp), contentAlignment = Alignment.Center) {
        Box(
            Modifier.size(46.dp).clip(CircleShape)
                .background(Color.White.copy(alpha = 0.07f))
                .border(1.dp, color.copy(alpha = 0.5f), CircleShape)
                .clickable(onClick = onClick)
                .semantics { contentDescription = "تراجع" },
            contentAlignment = Alignment.Center,
        ) {
            Icon(Icons.AutoMirrored.Filled.Undo, contentDescription = null, tint = Cream.copy(alpha = 0.7f), modifier = Modifier.size(24.dp))
        }
    }
}

@Composable
private fun SaveButton(color: Color, badge: Int, onClick: () -> Unit, modifier: Modifier = Modifier) {
    Box(modifier.size(60.dp), contentAlignment = Alignment.Center) {
        Box(
            Modifier.size(50.dp).clip(CircleShape)
                .background(Color.White.copy(alpha = 0.07f))
                .border(1.dp, color.copy(alpha = 0.5f), CircleShape)
                .clickable(onClick = onClick)
                .semantics { contentDescription = "حفظ العدد" },
            contentAlignment = Alignment.Center,
        ) {
            Icon(Icons.Outlined.BookmarkAdd, contentDescription = null, tint = Cream.copy(alpha = 0.75f), modifier = Modifier.size(26.dp))
        }
        if (badge > 0) Box(
            Modifier.align(Alignment.TopStart).size(20.dp).clip(CircleShape).background(color),
            contentAlignment = Alignment.Center,
        ) { Text(badge.ar(), color = Color.Black, fontSize = 12.sp, fontWeight = FontWeight.Bold) }
    }
}

/** نافذة المحفوظات: حفظ الذكر الحالي وعدده، وقائمة ما حُفظ للاستئناف منه. */
@Composable
private fun SavedDialog(state: AppState, onSave: () -> Unit, onResume: (AppState.Saved) -> Unit, onDismiss: () -> Unit) {
    val cur = state.current
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("مواضع الوقوف", color = Gold, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                IconButton(onClick = onDismiss) { Icon(Icons.Filled.Close, contentDescription = "إغلاق", tint = Cream.copy(alpha = 0.6f)) }
            }
        },
        text = {
            Column {
                Box(
                    Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp))
                        .background(Gold.copy(alpha = if (cur.count > 0) 0.18f else 0.06f))
                        .border(1.dp, Gold.copy(alpha = 0.5f), RoundedCornerShape(14.dp))
                        .clickable(enabled = cur.count > 0, onClick = onSave)
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                ) {
                    Column {
                        Text(if (cur.count > 0) "احفظ ما وصلتَ إليه" else "لم تبدأ العدّ في هذا الذكر بعد", color = Gold, fontWeight = FontWeight.Bold)
                        Text("${cur.text} — ${cur.count.ar()}", color = Cream, maxLines = 2)
                    }
                }
                Spacer(Modifier.height(14.dp))
                if (state.saved.isEmpty()) {
                    Text("لا مواضع محفوظة. احفظ عددك إذا توقفت، ثم ارجع إليه من هنا.", color = Cream.copy(alpha = 0.6f), textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
                } else {
                    Text("اضغط ذكرًا لتكمل من حيث توقفت:", color = Cream.copy(alpha = 0.7f))
                    Spacer(Modifier.height(6.dp))
                    LazyColumn(Modifier.heightIn(max = 320.dp)) {
                        items(state.saved, key = { it.id }) { s ->
                            val d = state.adhkar.firstOrNull { it.id == s.id } ?: return@items
                            Row(
                                Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp)).clickable { onResume(s) }.padding(vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Column(Modifier.weight(1f)) {
                                    Text(d.text, color = Cream, maxLines = 2)
                                    Text(savedWhen(s.at), color = Cream.copy(alpha = 0.45f), fontSize = 13.sp)
                                }
                                Text(s.count.ar(), color = Gold, fontWeight = FontWeight.Bold, fontSize = 22.sp, modifier = Modifier.padding(horizontal = 8.dp))
                                IconButton(onClick = { state.removeSaved(s) }) { Icon(Icons.Filled.Close, contentDescription = "حذف", tint = Cream.copy(alpha = 0.4f), modifier = Modifier.size(18.dp)) }
                            }
                            HorizontalDivider(color = Gold.copy(alpha = 0.15f))
                        }
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("إغلاق") } },
    )
}

private fun savedWhen(at: Long): String {
    val z = java.time.ZoneId.systemDefault()
    val t = java.time.Instant.ofEpochMilli(at).atZone(z)
    val days = java.time.LocalDate.now(z).toEpochDay() - t.toLocalDate().toEpochDay()
    val hm = "${t.hour.ar()}:${t.minute.toString().padStart(2, '0').map { '٠' + (it - '0') }.joinToString("")}"
    return when (days) { 0L -> "اليوم $hm"; 1L -> "أمس $hm"; else -> "قبل ${days.ar()} أيام" }
}

/** صورة فائدة «الزيادة على المقدّر في التسبيح» بملء الشاشة، وزر ✕. */
@Composable
private fun FaidaDialog(onDismiss: () -> Unit) {
    androidx.compose.ui.window.Dialog(onDismissRequest = onDismiss, properties = androidx.compose.ui.window.DialogProperties(usePlatformDefaultWidth = false)) {
        Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.92f)).clickable(interactionSource = remember { MutableInteractionSource() }, indication = null, onClick = onDismiss)) {
            androidx.compose.foundation.Image(
                androidx.compose.ui.res.painterResource(com.adel.subha.R.drawable.faida_zyada),
                contentDescription = "الزيادة على المقدّر في التسبيح",
                contentScale = androidx.compose.ui.layout.ContentScale.Fit,
                modifier = Modifier.align(Alignment.Center).fillMaxWidth(0.75f).fillMaxHeight(0.75f),
            )
            IconButton(onClick = onDismiss, modifier = Modifier.align(Alignment.TopStart).windowInsetsPadding(WindowInsets.safeDrawing).padding(8.dp)) {
                Icon(Icons.Filled.Close, contentDescription = "إغلاق", tint = Cream)
            }
        }
    }
}
