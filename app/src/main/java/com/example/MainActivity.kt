package com.example

import android.Manifest
import android.app.Activity
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.windowsizeclass.ExperimentalMaterial3WindowSizeClassApi
import androidx.compose.material3.windowsizeclass.WindowWidthSizeClass
import androidx.compose.material3.windowsizeclass.calculateWindowSizeClass
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.ui.VpnOneShotEvent
import com.example.ui.VpnViewModel
import com.example.ui.navigation.SettingsRoute
import com.example.ui.navigation.ShieldRoute
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.ShieldHomeScreen
import com.example.ui.theme.VeilVpnTheme

class MainActivity : ComponentActivity() {

  @OptIn(ExperimentalMaterial3WindowSizeClassApi::class)
  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    enableEdgeToEdge()
    setContent {
      val windowSizeClass = calculateWindowSizeClass(this)
      VeilVpnTheme {
        VeilVpnApp(widthSizeClass = windowSizeClass.widthSizeClass)
      }
    }
  }
}

@Composable
fun VeilVpnApp(
  widthSizeClass: WindowWidthSizeClass,
  viewModel: VpnViewModel =
    viewModel(
      factory =
        ViewModelProvider.AndroidViewModelFactory.getInstance(
          LocalContext.current.applicationContext as android.app.Application
        )
    ),
) {
  val context = LocalContext.current
  val lifecycleOwner = LocalLifecycleOwner.current
  val uiState by viewModel.uiState.collectAsStateWithLifecycle()
  val navController = rememberNavController()
  val navBackStackEntry by navController.currentBackStackEntryAsState()
  val currentDestination = navBackStackEntry?.destination
  val snackbarHostState = remember { SnackbarHostState() }

  var notificationsEnabled by remember {
    mutableStateOf(hasNotificationPermission(context))
  }

  DisposableEffect(lifecycleOwner, context) {
    val observer = LifecycleEventObserver { _, event ->
      if (event == Lifecycle.Event.ON_RESUME) {
        notificationsEnabled = hasNotificationPermission(context)
      }
    }
    lifecycleOwner.lifecycle.addObserver(observer)
    onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
  }

  val notificationPermissionLauncher =
    rememberLauncherForActivityResult(
      contract = ActivityResultContracts.RequestPermission(),
    ) { granted ->
      notificationsEnabled = granted || hasNotificationPermission(context)
    }

  val vpnConsentLauncher =
    rememberLauncherForActivityResult(
      contract = ActivityResultContracts.StartActivityForResult(),
    ) { result ->
      viewModel.onVpnConsentResult(result.resultCode == Activity.RESULT_OK)
    }

  LaunchedEffect(viewModel) {
    viewModel.events.collect { event ->
      when (event) {
        is VpnOneShotEvent.RequestVpnConsent -> vpnConsentLauncher.launch(event.intent)
      }
    }
  }

  val errorMessage = uiState.telemetry.errorMessage
  LaunchedEffect(errorMessage) {
    if (!errorMessage.isNullOrBlank()) {
      snackbarHostState.showSnackbar(errorMessage)
      viewModel.onDismissError()
    }
  }

  val useNavRail = widthSizeClass != WindowWidthSizeClass.Compact
  val isShieldSelected = currentDestination?.hasRoute<ShieldRoute>() != false
  val isSettingsSelected = currentDestination?.hasRoute<SettingsRoute>() == true

  val navigateToShield: () -> Unit = {
    navController.navigate(ShieldRoute) {
      popUpTo(navController.graph.findStartDestination().id) { saveState = true }
      launchSingleTop = true
      restoreState = true
    }
  }

  val navigateToSettings: () -> Unit = {
    navController.navigate(SettingsRoute) {
      popUpTo(navController.graph.findStartDestination().id) { saveState = true }
      launchSingleTop = true
      restoreState = true
    }
  }

  val requestNotificationPermissionIfNeeded: () -> Unit = {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !notificationsEnabled) {
      notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
    }
  }

  Scaffold(
    modifier = Modifier.fillMaxSize(),
    containerColor = MaterialTheme.colorScheme.background,
    contentWindowInsets = WindowInsets.safeDrawing,
    snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
    bottomBar = {
      if (!useNavRail) {
        NavigationBar(containerColor = MaterialTheme.colorScheme.surface) {
          NavigationBarItem(
            selected = isShieldSelected,
            onClick = navigateToShield,
            icon = {
              Icon(
                imageVector = if (isShieldSelected) Icons.Rounded.Shield else Icons.Outlined.Shield,
                contentDescription = stringResource(R.string.nav_shield),
              )
            },
            label = { Text(stringResource(R.string.nav_shield)) },
            modifier = Modifier.testTag("nav_shield"),
          )
          NavigationBarItem(
            selected = isSettingsSelected,
            onClick = navigateToSettings,
            icon = {
              Icon(
                imageVector =
                  if (isSettingsSelected) Icons.Rounded.Settings else Icons.Outlined.Settings,
                contentDescription = stringResource(R.string.nav_settings),
              )
            },
            label = { Text(stringResource(R.string.nav_settings)) },
            modifier = Modifier.testTag("nav_settings"),
          )
        }
      }
    },
  ) { innerPadding ->
    Row(modifier = Modifier.fillMaxSize().padding(innerPadding)) {
      if (useNavRail) {
        NavigationRail(containerColor = MaterialTheme.colorScheme.surface) {
          NavigationRailItem(
            selected = isShieldSelected,
            onClick = navigateToShield,
            icon = {
              Icon(
                imageVector = if (isShieldSelected) Icons.Rounded.Shield else Icons.Outlined.Shield,
                contentDescription = stringResource(R.string.nav_shield),
              )
            },
            label = { Text(stringResource(R.string.nav_shield)) },
            modifier = Modifier.testTag("nav_rail_shield"),
          )
          NavigationRailItem(
            selected = isSettingsSelected,
            onClick = navigateToSettings,
            icon = {
              Icon(
                imageVector =
                  if (isSettingsSelected) Icons.Rounded.Settings else Icons.Outlined.Settings,
                contentDescription = stringResource(R.string.nav_settings),
              )
            },
            label = { Text(stringResource(R.string.nav_settings)) },
            modifier = Modifier.testTag("nav_rail_settings"),
          )
        }
      }

      NavHost(
        navController = navController,
        startDestination = ShieldRoute,
        modifier = Modifier.weight(1f).fillMaxSize(),
      ) {
        composable<ShieldRoute> {
          ShieldHomeScreen(
            uiState = uiState,
            widthSizeClass = widthSizeClass,
            onToggleConnection = {
              requestNotificationPermissionIfNeeded()
              viewModel.onToggleConnection()
            },
            onSelectRegion = viewModel::onSelectRegion,
          )
        }
        composable<SettingsRoute> {
          SettingsScreen(
            autoConnectOnStartup = uiState.autoConnectOnStartup,
            notificationsEnabled = notificationsEnabled,
            onAutoConnectChanged = viewModel::onSetAutoConnectOnStartup,
            onRequestNotificationPermission = requestNotificationPermissionIfNeeded,
          )
        }
      }
    }
  }
}

private fun hasNotificationPermission(context: android.content.Context): Boolean {
  return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
    ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) ==
      PackageManager.PERMISSION_GRANTED
  } else {
    true
  }
}
