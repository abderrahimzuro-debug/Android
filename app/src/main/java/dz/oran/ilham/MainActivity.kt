package dz.oran.ilham

import android.content.pm.ApplicationInfo
import android.content.res.Configuration
import android.os.Build
import android.os.Bundle
import android.os.Process
import android.util.Log
import androidx.activity.ComponentActivity
import androidx.activity.compose.LocalActivityResultRegistryOwner
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavType
import androidx.navigation.navArgument
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import dz.oran.ilham.core.settings.SettingsState
import dz.oran.ilham.core.ui.AppFonts
import dz.oran.ilham.core.ui.AppIcon
import dz.oran.ilham.core.ui.AppIconKind
import dz.oran.ilham.core.ui.IlhamTheme
import dz.oran.ilham.core.ui.LoadingState
import dz.oran.ilham.feature.azkar.AzkarScreen
import dz.oran.ilham.feature.azkar.AzkarViewModel
import dz.oran.ilham.feature.hadith.HadithScreen
import dz.oran.ilham.feature.hadith.HadithViewModel
import dz.oran.ilham.feature.home.HomeScreen
import dz.oran.ilham.feature.home.HomeViewModel
import dz.oran.ilham.feature.qibla.QiblaScreen
import dz.oran.ilham.feature.qibla.QiblaViewModel
import dz.oran.ilham.feature.quran.QuranScreen
import dz.oran.ilham.feature.quran.QuranViewModel
import dz.oran.ilham.feature.settings.SettingsScreen
import dz.oran.ilham.feature.settings.SettingsViewModel
import java.io.File
import java.io.PrintWriter
import java.io.StringWriter
import java.util.Locale
import kotlin.system.exitProcess
import kotlinx.coroutines.flow.collectLatest

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        installDebugCrashCapture()
        val graph = AppGraph.get(this)
        setContent {
            IlhamTheme {
                var settings by remember { mutableStateOf(SettingsState()) }
                var fonts by remember { mutableStateOf<AppFonts?>(null) }
                LaunchedEffect(graph) { graph.settings.settings.collectLatest { settings = it } }
                LaunchedEffect(graph) { fonts = graph.fonts.load() }
                val language = if (settings.language == "en") "en" else "ar"
                val baseContext = LocalContext.current
                val baseConfiguration = LocalConfiguration.current
                val configuration = remember(language, baseConfiguration) {
                    Configuration(baseConfiguration).apply { setLocale(Locale(language)) }
                }
                val localizedContext = remember(language, baseContext, configuration) { baseContext.createConfigurationContext(configuration) }
                CompositionLocalProvider(
                    LocalActivityResultRegistryOwner provides this,
                    LocalContext provides localizedContext,
                    LocalConfiguration provides configuration,
                    LocalLayoutDirection provides if (language == "en") LayoutDirection.Ltr else LayoutDirection.Rtl,
                ) {
                    val loaded = fonts
                    if (loaded == null) LoadingState() else IlhamApp(graph, loaded)
                }
            }
        }
    }

    private fun installDebugCrashCapture() {
        if ((applicationInfo.flags and ApplicationInfo.FLAG_DEBUGGABLE) != 0 && !crashCaptureInstalled) {
            crashCaptureInstalled = true
            val context = applicationContext
            val previous = Thread.getDefaultUncaughtExceptionHandler()
            Thread.setDefaultUncaughtExceptionHandler { thread, error ->
                try {
                    val trace = StringWriter().also { writer -> PrintWriter(writer).use { error.printStackTrace(it) } }.toString()
                    val report = "timestamp=${System.currentTimeMillis()}\nmodel=${Build.MODEL}\nsdk=${Build.VERSION.SDK_INT}\n$trace"
                    Log.e("IlhamCrash", report, error)
                    val directory = context.getExternalFilesDir(null) ?: context.filesDir
                    directory.mkdirs()
                    File(directory, "last-crash.txt").writeText(report, Charsets.UTF_8)
                } catch (captureError: Throwable) {
                    Log.e("IlhamCrash", "Could not write last-crash.txt", captureError)
                } finally {
                    if (previous != null) previous.uncaughtException(thread, error)
                    else {
                        Process.killProcess(Process.myPid())
                        exitProcess(1)
                    }
                }
            }
        }
    }

    private companion object {
        @Volatile private var crashCaptureInstalled = false
    }
}

