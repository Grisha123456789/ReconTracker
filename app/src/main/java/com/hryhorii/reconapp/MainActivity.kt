package com.hryhorii.reconapp

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.ui.Modifier
import com.hryhorii.reconapp.ui.navigation.ReconNavGraph
import com.hryhorii.reconapp.ui.theme.ReconTrackerTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val repository = (application as App).repository
        setContent {
            ReconTrackerTheme {
                Surface(modifier = Modifier.fillMaxSize()) {
                    ReconNavGraph(repository = repository)
                }
            }
        }
    }
}
