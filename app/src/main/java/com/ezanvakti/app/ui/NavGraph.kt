package com.ezanvakti.app.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.remember
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.navigation
import androidx.navigation.NavType
import androidx.navigation.navArgument
import com.ezanvakti.app.ui.QiblaScreen
import androidx.hilt.navigation.compose.hiltViewModel
import com.ezanvakti.app.ui.map.MapScreen
import com.ezanvakti.app.ui.map.MapViewModel


sealed class Screen(val route: String) {
    object Main : Screen("main")
    object Quran : Screen("quran")
    object Qibla : Screen("qibla")
    object Settings : Screen("settings")
    object SurahDetail : Screen("surah_detail")
    object ReligiousInfo : Screen("religious_info")
    object ReligiousDays : Screen("religious_days")
    object EsmaulHusna : Screen("esmaul_husna")
    object HijriCalendar : Screen("hijri_calendar")
    object Imsakiye : Screen("imsakiye")
    object Library : Screen("library")
    object Map : Screen("map?autoFind={autoFind}") {
        fun createRoute(autoFind: Boolean) = "map?autoFind=$autoFind"
    }


    object PdfViewer : Screen("pdf_viewer/{bookId}") {
        fun createRoute(bookId: String) = "pdf_viewer/$bookId"
    }
    object ZikirList : Screen("zikir_list")
    object ZikirDetail : Screen("zikir_detail")
    object DuaList : Screen("dua_list")
    object DuaDetail : Screen("dua_detail/{duaId}") {
        fun createRoute(duaId: Int) = "dua_detail/$duaId"
    }
}

