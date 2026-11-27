package marcinlowercase.x.util

import android.content.ComponentName
import android.content.Context
import android.content.pm.LauncherActivityInfo
import android.content.pm.LauncherApps
import android.graphics.drawable.AdaptiveIconDrawable
import android.graphics.drawable.Drawable
import android.os.Build
import android.os.Process
import android.os.UserHandle
import android.util.DisplayMetrics

data class PlanetIcon(
    val bgDrawable: Drawable?,
    val fgDrawable: Drawable?,
    val monoDrawable: Drawable?,
    val isAdaptive: Boolean,
    val isTintableMask: Boolean
)

data class InstalledApp(
    val componentKey: String,
    val componentName: ComponentName,
    val userHandle: UserHandle,
    val packageName: String,
    val label: String,
    val icon: PlanetIcon
)

object AppDiscovery {

    fun loadInstalledApps(context: Context, monochrome: Boolean = true): List<InstalledApp> {
        val launcherApps = context.getSystemService(Context.LAUNCHER_APPS_SERVICE) as LauncherApps
        val userHandle = Process.myUserHandle()
        val activities = launcherApps.getActivityList(null, userHandle)
        val selfPkg = context.packageName

        return activities
            .filter { it.componentName.packageName != selfPkg }
            .map { info ->
                val key = "${info.componentName.packageName}/${info.componentName.className}"
                InstalledApp(
                    componentKey = key,
                    componentName = info.componentName,
                    userHandle = info.user,
                    packageName = info.componentName.packageName,
                    label = info.label.toString(),
                    icon = extractPlanetIcon(context, info, monochrome)
                )
            }
            .sortedBy { it.label.lowercase() }
    }

    private fun extractPlanetIcon(
        context: Context,
        info: LauncherActivityInfo,
        monochrome: Boolean
    ): PlanetIcon {
        val rawDrawable = runCatching { info.getIcon(DisplayMetrics.DENSITY_XXXHIGH) }.getOrNull()
            ?: runCatching { info.getIcon(0) }.getOrNull()
            ?: runCatching { context.packageManager.getApplicationIcon(info.applicationInfo) }.getOrNull()

        if (rawDrawable == null) {
            return PlanetIcon(
                bgDrawable = null,
                fgDrawable = null,
                monoDrawable = null,
                isAdaptive = false,
                isTintableMask = true
            )
        }

        val drawable = rawDrawable.mutate()

        if (drawable is AdaptiveIconDrawable) {
            val mono = if (monochrome && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                drawable.monochrome?.mutate()
            } else {
                null
            }
            if (mono != null) {
                return PlanetIcon(
                    bgDrawable = null,
                    fgDrawable = null,
                    monoDrawable = mono,
                    isAdaptive = true,
                    isTintableMask = true
                )
            }
            return PlanetIcon(
                bgDrawable = drawable.background?.mutate(),
                fgDrawable = drawable.foreground?.mutate(),
                monoDrawable = null,
                isAdaptive = true,
                isTintableMask = false
            )
        }

        return PlanetIcon(
            bgDrawable = null,
            fgDrawable = drawable,
            monoDrawable = null,
            isAdaptive = false,
            isTintableMask = false
        )
    }
}