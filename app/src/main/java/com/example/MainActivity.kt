package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.ui.HikRouterApp
import com.example.ui.RouterViewModel
import com.example.ui.RouterViewModelFactory

class MainActivity : ComponentActivity() {
  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    enableEdgeToEdge()
    setContent {
      val routerViewModel: RouterViewModel =
        viewModel(factory = RouterViewModelFactory(applicationContext))
      HikRouterApp(viewModel = routerViewModel)
    }
  }
}