@Composable
fun NavGraph(
    navController: NavHostController,
    mainViewModel: MainViewModel,
    quranViewModel: QuranViewModel,
    preferencesManager: com.ezanvakti.app.util.PreferencesManager,
    onLaunchFolderPicker: () -> Unit
) {
    NavHost(
        navController = navController,
        startDestination = Screen.Main.route
    ) {
        composable(Screen.Main.route) {
            MainScreen(viewModel = mainViewModel)
        }
        composable(Screen.Quran.route) {
            QuranScreen(
                viewModel = quranViewModel,
                onSurahClick = { sura ->
                    quranViewModel.loadSurahDetail(sura)
                    navController.navigate(Screen.SurahDetail.route)
                },
                onJuzClick = { juzId ->
                    quranViewModel.loadJuzDetail(juzId)
                    navController.navigate(Screen.SurahDetail.route)
                }
            )
        }
        composable(Screen.SurahDetail.route) {
            SurahDetailScreen(viewModel = quranViewModel, onBack = {
                navController.popBackStack()
            })
        }
        composable(Screen.Qibla.route) {
            QiblaScreen()
        }
        composable(Screen.Settings.route) {
            SettingsScreen(
                viewModel = mainViewModel,
                onLaunchFolderPicker = onLaunchFolderPicker,
                onNavigateToMap = { navController.navigate(Screen.Map.createRoute(false)) }
            )

        }
        composable(Screen.ReligiousInfo.route) {
            ReligiousInfoScreen(
                onNavigateToDays = { navController.navigate(Screen.ReligiousDays.route) },
                onNavigateToEsmaulHusna = { navController.navigate(Screen.EsmaulHusna.route) },
                onNavigateToHijriCalendar = { navController.navigate(Screen.HijriCalendar.route) },
                onNavigateToImsakiye = { navController.navigate(Screen.Imsakiye.route) },
                onNavigateToLibrary = { navController.navigate(Screen.Library.route) },
                onNavigateToZikirmatik = { navController.navigate(Screen.ZikirList.route) },
                onNavigateToMosques = { navController.navigate(Screen.Map.createRoute(true)) },
                onNavigateToDualar = { navController.navigate(Screen.DuaList.route) }
            )

        }
        composable(Screen.EsmaulHusna.route) {
            val esmaViewModel: EsmaulHusnaViewModel = hiltViewModel()
            EsmaulHusnaScreen(
                viewModel = esmaViewModel,
                onBack = { navController.popBackStack() }
            )
        }
        composable(Screen.ReligiousDays.route) {
            val state = mainViewModel.uiState.collectAsState()
            ReligiousDaysScreen(
                appLanguage = state.value.appLanguage,
                onBack = { navController.popBackStack() }
            )
        }
        composable(Screen.HijriCalendar.route) {
            HijriCalendarScreen(
                onBack = { navController.popBackStack() }
            )
        }
        composable(Screen.Imsakiye.route) {
            val imsakiyeViewModel: ImsakiyeViewModel = hiltViewModel()
            ImsakiyeScreen(
                viewModel = imsakiyeViewModel,
                onBack = { navController.popBackStack() }
            )
        }
        composable(Screen.Library.route) {
            val libraryViewModel: LibraryViewModel = hiltViewModel()
            LibraryScreen(
                viewModel = libraryViewModel,
                preferencesManager = preferencesManager,
                onBack = { navController.popBackStack() },
                onNavigateToBook = { bookId ->
                    navController.navigate(Screen.PdfViewer.createRoute(bookId))
                }
            )
        }
        composable(
            route = Screen.PdfViewer.route,
            arguments = listOf(navArgument("bookId") { type = NavType.StringType })
        ) { backStackEntry ->
            val bookId = backStackEntry.arguments?.getString("bookId") ?: ""
            val libraryViewModel: LibraryViewModel = hiltViewModel()
            PdfViewerScreen(
                bookId = bookId,
                viewModel = libraryViewModel,
                preferencesManager = preferencesManager,
                onBack = { navController.popBackStack() }
            )
        }
        navigation(startDestination = Screen.ZikirList.route, route = "zikir_parent") {
            composable(Screen.ZikirList.route) { backStackEntry ->
                val parentEntry = remember(backStackEntry) {
                    navController.getBackStackEntry("zikir_parent")
                }
                val zikirViewModel: ZikirViewModel = hiltViewModel(parentEntry)
                ZikirListScreen(
                    viewModel = zikirViewModel,
                    onBack = { navController.popBackStack() },
                    onNavigateToDetail = { navController.navigate(Screen.ZikirDetail.route) }
                )
            }
            composable(Screen.ZikirDetail.route) { backStackEntry ->
                val parentEntry = remember(backStackEntry) {
                    navController.getBackStackEntry("zikir_parent")
                }
                val zikirViewModel: ZikirViewModel = hiltViewModel(parentEntry)
                ZikirDetailScreen(
                    viewModel = zikirViewModel,
                    onBack = { navController.popBackStack() }
                )
            }
        }
        composable(
            route = Screen.Map.route,
            arguments = listOf(navArgument("autoFind") { type = NavType.StringType; defaultValue = "false" })
        ) { backStackEntry ->
            val autoFind = backStackEntry.arguments?.getString("autoFind") == "true"
            val mapViewModel: MapViewModel = hiltViewModel()
            MapScreen(
                viewModel = mapViewModel,
                autoFind = autoFind,
                onBack = { navController.popBackStack() },
                onLocationConfirmed = { lat, lon, country, city, district ->
                    mainViewModel.onLocationFromMap(lat, lon, country, city, district)
                    navController.popBackStack()
                }
            )
        }
        composable(Screen.DuaList.route) {
            val duaViewModel: DuaViewModel = hiltViewModel()
            DuaListScreen(
                viewModel = duaViewModel,
                onBack = { navController.popBackStack() },
                onNavigateToDetail = { id -> 
                    navController.navigate(Screen.DuaDetail.createRoute(id)) 
                }
            )
        }
        composable(
            route = Screen.DuaDetail.route,
            arguments = listOf(navArgument("duaId") { type = NavType.IntType })
        ) { backStackEntry ->
            val duaId = backStackEntry.arguments?.getInt("duaId") ?: 0
            val duaViewModel: DuaViewModel = hiltViewModel()
            DuaDetailScreen(
                duaId = duaId,
                viewModel = duaViewModel,
                onBack = { navController.popBackStack() }
            )
        }
    }
}
