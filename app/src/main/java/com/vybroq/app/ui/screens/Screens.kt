package com.vybroq.app.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.*
import androidx.compose.ui.unit.*
import com.vybroq.app.model.*
import com.vybroq.app.ui.components.*
import com.vybroq.app.viewmodel.MainViewModel

@Composable
private fun Page(content: LazyListScope.() -> Unit) = LazyColumn(Modifier.fillMaxSize(),
    contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp), content = content)

@Composable
fun Home(vm: MainViewModel, browse: () -> Unit) = Page {
    item { Title("VYBROQ"); Text("Move Beyond Touch.") }
    item { Panel {
        Text("Motion control")
        Switch(vm.monitoring, { vm.monitoring = it })
        Text("Shake gestures keep listening in the background. This uses extra battery.")
    } }
    item { Panel {
        Text("Active gestures: ${vm.automations.count { it.enabled }}")
        Text("Configured actions: ${vm.automations.size}")
        Button(browse) { Text("Choose a gesture") }
    } }
}

@Composable
fun Library(open: (Int) -> Unit) {
    var query by rememberSaveable { mutableStateOf("") }
    var category by rememberSaveable { mutableStateOf("All") }
    Page {
        item { Title("Gestures") }
        item { OutlinedTextField(query, { query = it }, Modifier.fillMaxWidth(), label = { Text("Search") }) }
        item { LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(listOf("All", "Shake", "Rotate", "Tilt", "Move")) {
                FilterChip(category == it, { category = it }, { Text(it) })
            }
        } }
        val shown = gestures.filter { (category == "All" || it.category == category) && it.name.contains(query, true) }
        if (shown.isEmpty()) item { Text("No gestures match. Try another search or choose All.") }
        items(shown) { g -> Panel {
            Text("${g.mark}  ${g.name}", style = MaterialTheme.typography.titleMedium)
            Text(g.about)
            OutlinedButton({ open(gestures.indexOf(g)) }) { Text("Configure") }
        } }
    }
}

@Composable
fun Configure(vm: MainViewModel, g: Gesture, done: () -> Unit) {
    val old = vm.automations.find { it.gesture == g.name }
    var action by rememberSaveable { mutableStateOf(old?.action ?: actions[0]) }
    var level by rememberSaveable { mutableFloatStateOf(old?.sensitivity ?: 0.5f) }
    var on by rememberSaveable { mutableStateOf(old?.enabled ?: true) }
    Page {
        item { Title("${g.mark}  ${g.name}"); Text(g.about) }
        item { Text("Sensitivity: ${(level * 100).toInt()}%"); Slider(level, { level = it }) }
        item { Text("Enabled"); Switch(on, { on = it }) }
        item { Text("Action") }
        items(actions) { a -> FilterChip(action == a, { action = a }, { Text(a) }) }
        item { Button({ vm.save(Automation(g.name, action, level, on)); done() }) { Text("Save automation") } }
    }
}

@Composable
fun Automations(vm: MainViewModel, add: () -> Unit, edit: (Int) -> Unit) {
    var deleting by remember { mutableStateOf<Automation?>(null) }
    Page {
        item { Title("Automations"); Button(add) { Text("Add automation") } }
        if (vm.automations.isEmpty()) item { Text("Nothing here yet. Add your first gesture.") }
        items(vm.automations) { a -> Panel {
            Text("${a.gesture}: ${a.action}")
            Switch(a.enabled, { vm.save(a.copy(enabled = it)) })
            Row {
                TextButton({ edit(gestures.indexOfFirst { it.name == a.gesture }) }) { Text("Edit") }
                TextButton({ deleting = a }) { Text("Delete") }
            }
        } }
    }
    deleting?.let { a ->
        AlertDialog({ deleting = null },
            confirmButton = { TextButton({ vm.automations.remove(a); deleting = null }) { Text("Delete") } },
            dismissButton = { TextButton({ deleting = null }) { Text("Keep") } },
            title = { Text("Delete automation?") }, text = { Text("${a.gesture}: ${a.action}") })
    }
}
