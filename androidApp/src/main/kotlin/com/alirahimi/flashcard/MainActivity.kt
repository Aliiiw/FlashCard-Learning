package com.alirahimi.flashcard

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.alirahimi.flashcard.distribution.onMainActivityCreated
import com.alirahimi.flashcard.distribution.onMainActivityDestroyed

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        onMainActivityCreated(this)

        setContent {
            App()
        }
    }

    override fun onDestroy() {
        onMainActivityDestroyed(this)
        super.onDestroy()
    }
}
