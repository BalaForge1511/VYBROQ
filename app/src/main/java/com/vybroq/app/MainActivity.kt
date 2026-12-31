package com.vybroq.app

import android.Manifest
import android.content.Intent
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.compose.*
import com.vybroq.app.model.gestures
import com.vybroq.app.motion.MotionService
import com.vybroq.app.ui.screens.*
import com.vybroq.app.ui.theme.VybroqTheme
import com.vybroq.app.viewmodel.MainViewModel
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        val clear = android.graphics.Color.TRANSPARENT
        enableEdgeToEdge(SystemBarStyle.auto(clear, clear), SystemBarStyle.dark(clear))
        super.onCreate(savedInstanceState)
        setContent { VybroqTheme { App() } }
    }
}

@Composable
private fun App(vm: MainViewModel = viewModel()) {
    val nav = rememberNavController()
    val route = nav.currentBackStackEntryAsState().value?.destination?.route
    val pager = rememberPagerState { 4 }
    val scope = rememberCoroutineScope()
    fun tab(page: Int) { scope.launch { pager.animateScrollToPage(page) } }
    val context = LocalContext.current.applicationContext
    val askNotifications = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { }
    LaunchedEffect(vm.monitoring) {
        val service = Intent(context, MotionService::class.java)
        if (vm.monitoring) {
            if (Build.VERSION.SDK_INT >= 33) askNotifications.launch(Manifest.permission.POST_NOTIFICATIONS)
            context.startForegroundService(service)
        } else context.stopService(service)
    }
    val ready = listOf("Vertical shake", "Horizontal shake", "Double tap")
    val armed = vm.automations.count { it.enabled && it.gesture in ready }
    Scaffold(
        topBar = {
            Surface(color = MaterialTheme.colorScheme.surfaceContainer) {
                Text(
                    if (!vm.monitoring) "Motion control is off" else "Listening. Gestures ready: $armed",
                    Modifier.fillMaxWidth().statusBarsPadding().padding(16.dp, 8.dp)
                )
            }
        },
        bottomBar = {
            Column {
                if (route == "tabs") NavigationBar(windowInsets = WindowInsets(0, 0, 0, 0)) {
                    listOf("Home" to "⌂", "Gestures" to "≋", "Automations" to "⚡", "Settings" to "⚙")
                        .forEachIndexed { i, (label, mark) ->
                            NavigationBarItem(pager.currentPage == i, { tab(i) }, { Text(mark) }, label = { Text(label) })
                        }
                }
                Box(Modifier.fillMaxWidth().windowInsetsBottomHeight(WindowInsets.navigationBars).background(Color.Black))
            }
        }
    ) { pad ->
        NavHost(nav, "tabs", Modifier.padding(pad)) {
            composable("tabs") {
                HorizontalPager(pager, Modifier.fillMaxSize()) { page ->
                    when (page) {
                        0 -> Home(vm) { tab(1) }
                        1 -> Library { nav.navigate("configure/$it") }
                        2 -> Automations(vm, { tab(1) }) { nav.navigate("configure/$it") }
                        else -> Settings(vm)
                    }
                }
            }
            composable("configure/{id}") { entry ->
                val id = entry.arguments?.getString("id")?.toIntOrNull() ?: 0
                Configure(vm, gestures[id]) { nav.popBackStack() }
            }
        }
    }
}
