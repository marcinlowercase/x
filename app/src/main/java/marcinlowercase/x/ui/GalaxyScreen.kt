package marcinlowercase.x.ui

import android.content.Intent
import android.os.Build
import android.provider.Settings
import android.view.HapticFeedbackConstants
import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import android.graphics.ColorMatrix as AndroidColorMatrix
import android.graphics.ColorMatrixColorFilter as AndroidColorMatrixColorFilter
import android.graphics.Paint as AndroidPaint
import android.graphics.PorterDuff
import android.graphics.PorterDuffColorFilter
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch
import marcinlowercase.x.model.LauncherThemeMode
import marcinlowercase.x.model.PlanetNode
import marcinlowercase.x.util.InstalledApp
import marcinlowercase.x.viewmodel.GalaxyViewModel
import kotlin.math.roundToInt

data class GalaxyPalette(
    val background: Color,
    val planetColor: Color,
    val themedIconBg: Color,
    val themedIconFg: Color,
    val surface: Color,
    val onSurface: Color,
    val accent: Color,
    val onAccent: Color,
    val isDark: Boolean
)

@Composable
fun resolveGalaxyPalette(
    mode: LauncherThemeMode,
    highlight: Color
): GalaxyPalette {
    val isSystemDark = isSystemInDarkTheme()
    val context = LocalContext.current

    val isDark = when (mode) {
        LauncherThemeMode.BLACK -> true
        LauncherThemeMode.WHITE -> false
        LauncherThemeMode.SYSTEM,
        LauncherThemeMode.MATERIAL -> isSystemDark
    }

    val materialScheme = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        if (isDark) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
    } else {
        if (isDark) darkColorScheme() else lightColorScheme()
    }

    val themedIconBg = if (isDark) materialScheme.surfaceContainerHigh else materialScheme.primaryContainer
    val themedIconFg = if (isDark) materialScheme.primary else materialScheme.onPrimaryContainer

    fun blackPalette() = GalaxyPalette(
        background = Color.Black,
        planetColor = Color.White,
        themedIconBg = themedIconBg,
        themedIconFg = themedIconFg,
        surface = Color(0xFF141416),
        onSurface = Color.White,
        accent = highlight,
        onAccent = if (highlight.luminance() > 0.5f) Color.Black else Color.White,
        isDark = true
    )

    fun whitePalette() = GalaxyPalette(
        background = Color.White,
        planetColor = Color.Black,
        themedIconBg = themedIconBg,
        themedIconFg = themedIconFg,
        surface = Color(0xFFF2F2F7),
        onSurface = Color.Black,
        accent = highlight,
        onAccent = if (highlight.luminance() > 0.5f) Color.Black else Color.White,
        isDark = false
    )

    return when (mode) {
        LauncherThemeMode.SYSTEM -> if (isSystemDark) blackPalette() else whitePalette()
        LauncherThemeMode.BLACK -> blackPalette()
        LauncherThemeMode.WHITE -> whitePalette()
        LauncherThemeMode.MATERIAL -> GalaxyPalette(
            background = materialScheme.surfaceContainerLowest,
            planetColor = materialScheme.onSurface,
            themedIconBg = themedIconBg,
            themedIconFg = themedIconFg,
            surface = if (isDark) materialScheme.surfaceContainerHigh else materialScheme.surfaceContainer,
            onSurface = materialScheme.onSurface,
            accent = materialScheme.primary,
            onAccent = materialScheme.onPrimary,
            isDark = isDark
        )
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun GalaxyScreen(
    viewModel: GalaxyViewModel,
    homeReturnSignal: Int
) {
    val view = LocalView.current
    val density = LocalDensity.current
    val scope = rememberCoroutineScope()

    val palette = resolveGalaxyPalette(
        mode = viewModel.themeMode.value,
        highlight = viewModel.highlightColor.value
    )

    val galaxyState by viewModel.galaxyState
    val appsMap by viewModel.installedApps
    val isLoaded by viewModel.isLoaded
    val showLabels by viewModel.showLabels
    val monochromeIcons by viewModel.monochromeIcons

    val grayscaleLayerPaint = remember {
        AndroidPaint().apply {
            val matrix = AndroidColorMatrix().apply { setSaturation(0f) }
            colorFilter = AndroidColorMatrixColorFilter(matrix)
        }
    }
    val normalTintPaint = remember(palette.themedIconFg) {
        AndroidPaint().apply {
            colorFilter = PorterDuffColorFilter(palette.themedIconFg.toArgb(), PorterDuff.Mode.SRC_IN)
        }
    }
    val activeTintPaint = remember(palette.onAccent) {
        AndroidPaint().apply {
            colorFilter = PorterDuffColorFilter(palette.onAccent.toArgb(), PorterDuff.Mode.SRC_IN)
        }
    }

    var viewportSize by remember { mutableStateOf(IntSize.Zero) }
    var cameraX by remember { mutableFloatStateOf(0f) }
    var cameraY by remember { mutableFloatStateOf(0f) }
    var cameraZoom by remember { mutableFloatStateOf(1.0f) }
    var initializedCamera by remember { mutableStateOf(false) }

    var selectedPlanetKey by remember { mutableStateOf<String?>(null) }
    var draggingPlanetKey by remember { mutableStateOf<String?>(null) }
    var showSettings by remember { mutableStateOf(false) }
    var showAddAreaDialog by remember { mutableStateOf(false) }
    var newAreaName by remember { mutableStateOf("") }

    val animX = remember { Animatable(0f) }
    val animY = remember { Animatable(0f) }
    val animZoom = remember { Animatable(1.0f) }
    var animJob by remember { mutableStateOf<kotlinx.coroutines.Job?>(null) }

    fun animateCameraTo(targetX: Float, targetY: Float, targetZoom: Float) {
        animJob?.cancel()
        animJob = scope.launch {
            animX.snapTo(cameraX)
            animY.snapTo(cameraY)
            animZoom.snapTo(cameraZoom)
            val spec = tween<Float>(durationMillis = 360, easing = FastOutSlowInEasing)
            val jx = launch {
                animX.animateTo(targetX, spec) { cameraX = value }
            }
            val jy = launch {
                animY.animateTo(targetY, spec) { cameraY = value }
            }
            val jz = launch {
                animZoom.animateTo(targetZoom.coerceIn(0.25f, 3.0f), spec) { cameraZoom = value }
            }
            jx.join()
            jy.join()
            jz.join()
        }
    }

    LaunchedEffect(isLoaded) {
        if (isLoaded && !initializedCamera) {
            val (hx, hy) = viewModel.getHomeTarget()
            cameraX = hx
            cameraY = hy
            cameraZoom = 1.0f
            initializedCamera = true
        }
    }

    LaunchedEffect(homeReturnSignal) {
        if (homeReturnSignal > 0 && isLoaded) {
            selectedPlanetKey = null
            showSettings = false
            val (hx, hy) = viewModel.getHomeTarget()
            animateCameraTo(hx, hy, 1.0f)
        }
    }

    BackHandler(enabled = true) {
        when {
            showSettings -> showSettings = false
            selectedPlanetKey != null -> selectedPlanetKey = null
            else -> {
                val (hx, hy) = viewModel.getHomeTarget()
                animateCameraTo(hx, hy, 1.0f)
            }
        }
    }
    
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(palette.background)
            .onSizeChanged { viewportSize = it }
            .pointerInput(Unit) {
                detectTransformGestures { centroid, pan, zoom, _ ->
                    if (draggingPlanetKey != null) return@detectTransformGestures
                    animJob?.cancel()

                    val oldZoom = cameraZoom
                    val newZoom = (oldZoom * zoom).coerceIn(0.25f, 3.0f)
                    val cx = viewportSize.width / 2f
                    val cy = viewportSize.height / 2f

                    val worldFocalX = cameraX + (centroid.x - cx) / (density.density * oldZoom)
                    val worldFocalY = cameraY + (centroid.y - cy) / (density.density * oldZoom)

                    cameraZoom = newZoom
                    cameraX = worldFocalX - (centroid.x - cx) / (density.density * newZoom) - (pan.x / (density.density * newZoom))
                    cameraY = worldFocalY - (centroid.y - cy) / (density.density * newZoom) - (pan.y / (density.density * newZoom))
                }
            }
    ) {
        if (viewportSize.width > 0 && viewportSize.height > 0) {
            val basePlanetPx = with(density) { 64.dp.toPx() }
            val cx = viewportSize.width / 2f
            val cy = viewportSize.height / 2f
            val marginPx = basePlanetPx * 4f

            galaxyState.planets.forEach { planet ->
                val app = appsMap[planet.componentKey] ?: return@forEach
                val sizePx = basePlanetPx * planet.scale * cameraZoom
                val screenCenterX = cx + (planet.worldX - cameraX) * density.density * cameraZoom
                val screenCenterY = cy + (planet.worldY - cameraY) * density.density * cameraZoom

                if (screenCenterX + sizePx < -marginPx ||
                    screenCenterX - sizePx > viewportSize.width + marginPx ||
                    screenCenterY + sizePx < -marginPx ||
                    screenCenterY - sizePx > viewportSize.height + marginPx
                ) {
                    return@forEach
                }

                val isSelected = selectedPlanetKey == planet.componentKey
                val isDragging = draggingPlanetKey == planet.componentKey
                val isHome = galaxyState.homeComponentKey == planet.componentKey

                val sizeDp = with(density) { sizePx.toDp() }
                val leftPx = (screenCenterX - sizePx / 2f).roundToInt()
                val topPx = (screenCenterY - sizePx / 2f).roundToInt()

                val activeTint = if (isDragging || isSelected) activeTintPaint else normalTintPaint

                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier
                        .offset { IntOffset(leftPx, topPx) }
                ) {
                    Box(
                        modifier = Modifier
                            .size(sizeDp)
                            .clip(CircleShape)
                            .then(
                                if (app.icon.isTintableMask) {
                                    Modifier.background(
                                        color = if (isDragging || isSelected) palette.accent else palette.themedIconBg,
                                        shape = CircleShape
                                    )
                                } else {
                                    Modifier
                                }
                            )
                            .then(
                                if (isSelected) {
                                    Modifier.border(
                                        width = 2.dp,
                                        color = palette.accent,
                                        shape = CircleShape
                                    )
                                } else {
                                    Modifier
                                }
                            )
                            .pointerInput(planet.componentKey) {
                                awaitEachGesture {
                                    val down = awaitFirstDown(requireUnconsumed = false)
                                    var movedBeforeLongPress = false
                                    var releasedEarly = false
                                    val touchSlop = viewConfiguration.touchSlop

                                    val timedOut = withTimeoutOrNull(260L) {
                                        while (true) {
                                            val event = awaitPointerEvent()
                                            val change = event.changes.firstOrNull() ?: break
                                            if (!change.pressed) {
                                                releasedEarly = true
                                                break
                                            }
                                            val dist = (change.position - down.position).getDistance()
                                            if (dist > touchSlop) {
                                                movedBeforeLongPress = true
                                                break
                                            }
                                        }
                                        false
                                    }

                                    if (releasedEarly) {
                                        if (selectedPlanetKey != null) {
                                            selectedPlanetKey = if (selectedPlanetKey == planet.componentKey) null else planet.componentKey
                                        } else {
                                            view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                                            viewModel.launchApp(app)
                                        }
                                        return@awaitEachGesture
                                    }

                                    if (movedBeforeLongPress) {
                                        return@awaitEachGesture
                                    }

                                    if (timedOut == null) {
                                        view.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
                                        draggingPlanetKey = planet.componentKey
                                        selectedPlanetKey = planet.componentKey

                                        while (true) {
                                            val event = awaitPointerEvent()
                                            val change = event.changes.firstOrNull() ?: break
                                            if (!change.pressed) {
                                                draggingPlanetKey = null
                                                val currentPlanet = viewModel.galaxyState.value.planets
                                                    .find { it.componentKey == planet.componentKey }
                                                if (currentPlanet != null) {
                                                    viewModel.movePlanet(
                                                        planet.componentKey,
                                                        currentPlanet.worldX,
                                                        currentPlanet.worldY,
                                                        save = true
                                                    )
                                                }
                                                break
                                            }
                                            val delta = change.positionChange()
                                            if (delta != androidx.compose.ui.geometry.Offset.Zero) {
                                                change.consume()
                                                val currentPlanet = viewModel.galaxyState.value.planets
                                                    .find { it.componentKey == planet.componentKey }
                                                if (currentPlanet != null) {
                                                    val dxWorld = delta.x / (density.density * cameraZoom)
                                                    val dyWorld = delta.y / (density.density * cameraZoom)
                                                    viewModel.movePlanet(
                                                        planet.componentKey,
                                                        currentPlanet.worldX + dxWorld,
                                                        currentPlanet.worldY + dyWorld,
                                                        save = false
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            val targetPx = maxOf(size.width, size.height)
                            val bucket = when {
                                targetPx <= 256f -> 256
                                targetPx <= 512f -> 512
                                else -> 1024
                            }
                            val bucketF = bucket.toFloat()
                            val scaleFactor = size.width / bucketF
                            val extra = if (app.icon.isAdaptive) (bucket * 0.25f).roundToInt() else 0
                            val left = -extra
                            val top = -extra
                            val right = bucket + extra
                            val bottom = bucket + extra

                            drawIntoCanvas { canvas ->
                                val native = canvas.nativeCanvas
                                native.save()
                                native.scale(scaleFactor, scaleFactor)
                                native.clipRect(0f, 0f, bucketF, bucketF)

                                val mono = app.icon.monoDrawable
                                if (app.icon.isTintableMask && mono != null) {
                                    native.saveLayer(0f, 0f, bucketF, bucketF, activeTint)
                                    mono.setBounds(left, top, right, bottom)
                                    mono.draw(native)
                                    native.restore()
                                } else {
                                    val needsGrayscale = monochromeIcons
                                    if (needsGrayscale) {
                                        native.saveLayer(0f, 0f, bucketF, bucketF, grayscaleLayerPaint)
                                    }
                                    app.icon.bgDrawable?.let { bg ->
                                        bg.setBounds(left, top, right, bottom)
                                        bg.draw(native)
                                    }
                                    app.icon.fgDrawable?.let { fg ->
                                        fg.setBounds(left, top, right, bottom)
                                        fg.draw(native)
                                    }
                                    if (needsGrayscale) {
                                        native.restore()
                                    }
                                }

                                native.restore()
                            }
                        }
                    }

                    if (showLabels || isSelected) {
                        Text(
                            text = if (isHome && isSelected) "${app.label} ★" else app.label,
                            color = if (isSelected) palette.accent else palette.onSurface.copy(alpha = 0.72f),
                            fontSize = 11.sp,
                            fontFamily = FontFamily.Monospace,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.padding(top = 2.dp)
                        )
                    }
                }
            }
        }

        val activeSelectedPlanet = galaxyState.planets.find { it.componentKey == selectedPlanetKey }
        val activeSelectedApp = activeSelectedPlanet?.let { appsMap[it.componentKey] }

        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (activeSelectedPlanet != null && activeSelectedApp != null && draggingPlanetKey == null) {
                PlanetControlCard(
                    planet = activeSelectedPlanet,
                    app = activeSelectedApp,
                    isHome = galaxyState.homeComponentKey == activeSelectedPlanet.componentKey,
                    palette = palette,
                    onResize = { newScale, finished ->
                        viewModel.resizePlanet(activeSelectedPlanet.componentKey, newScale, save = finished)
                    },
                    onSetHome = {
                        viewModel.setHomePlanet(activeSelectedPlanet.componentKey)
                    },
                    onAppInfo = {
                        viewModel.openAppInfo(activeSelectedApp)
                    },
                    onDone = {
                        selectedPlanetKey = null
                    }
                )
            }

            Surface(
                shape = RoundedCornerShape(20.dp),
                color = palette.surface.copy(alpha = 0.88f),
                tonalElevation = 2.dp
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 10.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    AreaChip(
                        label = "Home",
                        isAccent = true,
                        palette = palette,
                        onClick = {
                            val (hx, hy) = viewModel.getHomeTarget()
                            animateCameraTo(hx, hy, 1.0f)
                        },
                        onLongClick = {}
                    )

                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        galaxyState.areas.forEach { area ->
                            AreaChip(
                                label = area.name,
                                isAccent = false,
                                palette = palette,
                                onClick = {
                                    animateCameraTo(area.worldX, area.worldY, area.zoom)
                                },
                                onLongClick = {
                                    view.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
                                    viewModel.deleteArea(area.id)
                                }
                            )
                        }
                    }

                    AreaChip(
                        label = "+ Area",
                        isAccent = false,
                        palette = palette,
                        onClick = {
                            newAreaName = ""
                            showAddAreaDialog = true
                        },
                        onLongClick = {}
                    )

                    AreaChip(
                        label = "⚙",
                        isAccent = false,
                        palette = palette,
                        onClick = { showSettings = true },
                        onLongClick = {}
                    )
                }
            }
        }

        if (showSettings) {
            LauncherSettingsOverlay(
                viewModel = viewModel,
                palette = palette,
                onDismiss = { showSettings = false }
            )
        }

        if (showAddAreaDialog) {
            AlertDialog(
                onDismissRequest = { showAddAreaDialog = false },
                title = { Text("Save Area", fontFamily = FontFamily.Monospace) },
                text = {
                    OutlinedTextField(
                        value = newAreaName,
                        onValueChange = { newAreaName = it },
                        label = { Text("Area name") },
                        singleLine = true
                    )
                },
                confirmButton = {
                    TextButton(
                        onClick = {
                            viewModel.addArea(newAreaName, cameraX, cameraY, cameraZoom)
                            showAddAreaDialog = false
                        }
                    ) {
                        Text("Save")
                    }
                },
                dismissButton = {
                    TextButton(onClick = { showAddAreaDialog = false }) {
                        Text("Cancel")
                    }
                }
            )
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun AreaChip(
    label: String,
    isAccent: Boolean,
    palette: GalaxyPalette,
    onClick: () -> Unit,
    onLongClick: () -> Unit
) {
    val bg = if (isAccent) palette.accent else palette.onSurface.copy(alpha = 0.08f)
    val fg = if (isAccent) palette.onAccent else palette.onSurface

    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(14.dp))
            .background(bg)
            .combinedClickable(
                onClick = onClick,
                onLongClick = onLongClick
            )
            .padding(horizontal = 12.dp, vertical = 7.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            color = fg,
            fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold,
            fontFamily = FontFamily.Monospace,
            maxLines = 1
        )
    }
}

@Composable
fun PlanetControlCard(
    planet: PlanetNode,
    app: InstalledApp,
    isHome: Boolean,
    palette: GalaxyPalette,
    onResize: (Float, Boolean) -> Unit,
    onSetHome: () -> Unit,
    onAppInfo: () -> Unit,
    onDone: () -> Unit
) {
    var sliderScale by remember(planet.componentKey, planet.scale) { mutableFloatStateOf(planet.scale) }

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = palette.surface.copy(alpha = 0.96f),
        tonalElevation = 4.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = app.label,
                    color = palette.onSurface,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = FontFamily.Monospace
                )
                Text(
                    text = String.format("%.1fx", sliderScale),
                    color = palette.accent,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = FontFamily.Monospace
                )
            }

            Slider(
                value = sliderScale,
                onValueChange = { value ->
                    sliderScale = value
                    onResize(value, false)
                },
                onValueChangeFinished = {
                    onResize(sliderScale, true)
                },
                valueRange = 0.4f..3.5f,
                colors = SliderDefaults.colors(
                    thumbColor = palette.accent,
                    activeTrackColor = palette.accent
                )
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = onSetHome,
                    modifier = Modifier.weight(1f)
                ) {
                    Text(if (isHome) "Home ★" else "Set Home", maxLines = 1)
                }
                OutlinedButton(
                    onClick = onAppInfo,
                    modifier = Modifier.weight(1f)
                ) {
                    Text("App Info", maxLines = 1)
                }
                Button(
                    onClick = onDone,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = palette.accent,
                        contentColor = palette.onAccent
                    ),
                    modifier = Modifier.weight(1f)
                ) {
                    Text("Done", maxLines = 1)
                }
            }
        }
    }
}

