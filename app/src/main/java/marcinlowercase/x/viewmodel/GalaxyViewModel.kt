package marcinlowercase.x.viewmodel

import android.app.Application
import android.content.Context
import android.content.Intent
import android.content.pm.LauncherApps
import android.content.pm.PackageManager
import android.database.ContentObserver
import android.net.Uri
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.os.Process
import android.os.UserHandle
import android.provider.Settings
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.graphics.Color
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import marcinlowercase.x.data.LauncherPreferences
import marcinlowercase.x.model.BrowserDesign
import marcinlowercase.x.model.GalaxyArea
import marcinlowercase.x.model.GalaxyStateConfig
import marcinlowercase.x.model.LauncherThemeMode
import marcinlowercase.x.model.PlanetNode
import marcinlowercase.x.util.AppDiscovery
import marcinlowercase.x.util.InstalledApp
import java.util.UUID
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin
import kotlin.math.sqrt

class GalaxyViewModel(application: Application) : AndroidViewModel(application) {

    private val preferences = LauncherPreferences(application)
    private val launcherApps = application.getSystemService(Context.LAUNCHER_APPS_SERVICE) as LauncherApps

    val installedApps = mutableStateOf<Map<String, InstalledApp>>(emptyMap())
    val galaxyState = mutableStateOf(GalaxyStateConfig())
    val isLoaded = mutableStateOf(false)

    val themeMode = mutableStateOf(LauncherThemeMode.SYSTEM)
    val highlightColor = mutableStateOf(Color(0xFF001FFFL))
    val outsyncEnabled = mutableStateOf(true)
    val showLabels = mutableStateOf(false)
    val monochromeIcons = mutableStateOf(true)
    val cornerRadiusDp = mutableStateOf(0f)

    private var savedThemeMode = LauncherThemeMode.SYSTEM
    private var savedHighlightColor = Color(0xFF001FFFL)
    private var stateLoadedFromPrefs = false
    private var appsLoaded = false
    private var designObserver: ContentObserver? = null

    private val appsCallback = object : LauncherApps.Callback() {
        override fun onPackageRemoved(packageName: String?, user: UserHandle?) = refreshApps()
        override fun onPackageAdded(packageName: String?, user: UserHandle?) = refreshApps()
        override fun onPackageChanged(packageName: String?, user: UserHandle?) = refreshApps()
        override fun onPackagesAvailable(packageNames: Array<out String>?, user: UserHandle?, replacing: Boolean) = refreshApps()
        override fun onPackagesUnavailable(packageNames: Array<out String>?, user: UserHandle?, replacing: Boolean) = refreshApps()
    }

    init {
        launcherApps.registerCallback(appsCallback, Handler(Looper.getMainLooper()))

        viewModelScope.launch {
            preferences.galaxyState.collect { config ->
                galaxyState.value = config
                stateLoadedFromPrefs = true
                reconcileAppsAndPlanets()
            }
        }
        viewModelScope.launch {
            preferences.themeMode.collect { mode ->
                savedThemeMode = mode
                updateOutsyncDesign()
            }
        }
        viewModelScope.launch {
            preferences.highlightColorLong.collect { colorVal ->
                savedHighlightColor = Color(colorVal)
                updateOutsyncDesign()
            }
        }
        viewModelScope.launch {
            preferences.outsyncEnabled.collect { enabled ->
                outsyncEnabled.value = enabled
                updateOutsyncDesign()
            }
        }
        viewModelScope.launch {
            preferences.showLabels.collect { show ->
                showLabels.value = show
            }
        }
        viewModelScope.launch {
            preferences.monochromeIcons.collect { mono ->
                monochromeIcons.value = mono
                refreshApps()
            }
        }

        registerBrowserDesignObserver()
        updateOutsyncDesign()
    }

    fun refreshApps() {
        val useMonochrome = monochromeIcons.value
        viewModelScope.launch {
            val loaded = withContext(Dispatchers.IO) {
                AppDiscovery.loadInstalledApps(getApplication(), monochrome = useMonochrome)
            }
            installedApps.value = loaded.associateBy { it.componentKey }
            appsLoaded = true
            reconcileAppsAndPlanets()
        }
    }

