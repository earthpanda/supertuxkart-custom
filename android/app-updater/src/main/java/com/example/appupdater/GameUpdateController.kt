package com.example.appupdater

import android.app.Activity
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch

class GameUpdateController(private val activity: Activity) {
    private val activityScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var scope: CoroutineScope? = null

    fun onStart() {
        val activeScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
        scope = activeScope
        activeScope.launch(Dispatchers.IO) { AppUpdater.cleanupInstalled(activity.applicationContext) }
        AppUpdater.checkAndPrompt(activity, activeScope, REPOSITORY, interactive = false,
            dialogScope = activityScope)
    }

    fun checkManually() {
        val activeScope = scope ?: return
        AppUpdater.checkAndPrompt(activity, activeScope, REPOSITORY, interactive = true,
            dialogScope = activityScope)
    }

    fun onStop() {
        scope?.cancel()
        scope = null
    }

    fun onDestroy() {
        onStop()
        activityScope.cancel()
    }

    private companion object {
        const val REPOSITORY = "earthpanda/supertuxkart-custom"
    }
}