@Composable
fun LauncherSettingsOverlay(
    viewModel: GalaxyViewModel,
    palette: GalaxyPalette,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val browserInstalled = remember { viewModel.isBrowserInstalled() }
    val outsyncEnabled by viewModel.outsyncEnabled
    val showLabels by viewModel.showLabels
    val monochromeIcons by viewModel.monochromeIcons
    val themeMode by viewModel.themeMode
    val highlightColor by viewModel.highlightColor
    val currentHex = remember(highlightColor) {
        val rgb = (highlightColor.red * 255).roundToInt() shl 16 or
                ((highlightColor.green * 255).roundToInt() shl 8) or
                (highlightColor.blue * 255).roundToInt()
        String.format("#%06X", rgb and 0xFFFFFF)
    }
    var hexInput by remember(currentHex) { mutableStateOf(currentHex) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(palette.background.copy(alpha = 0.96f))
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "the launcher of oo1 studio",
                    color = palette.onSurface,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = FontFamily.Monospace
                )
                TextButton(onClick = onDismiss) {
                    Text("Close", color = palette.accent)
                }
            }

            Button(
                onClick = {
                    context.startActivity(Intent(Settings.ACTION_HOME_SETTINGS))
                },
                colors = ButtonDefaults.buttonColors(
                    containerColor = palette.accent,
                    contentColor = palette.onAccent
                ),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Set as Default Launcher")
            }

            ElevatedCard(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                        Text("outsync", fontSize = 17.sp, fontWeight = FontWeight.SemiBold)
                        Text(
                            text = if (browserInstalled) {
                                "Sync theme and accent color with \"the browser of oo1 studio\"."
                            } else {
                                "Download \"the browser of oo1 studio\" to enable \"outsync\"."
                            },
                            fontSize = 13.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(
                        checked = browserInstalled && outsyncEnabled,
                        enabled = browserInstalled,
                        onCheckedChange = { viewModel.setOutsyncEnabled(it) }
                    )
                }
            }

            ElevatedCard(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                        Text("Show Planet Labels", fontSize = 17.sp, fontWeight = FontWeight.SemiBold)
                        Text(
                            text = "Display app names underneath floating logos.",
                            fontSize = 13.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(
                        checked = showLabels,
                        onCheckedChange = { viewModel.setShowLabels(it) }
                    )
                }
            }

            ElevatedCard(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                        Text("Monochrome Icons", fontSize = 17.sp, fontWeight = FontWeight.SemiBold)
                        Text(
                            text = "Use monochrome app silhouettes instead of full-color foreground logos.",
                            fontSize = 13.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(
                        checked = monochromeIcons,
                        onCheckedChange = { viewModel.setMonochromeIcons(it) }
                    )
                }
            }

            ElevatedCard(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text("Theme", fontSize = 17.sp, fontWeight = FontWeight.SemiBold)
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        LauncherThemeMode.entries.chunked(2).forEach { rowModes ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                rowModes.forEach { mode ->
                                    val selected = mode == themeMode
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(42.dp)
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(if (selected) palette.accent else MaterialTheme.colorScheme.surfaceVariant)
                                            .clickable { viewModel.setThemeMode(mode) },
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = mode.label,
                                            color = if (selected) palette.onAccent else MaterialTheme.colorScheme.onSurfaceVariant,
                                            fontWeight = FontWeight.SemiBold,
                                            fontSize = 13.sp
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            ElevatedCard(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text("Highlight Color", fontSize = 17.sp, fontWeight = FontWeight.SemiBold)
                    OutlinedTextField(
                        value = hexInput,
                        onValueChange = { input ->
                            hexInput = input
                            val clean = input.removePrefix("#").trim()
                            if (clean.length == 6) {
                                clean.toLongOrNull(16)?.let { rgb ->
                                    viewModel.setHighlightColor(0xFF000000L or rgb)
                                }
                            }
                        },
                        label = { Text("Hex Color Code") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }

            HorizontalDivider()

            OutlinedButton(
                onClick = {
                    viewModel.resetGalaxyLayout()
                    onDismiss()
                },
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Reset Galaxy Positions")
            }
        }
    }
}