    private fun reconcileAppsAndPlanets() {
        if (!stateLoadedFromPrefs || !appsLoaded) return

        val apps = installedApps.value
        val current = galaxyState.value
        val validExisting = current.planets.filter { it.componentKey in apps }.toMutableList()
        val existingKeys = validExisting.map { it.componentKey }.toSet()

        val missingApps = apps.values.filter { it.componentKey !in existingKeys }
        var changed = validExisting.size != current.planets.size

        for (app in missingApps) {
            val spot = findFreeSpiralSpot(validExisting)
            validExisting.add(
                PlanetNode(
                    componentKey = app.componentKey,
                    worldX = spot.first,
                    worldY = spot.second,
                    scale = 1.0f
                )
            )
            changed = true
        }

        val resolvedHome = when {
            current.homeComponentKey != null && current.homeComponentKey in apps -> current.homeComponentKey
            else -> {
                val browserKey = apps.keys.firstOrNull {
                    it.startsWith("studio.oo1.browser/") || it.startsWith("marcinlowercase.a/")
                }
                browserKey ?: validExisting.firstOrNull()?.componentKey
            }
        }
        if (resolvedHome != current.homeComponentKey) {
            changed = true
        }

        if (changed) {
            val updated = current.copy(
                planets = validExisting,
                homeComponentKey = resolvedHome
            )
            galaxyState.value = updated
            persistState(updated)
        }
        isLoaded.value = true
    }

    private fun findFreeSpiralSpot(existing: List<PlanetNode>): Pair<Float, Float> {
        val goldenAngle = 2.3999632f
        var step = 0
        while (true) {
            val radius = if (step == 0) 0f else 104f * sqrt(step.toFloat())
            val angle = step * goldenAngle
            val candidateX = radius * cos(angle)
            val candidateY = radius * sin(angle)
            val overlaps = existing.any { node ->
                hypot(node.worldX - candidateX, node.worldY - candidateY) < 96f
            }
            if (!overlaps) {
                return candidateX to candidateY
            }
            step++
        }
    }

    fun movePlanet(componentKey: String, newWorldX: Float, newWorldY: Float, save: Boolean) {
        val current = galaxyState.value
        val updatedPlanets = current.planets.map { node ->
            if (node.componentKey == componentKey) {
                node.copy(worldX = newWorldX, worldY = newWorldY)
            } else {
                node
            }
        }
        val updated = current.copy(planets = updatedPlanets)
        galaxyState.value = updated
        if (save) persistState(updated)
    }

    fun resizePlanet(componentKey: String, newScale: Float, save: Boolean) {
        val clamped = newScale.coerceIn(0.4f, 3.5f)
        val current = galaxyState.value
        val updatedPlanets = current.planets.map { node ->
            if (node.componentKey == componentKey) {
                node.copy(scale = clamped)
            } else {
                node
            }
        }
        val updated = current.copy(planets = updatedPlanets)
        galaxyState.value = updated
        if (save) persistState(updated)
    }

    fun setHomePlanet(componentKey: String) {
        val updated = galaxyState.value.copy(homeComponentKey = componentKey)
        galaxyState.value = updated
        persistState(updated)
    }

    fun addArea(name: String, worldX: Float, worldY: Float, zoom: Float) {
        val cleanName = name.trim()
        if (cleanName.isEmpty()) return
        val newArea = GalaxyArea(
            id = UUID.randomUUID().toString(),
            name = cleanName,
            worldX = worldX,
            worldY = worldY,
            zoom = zoom
        )
        val updated = galaxyState.value.copy(areas = galaxyState.value.areas + newArea)
        galaxyState.value = updated
        persistState(updated)
    }

    fun deleteArea(areaId: String) {
        val updated = galaxyState.value.copy(
            areas = galaxyState.value.areas.filterNot { it.id == areaId }
        )
        galaxyState.value = updated
        persistState(updated)
    }

    fun resetGalaxyLayout() {
        val apps = installedApps.value.values.toList()
        val rebuilt = mutableListOf<PlanetNode>()
        for (app in apps) {
            val spot = findFreeSpiralSpot(rebuilt)
            rebuilt.add(PlanetNode(app.componentKey, spot.first, spot.second, 1.0f))
        }
        val updated = galaxyState.value.copy(planets = rebuilt)
        galaxyState.value = updated
        persistState(updated)
    }

    fun getHomeTarget(): Pair<Float, Float> {
        val current = galaxyState.value
        val homeNode = current.planets.find { it.componentKey == current.homeComponentKey }
        return if (homeNode != null) {
            homeNode.worldX to homeNode.worldY
        } else {
            0f to 0f
        }
    }

    fun launchApp(app: InstalledApp) {
        runCatching {
            launcherApps.startMainActivity(app.componentName, app.userHandle, null, null)
        }
    }

