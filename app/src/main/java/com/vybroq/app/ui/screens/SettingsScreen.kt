package com.vybroq.app.ui.screens

import android.Manifest
import android.content.Intent
import android.provider.ContactsContract.CommonDataKinds.Phone
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.vybroq.app.model.Automation
import com.vybroq.app.ui.components.*
import com.vybroq.app.viewmodel.MainViewModel

private fun clean(text: String) = text.replace(Regex("[|\\[\\]]"), " ")

@Composable
fun Settings(vm: MainViewModel) {
    val context = LocalContext.current
    var trigger by rememberSaveable { mutableStateOf("") }
    var pickingApp by remember { mutableStateOf(false) }
    fun bind(action: String) {
        val old = vm.automations.find { it.gesture == trigger }
        vm.save(Automation(trigger, action, old?.sensitivity ?: 0.5f, true))
    }
    val callPermission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { }
    val contactPicker = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
        val uri = result.data?.data ?: return@rememberLauncherForActivityResult
        context.contentResolver.query(uri, arrayOf(Phone.DISPLAY_NAME, Phone.NUMBER), null, null, null)?.use {
            if (it.moveToFirst()) {
                bind("Call ${clean(it.getString(0))} [tel:${clean(it.getString(1))}]")
                callPermission.launch(Manifest.permission.CALL_PHONE)
            }
        }
    }

    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item { Title("Settings"); Text("Choose what each trigger does. Changes save automatically.") }
        items(listOf("Vertical shake", "Horizontal shake", "Double tap")) { name ->
            val current = vm.automations.find { it.gesture == name }
            Panel {
                Text(name, style = MaterialTheme.typography.titleMedium)
                Text(current?.action?.substringBefore(" [") ?: "Not set")
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button({ trigger = name; pickingApp = true }) { Text("Choose app") }
                    OutlinedButton({
                        trigger = name
                        runCatching { contactPicker.launch(Intent(Intent.ACTION_PICK, Phone.CONTENT_URI)) }
                    }) { Text("Choose contact") }
                }
                if (current != null) {
                    Switch(current.enabled, { vm.save(current.copy(enabled = it)) })
                    TextButton({ vm.automations.remove(current) }) { Text("Remove") }
                }
            }
        }
    }

    if (pickingApp) {
        val apps = remember {
            val pm = context.packageManager
            pm.queryIntentActivities(Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER), 0)
                .map { it.loadLabel(pm).toString() to it.activityInfo.packageName }
                .sortedBy { it.first.lowercase() }
        }
        AlertDialog(
            onDismissRequest = { pickingApp = false },
            confirmButton = { TextButton({ pickingApp = false }) { Text("Cancel") } },
            title = { Text("Open which app?") },
            text = {
                LazyColumn(Modifier.heightIn(max = 400.dp)) {
                    items(apps) { (label, pkg) ->
                        TextButton({ bind("Open ${clean(label)} [app:$pkg]"); pickingApp = false }) { Text(label) }
                    }
                }
            }
        )
    }
}
