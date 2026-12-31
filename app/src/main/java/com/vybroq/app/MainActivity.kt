package com.vybroq.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.viewmodel.compose.viewModel
import com.vybroq.app.motion.MotionEngine
import androidx.navigation.compose.*
import com.vybroq.app.model.gestures
import com.vybroq.app.ui.screens.*
import com.vybroq.app.ui.theme.VybroqTheme
import com.vybroq.app.viewmodel.MainViewModel

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { VybroqTheme { App() } }
    }
}

@Composable
private fun App(vm: MainViewModel = viewModel()) {
    val nav = rememberNavController()
    val current = nav.currentBackStackEntryAsState().value?.destination?.route
    val context = LocalContext.current.applicationContext
    LifecycleResumeEffect(vm.monitoring) {
        val engine = if (vm.monitoring) MotionEngine(context) { vm.automations }.also { it.start() } else null
        onPauseOrDispose { engine?.stop() }
    }
    fun tab(route: String) = nav.navigate(route) {
        popUpTo("home"); launchSingleTop = true
    }
    Scaffold(bottomBar = {
        NavigationBar {
            listOf(Triple("home", "Home", "⌂"), Triple("gestures", "Gestures", "≋"),
                Triple("automations", "Automations", "⚡")).forEach { (route, label, mark) ->
                NavigationBarItem(current == route, { tab(route) }, { Text(mark) }, label = { Text(label) })
            }
        }
    }) { pad ->
        NavHost(nav, "home", Modifier.padding(pad)) {
            composable("home") { Home(vm) { tab("gestures") } }
            composable("gestures") { Library { nav.navigate("configure/$it") } }
            composable("automations") { Automations(vm, { tab("gestures") }) { nav.navigate("configure/$it") } }
            composable("configure/{id}") { entry ->
                val id = entry.arguments?.getString("id")?.toIntOrNull() ?: 0
                Configure(vm, gestures[id]) { nav.popBackStack() }
            }
        }
    }
}
