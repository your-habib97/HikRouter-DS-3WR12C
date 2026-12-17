package com.example

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.monitor.IntruderNotificationHelper
import com.example.ui.HikRouterApp
import com.example.ui.RouterViewModel
import com.example.ui.RouterViewModelFactory

class MainActivity : ComponentActivity() {
  private var pendingRoute by mutableStateOf<String?>(null)

  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    enableEdgeToEdge()
    pendingRoute = intent?.getStringExtra(IntruderNotificationHelper.EXTRA_NAV_ROUTE)
    setContent {
      val routerViewModel: RouterViewModel =
        viewModel(factory = RouterViewModelFactory(applicationContext))
      HikRouterApp(
        viewModel = routerViewModel,
        pendingRoute = pendingRoute,
        onConsumePendingRoute = { pendingRoute = null },
      )
    }
  }

  override fun onNewIntent(intent: Intent) {
    super.onNewIntent(intent)
    setIntent(intent)
    pendingRoute = intent.getStringExtra(IntruderNotificationHelper.EXTRA_NAV_ROUTE)
  }
}
