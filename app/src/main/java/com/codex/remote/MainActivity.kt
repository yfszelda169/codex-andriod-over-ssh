package com.codex.remote

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.lifecycle.viewmodel.compose.viewModel
import com.codex.remote.ui.CodexRemoteApp

class MainActivity : ComponentActivity() {
    private var appViewModel: AppViewModel? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val vm: AppViewModel = viewModel()
            this.appViewModel = vm
            CodexRemoteApp(vm)
        }
    }

    override fun onResume() {
        super.onResume()
        appViewModel?.onAppResumed()
    }

    override fun onStop() {
        appViewModel?.onAppBackgrounded()
        super.onStop()
    }
}
