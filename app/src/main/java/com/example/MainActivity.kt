package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.data.prefs.RouterPreferences
import com.example.ui.HikRouterApp
import com.example.ui.RouterViewModel
import com.example.ui.RouterViewModelFactory

class MainActivity : ComponentActivity() {
  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    enableEdgeToEdge()
    val preferences = RouterPreferences(applicationContext)
    setContent {
      val routerViewModel: RouterViewModel =
        viewModel(factory = RouterViewModelFactory(preferences))
      HikRouterApp(viewModel = routerViewModel)
    }
  }
}
