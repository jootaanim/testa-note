package com.jootaanim.testanote

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent

class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val store = TestaStore(applicationContext)
        setContent {
            TestaTheme {
                TestaApp(store = store)
            }
        }
    }
}
