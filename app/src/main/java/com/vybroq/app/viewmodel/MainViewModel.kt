package com.vybroq.app.viewmodel

import androidx.compose.runtime.*
import androidx.lifecycle.ViewModel
import com.vybroq.app.model.Automation

// Held in memory only: saving to storage comes in a later stage.
class MainViewModel : ViewModel() {
    var monitoring by mutableStateOf(false)
    val automations = mutableStateListOf<Automation>()

    fun save(a: Automation) {
        val i = automations.indexOfFirst { it.gesture == a.gesture }
        if (i < 0) automations.add(a) else automations[i] = a
    }
}
