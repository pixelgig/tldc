package com.tldc.owner

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.lifecycle.viewmodel.compose.viewModel
import com.tldc.owner.ui.OwnerApp
import com.tldc.owner.ui.OwnerViewModel
import com.tldc.owner.ui.TldcTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen()
        super.onCreate(savedInstanceState)
        setContent {
            TldcTheme {
                val vm: OwnerViewModel = viewModel()
                OwnerApp(vm)
            }
        }
    }
}
