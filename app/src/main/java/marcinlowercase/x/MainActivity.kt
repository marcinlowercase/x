package marcinlowercase.x

import android.content.Intent
import android.content.res.Configuration
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.mutableIntStateOf
import androidx.core.view.WindowCompat
import androidx.lifecycle.ViewModelProvider
import marcinlowercase.x.model.LauncherThemeMode
import marcinlowercase.x.ui.GalaxyScreen
import marcinlowercase.x.ui.theme.XTheme
import marcinlowercase.x.viewmodel.GalaxyViewModel

class MainActivity : ComponentActivity() {

    private lateinit var viewModel: GalaxyViewModel
    private val homeReturnSignal = mutableIntStateOf(0)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        viewModel = ViewModelProvider(
            this,
            ViewModelProvider.AndroidViewModelFactory.getInstance(application)
        )[GalaxyViewModel::class.java]

        setContent {
            XTheme {
                val isSystemDark = isSystemInDarkTheme()
                val activeTheme = viewModel.themeMode.value
                val isDark = when (activeTheme) {
                    LauncherThemeMode.BLACK -> true
                    LauncherThemeMode.WHITE -> false
                    LauncherThemeMode.SYSTEM,
                    LauncherThemeMode.MATERIAL -> isSystemDark
                }

                SideEffect {
                    val controller = WindowCompat.getInsetsController(window, window.decorView)
                    controller.isAppearanceLightStatusBars = !isDark
                    controller.isAppearanceLightNavigationBars = !isDark
                }

                GalaxyScreen(
                    viewModel = viewModel,
                    homeReturnSignal = homeReturnSignal.intValue
                )
            }
        }
    }

    override fun onResume() {
        super.onResume()
        viewModel.updateOutsyncDesign()
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        if (intent.hasCategory(Intent.CATEGORY_HOME)) {
            homeReturnSignal.intValue = homeReturnSignal.intValue + 1
        }
    }

    override fun onConfigurationChanged(newConfig: Configuration) {
        super.onConfigurationChanged(newConfig)
        viewModel.updateOutsyncDesign()
    }
}