package com.hosteday.sdk.sample

import android.os.Bundle
import android.util.Log
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.hosteday.sdk.android.HostedayAndroid
import com.hosteday.sdk.core.Hosteday

class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        setContent {
            var isReady by remember { mutableStateOf(Hosteday.isInitialized) }
            var initError by remember { mutableStateOf<String?>(null) }

            LaunchedEffect(Unit) {
                if (!Hosteday.isInitialized) {
                    try {
                        // Reads exclusively from app/src/main/assets/hosteday_config.json
                        HostedayAndroid.initialize(context = this@MainActivity)
                        isReady = true
                    } catch (e: Exception) {
                        Log.e("MainActivity", "SDK Init error: ${e.stackTraceToString()}")
                        initError = "${e::class.simpleName}: ${e.message ?: e.cause}"
                    }
                } else {
                    isReady = true
                }
            }

            if (initError != null) {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text("Init Error: $initError", modifier = Modifier.padding(16.dp))
                }
            } else if (isReady) {
                SampleApp()
            } else {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator()
                }
            }
        }
    }
}
