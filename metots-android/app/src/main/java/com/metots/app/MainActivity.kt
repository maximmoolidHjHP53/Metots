package com.metots.app

import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import com.metots.app.diagnosis.MetotsCrashVault
import com.metots.app.diagnosis.MetotsDiagnosisScreen
import com.metots.feature.chat.ui.MetotsAppRoot

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        MetotsCrashVault.install(this)
        enableEdgeToEdge(SystemBarStyle.dark(Color.TRANSPARENT), SystemBarStyle.dark(Color.TRANSPARENT))
        super.onCreate(savedInstanceState)
        setContent {
            var showDiagnosis by remember { mutableStateOf(true) }
            if (showDiagnosis) {
                MetotsDiagnosisScreen(onEnterApp = { showDiagnosis = false })
            } else {
                MetotsAppRoot()
            }
        }
    }
}
