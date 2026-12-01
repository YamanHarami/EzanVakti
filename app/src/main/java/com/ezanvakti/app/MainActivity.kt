package com.ezanvakti.app

import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import androidx.activity.compose.setContent
import androidx.lifecycle.lifecycleScope
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalContext
import androidx.appcompat.app.AppCompatDelegate
import androidx.core.os.LocaleListCompat
import com.ezanvakti.app.util.LocaleHelper
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.Modifier
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.navigation.compose.rememberNavController
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import com.ezanvakti.app.ui.NavGraph
import com.ezanvakti.app.ui.QuranViewModel
import com.ezanvakti.app.ui.Screen
import com.ezanvakti.app.ui.theme.EzanVaktiTheme
import com.ezanvakti.app.worker.QuranSyncWorker
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject

@AndroidEntryPoint
class MainActivity : AppCompatActivity() {

    @Inject lateinit var storageRecoveryManager: com.ezanvakti.app.util.StorageRecoveryManager
    @Inject lateinit var preferencesManager: com.ezanvakti.app.util.PreferencesManager

    private lateinit var interactionManager: com.ezanvakti.app.util.ActivityInteractionManager

    override fun onCreate(savedInstanceState: Bundle?) {
        val splashScreen = installSplashScreen()
        super.onCreate(savedInstanceState)
        
        interactionManager = com.ezanvakti.app.util.ActivityInteractionManager(this, preferencesManager, storageRecoveryManager)
        
        interactionManager.checkSafPermissionContinuity()
        enqueueQuranSync()

        setContent {
                val mainViewModel: com.ezanvakti.app.ui.MainViewModel = hiltViewModel()
                val uiState by mainViewModel.uiState.collectAsState()
                val quranViewModel: QuranViewModel = hiltViewModel()
                val isAlarmRinging by com.ezanvakti.app.service.PrayerAudioService.isRinging.collectAsState()
                val alarmTitle by com.ezanvakti.app.service.PrayerAudioService.ringingTitle.collectAsState()
                val alarmMessage by com.ezanvakti.app.service.PrayerAudioService.ringingMessage.collectAsState()

                androidx.compose.runtime.LaunchedEffect(isAlarmRinging) {
                    if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.O_MR1) {
                        setShowWhenLocked(isAlarmRinging)
                        setTurnScreenOn(isAlarmRinging)
                    } else {
                        @Suppress("DEPRECATION")
                        if (isAlarmRinging) {
                            window.addFlags(
                                android.view.WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED or
                                    android.view.WindowManager.LayoutParams.FLAG_TURN_SCREEN_ON
                            )
                        } else {
                            window.clearFlags(
                                android.view.WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED or
                                    android.view.WindowManager.LayoutParams.FLAG_TURN_SCREEN_ON
                            )
                        }
                    }
                }

                    EzanVaktiTheme(
                        darkTheme = when (uiState.themeMode) {
                            "dark" -> true
                            "light" -> false
                            else -> androidx.compose.foundation.isSystemInDarkTheme()
                        }
                    ) {
                        // Sync language with AppCompatDelegate
                        androidx.compose.runtime.LaunchedEffect(uiState.appLanguage) {
                            val currentLocales = AppCompatDelegate.getApplicationLocales()
                            if (uiState.appLanguage != "system") {
                                if (currentLocales.toLanguageTags() != uiState.appLanguage) {
                                    AppCompatDelegate.setApplicationLocales(
                                        LocaleListCompat.forLanguageTags(uiState.appLanguage)
                                    )
                                }
                            } else {
                                if (!currentLocales.isEmpty) {
                                    AppCompatDelegate.setApplicationLocales(LocaleListCompat.getEmptyLocaleList())
                                }
                            }
                        }

                        val navController = rememberNavController()

                    Scaffold(
                        bottomBar = {
                            val navBackStackEntry by navController.currentBackStackEntryAsState()
                            val currentDestination = navBackStackEntry?.destination
                            
                            NavigationBar {
                                val screens = listOf(
                                    Triple(Screen.Main, Icons.Default.Home, stringResource(R.string.nav_prayer_times)),
                                    Triple(Screen.Quran, Icons.Default.Star, stringResource(R.string.nav_quran)),
                                    Triple(Screen.Qibla, Icons.Default.Explore, stringResource(R.string.nav_qibla)),
                                    Triple(Screen.ReligiousInfo, Icons.Default.MenuBook, stringResource(R.string.nav_info)),
                                    Triple(Screen.Settings, Icons.Default.Settings, stringResource(R.string.nav_settings))
                                )
                                
                                screens.forEach { (screen, icon, label) ->
                                    NavigationBarItem(
                                        icon = { Icon(icon, contentDescription = null) },
                                        label = { Text(label, maxLines = 1, softWrap = false, fontSize = 10.sp) },
                                        selected = currentDestination?.hierarchy?.any { it.route == screen.route } == true,
                                        onClick = {
                                            navController.navigate(screen.route) {
                                                popUpTo(navController.graph.findStartDestination().id) {
                                                    saveState = true
                                                }
                                                launchSingleTop = true
                                                restoreState = true
                                            }
                                        }
                                    )
                                }
                            }
                        }
                    )
 { innerPadding ->
                Box(modifier = Modifier.padding(innerPadding)) {
                        androidx.compose.runtime.LaunchedEffect(Unit) {
                            mainViewModel.uiEvent.collect { event ->
                                if (event is com.ezanvakti.app.ui.util.UiEvent.Navigate) {
                                    navController.navigate(event.route) {
                                        popUpTo(navController.graph.findStartDestination().id) {
                                            saveState = true
                                        }
                                        launchSingleTop = true
                                        restoreState = true
                                    }
                                }
                            }
                        }

                        NavGraph(
                            navController = navController,
                            mainViewModel = mainViewModel,
                            quranViewModel = quranViewModel,
                            preferencesManager = this@MainActivity.preferencesManager,
                            onLaunchFolderPicker = { interactionManager.launchFolderPicker() }
                        )

                        if (isAlarmRinging) {
                            androidx.compose.material3.AlertDialog(
                                onDismissRequest = {
                                    com.ezanvakti.app.service.PrayerAudioService.stopAlarm(this@MainActivity)
                                },
                                icon = {
                                    Icon(
                                        imageVector = Icons.Default.Notifications,
                                        contentDescription = null,
                                        tint = androidx.compose.material3.MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(40.dp)
                                    )
                                },
                                title = {
                                    Text(
                                        text = alarmTitle.ifEmpty { stringResource(R.string.app_name) },
                                        fontWeight = androidx.compose.ui.text.font.FontWeight.Bold,
                                        textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                },
                                text = {
                                    androidx.compose.foundation.layout.Column(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalAlignment = androidx.compose.ui.Alignment.CenterHorizontally
                                    ) {
                                        if (alarmMessage.isNotEmpty()) {
                                            Text(
                                                text = alarmMessage,
                                                textAlign = androidx.compose.ui.text.style.TextAlign.Center
                                            )
                                            androidx.compose.foundation.layout.Spacer(
                                                modifier = Modifier.height(20.dp)
                                            )
                                        }
                                        androidx.compose.material3.Button(
                                            onClick = {
                                                com.ezanvakti.app.service.PrayerAudioService.stopAlarm(this@MainActivity)
                                            },
                                            colors = androidx.compose.material3.ButtonDefaults.buttonColors(
                                                containerColor = androidx.compose.ui.graphics.Color(0xFFD32F2F),
                                                contentColor = androidx.compose.ui.graphics.Color.White
                                            ),
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(52.dp),
                                            shape = androidx.compose.foundation.shape.RoundedCornerShape(14.dp)
                                        ) {
                                            Text(
                                                text = stringResource(R.string.stop_alarm),
                                                fontWeight = androidx.compose.ui.text.font.FontWeight.ExtraBold,
                                                fontSize = 16.sp
                                            )
                                        }
                                        androidx.compose.foundation.layout.Spacer(
                                            modifier = Modifier.height(8.dp)
                                        )
                                        androidx.compose.material3.TextButton(
                                            onClick = {
                                                com.ezanvakti.app.service.PrayerAudioService.stopAlarm(this@MainActivity)
                                                moveTaskToBack(true)
                                            },
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Text(text = stringResource(R.string.stop_and_minimize))
                                        }
                                    }
                                },
                                confirmButton = {}
                            )
                        }
                    }
                }
            }
        }
    }

    override fun onKeyDown(keyCode: Int, event: android.view.KeyEvent?): Boolean {
        if (com.ezanvakti.app.service.PrayerAudioService.isRinging.value &&
            (keyCode == android.view.KeyEvent.KEYCODE_VOLUME_DOWN ||
                keyCode == android.view.KeyEvent.KEYCODE_VOLUME_UP)
        ) {
            com.ezanvakti.app.service.PrayerAudioService.stopAlarm(this)
            return true
        }
        return super.onKeyDown(keyCode, event)
    }

    private fun enqueueQuranSync() {
        val workRequest = androidx.work.OneTimeWorkRequestBuilder<QuranSyncWorker>()
            .setConstraints(
                androidx.work.Constraints.Builder()
                    .setRequiredNetworkType(androidx.work.NetworkType.CONNECTED)
                    .build()
            )
            .build()
        
        androidx.work.WorkManager.getInstance(this).enqueueUniqueWork(
            "QuranMetadataSync",
            androidx.work.ExistingWorkPolicy.KEEP,
            workRequest
        )
    }
}