@Composable
private fun IlhamApp(graph: AppGraph, fonts: AppFonts) {
    val controller = rememberNavController()
    val current by controller.currentBackStackEntryAsState()
    val context = LocalContext.current
    val factory = remember(graph, context) { IlhamViewModelFactory(context, graph) }
    val tabs = listOf(
        Tab("prayer", R.string.nav_prayer, AppIconKind.PRAYER),
        Tab("quran", R.string.nav_quran, AppIconKind.QURAN),
        Tab("hadith", R.string.nav_hadith, AppIconKind.HADITH),
        Tab("azkar", R.string.nav_azkar, AppIconKind.AZKAR),
        Tab("settings", R.string.nav_settings, AppIconKind.SETTINGS),
    )
    BoxWithConstraints(Modifier.fillMaxSize()) {
        val compact = maxWidth < 600.dp
        val route = current?.destination?.route?.substringBefore('?')
        fun navigate(tab: String) {
            controller.navigate(tab) { popUpTo("prayer") { saveState=true }; launchSingleTop=true; restoreState=true }
        }
        Scaffold(
            contentWindowInsets=WindowInsets.safeDrawing,
            bottomBar={
                if (compact) NavigationBar {
                    tabs.forEach { tab ->
                        NavigationBarItem(
                            selected=route == tab.route || (tab.route == "prayer" && route == "qibla"),
                            onClick={navigate(tab.route)},
                            icon={AppIcon(tab.icon)},
                            label={Text(stringResource(tab.label), textAlign=TextAlign.Center, maxLines=2)},
                            alwaysShowLabel=false,
                        )
                    }
                }
            },
        ) { padding ->
            Row(Modifier.fillMaxSize().padding(padding)) {
                if (!compact) NavigationRail(windowInsets=WindowInsets(0, 0, 0, 0)) {
                    tabs.forEach { tab ->
                        NavigationRailItem(
                            selected=route == tab.route || (tab.route == "prayer" && route == "qibla"),
                            onClick={navigate(tab.route)},
                            icon={AppIcon(tab.icon)},
                            label={Text(stringResource(tab.label), textAlign=TextAlign.Center, maxLines=2)},
                            alwaysShowLabel=true,
                        )
                    }
                }
                Surface(Modifier.weight(1f).fillMaxSize()) {
                    NavHost(controller, startDestination="prayer") {
                        composable("prayer") { HomeScreen(viewModel(factory=factory), { controller.navigate(it) { launchSingleTop=true } }) }
                        composable("quran") { QuranScreen(viewModel(factory=factory), fonts) }
                        composable("hadith") { HadithScreen(viewModel(factory=factory), fonts) }
                        composable("azkar?filter={filter}", arguments=listOf(navArgument("filter") { type=NavType.IntType; defaultValue=0 })) { entry ->
                            val model: AzkarViewModel = viewModel(factory=factory)
                            val filter = entry.arguments?.getInt("filter") ?: 0
                            LaunchedEffect(filter) { model.filter(filter) }
                            AzkarScreen(model, fonts)
                        }
                        composable("settings?section={section}", arguments=listOf(navArgument("section") { type=NavType.StringType; defaultValue="" })) { entry ->
                            SettingsScreen(viewModel(factory=factory), entry.arguments?.getString("section") ?: "")
                        }
                        composable("qibla") { QiblaScreen(viewModel(factory=factory)) }
                    }
                }
            }
        }
    }
}

private data class Tab(val route: String, val label: Int, val icon: AppIconKind)