    fun openAppInfo(app: InstalledApp) {
        runCatching {
            launcherApps.startAppDetailsActivity(app.componentName, app.userHandle, null, null)
        }.onFailure {
            val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                data = Uri.parse("package:${app.packageName}")
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            getApplication<Application>().startActivity(intent)
        }
    }

    fun setThemeMode(mode: LauncherThemeMode) {
        viewModelScope.launch { preferences.setThemeMode(mode) }
    }

    fun setHighlightColor(colorLong: Long) {
        viewModelScope.launch { preferences.setHighlightColorLong(colorLong) }
    }

    fun setOutsyncEnabled(enabled: Boolean) {
        viewModelScope.launch { preferences.setOutsyncEnabled(enabled) }
    }

    fun setShowLabels(show: Boolean) {
        viewModelScope.launch { preferences.setShowLabels(show) }
    }

    fun setMonochromeIcons(enabled: Boolean) {
        viewModelScope.launch { preferences.setMonochromeIcons(enabled) }
    }

    fun isBrowserInstalled(): Boolean {
        val ctx = getApplication<Application>()
        val packages = listOf("studio.oo1.browser", "marcinlowercase.a")
        return packages.any { pkg ->
            try {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    ctx.packageManager.getPackageInfo(pkg, PackageManager.PackageInfoFlags.of(0))
                } else {
                    @Suppress("DEPRECATION")
                    ctx.packageManager.getPackageInfo(pkg, 0)
                }
                true
            } catch (_: PackageManager.NameNotFoundException) {
                false
            }
        }
    }

    fun updateOutsyncDesign() {
        val design = if (outsyncEnabled.value) readBrowserDesign(getApplication()) else null
        if (design != null) {
            val isSharp = design.sharpMode == 2
            cornerRadiusDp.value = if (isSharp) 0f else design.hardwareCornerRadius.coerceAtLeast(0f)
            if (design.isMaterialYou) {
                themeMode.value = LauncherThemeMode.MATERIAL
                highlightColor.value = savedHighlightColor
            } else {
                themeMode.value = LauncherThemeMode.BLACK
                highlightColor.value = Color(design.highlightColor)
            }
        } else {
            cornerRadiusDp.value = 0f
            themeMode.value = savedThemeMode
            highlightColor.value = savedHighlightColor
        }
    }

    private fun registerBrowserDesignObserver() {
        val observer = object : ContentObserver(Handler(Looper.getMainLooper())) {
            override fun onChange(selfChange: Boolean) {
                updateOutsyncDesign()
            }
        }
        designObserver = observer
        val resolver = getApplication<Application>().contentResolver
        val authorities = listOf(
            "studio.oo1.browser.settingsprovider",
            "marcinlowercase.a.settingsprovider"
        )
        for (authority in authorities) {
            try {
                resolver.registerContentObserver(
                    Uri.parse("content://$authority/design"),
                    false,
                    observer
                )
            } catch (_: Exception) {
            }
        }
    }

    private fun readBrowserDesign(context: Context): BrowserDesign? {
        val authorities = listOf(
            "studio.oo1.browser.settingsprovider",
            "marcinlowercase.a.settingsprovider"
        )
        for (authority in authorities) {
            val uri = Uri.parse("content://$authority/design")
            try {
                context.contentResolver.query(uri, null, null, null, null)?.use { cursor ->
                    if (cursor.moveToFirst()) {
                        return BrowserDesign(
                            sharpMode = cursor.getInt(cursor.getColumnIndexOrThrow("sharp_mode")),
                            currentCornerRadius = cursor.getFloat(cursor.getColumnIndexOrThrow("current_corner_radius")),
                            hardwareCornerRadius = cursor.getFloat(cursor.getColumnIndexOrThrow("hardware_corner_radius")),
                            padding = cursor.getFloat(cursor.getColumnIndexOrThrow("padding")),
                            isMaterialYou = cursor.getInt(cursor.getColumnIndexOrThrow("is_material_you")) == 1,
                            highlightColor = cursor.getInt(cursor.getColumnIndexOrThrow("highlight_color"))
                        )
                    }
                }
            } catch (_: Exception) {
            }
        }
        return null
    }

    private fun persistState(config: GalaxyStateConfig) {
        viewModelScope.launch {
            preferences.saveGalaxyState(config)
        }
    }

    override fun onCleared() {
        super.onCleared()
        launcherApps.unregisterCallback(appsCallback)
        designObserver?.let { getApplication<Application>().contentResolver.unregisterContentObserver(it) }
    }
}