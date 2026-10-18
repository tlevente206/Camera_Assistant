package com.example.cameraassistant

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.compose.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import androidx.compose.material.icons.filled.Map
import androidx.activity.enableEdgeToEdge
import androidx.compose.material.icons.filled.Settings
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import com.example.cameraassistant.ui.theme.CameraAssistantTheme
import android.annotation.SuppressLint
import android.bluetooth.BluetoothManager
import android.content.Context
import java.util.UUID

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen()

        super.onCreate(savedInstanceState)

        enableEdgeToEdge()

        setContent {
            CameraAssistantTheme {
                Surface(
                    modifier = Modifier.fillMaxSize()
                ) {
                    MainAppScreen()
                }
            }
        }
    }
}

sealed class BottomNavItem(val route: String, val icon: ImageVector, val label: String) {
    object Weather : BottomNavItem("weather", Icons.Default.WbSunny, "Időjárás")
    object Camera : BottomNavItem("camera", Icons.Default.CameraAlt, "Kamera")
    object Map : BottomNavItem("map", Icons.Default.Map, "Térkép")
    object AI : BottomNavItem("ai", Icons.Default.Star, "AI Labor")
    object Settings : BottomNavItem("settings", Icons.Default.Settings, "Beállítások")
}




@Composable
fun MainAppScreen() {
    val navController = rememberNavController()
    MainBackground {
        Scaffold(
            containerColor = Color.Transparent,
            bottomBar = { AppBottomNavigation(navController = navController) }
        ) { innerPadding ->
            NavHost(navController = navController, startDestination = BottomNavItem.Weather.route, modifier = Modifier.padding(innerPadding)) {
                composable(BottomNavItem.Weather.route) { WeatherScreen() }
                composable(BottomNavItem.Camera.route) { CameraScreen() }
                composable(BottomNavItem.Map.route) { MapScreen() }
                composable(BottomNavItem.AI.route) { AIScreen() }
                composable(BottomNavItem.Settings.route) { SettingsScreen() } // <--- ÚJ SOR
            }
        }
    }
}

@Composable
fun AppBottomNavigation(navController: NavHostController) {
    val items = listOf(BottomNavItem.Weather, BottomNavItem.Camera, BottomNavItem.Map, BottomNavItem.AI, BottomNavItem.Settings)
    NavigationBar(containerColor = Color.Black.copy(alpha = 0.3f), tonalElevation = 0.dp) {
        val navBackStackEntry by navController.currentBackStackEntryAsState()
        val currentRoute = navBackStackEntry?.destination?.route
        items.forEach { item ->
            val selected = currentRoute == item.route
            NavigationBarItem(
                icon = { Icon(item.icon, contentDescription = item.label, tint = if (selected) Color(0xFFFFB74D) else Color.White.copy(alpha = 0.6f)) },
                label = { Text(item.label, color = if (selected) Color(0xFFFFB74D) else Color.White.copy(alpha = 0.6f)) },
                selected = selected,
                colors = NavigationBarItemDefaults.colors(indicatorColor = Color.White.copy(alpha = 0.1f)),
                onClick = { navController.navigate(item.route) { popUpTo(navController.graph.findStartDestination().id) { saveState = true }; launchSingleTop = true; restoreState = true } }
            )
        }
    }
}

@Preview(showBackground = true, showSystemUi = true)
@Composable
fun MainAppPreview() {
    MaterialTheme {
        MainAppScreen()
    }
}

@SuppressLint("MissingPermission")
suspend fun sendBluetoothCommand(context: Context): String = withContext(Dispatchers.IO) {
    try {
        val bluetoothManager = context.getSystemService(Context.BLUETOOTH_SERVICE) as BluetoothManager
        val adapter = bluetoothManager.adapter ?: return@withContext "Nincs Bluetooth adapter"

        val piMacAddress = "88:A2:9E:79:FB:8E"
        val device = adapter.getRemoteDevice(piMacAddress)

        val uuid = UUID.fromString("00001101-0000-1000-8000-00805F9B34FB")
        val socket = device.createRfcommSocketToServiceRecord(uuid)

        socket.connect()

        socket.outputStream.write("CAPTURE".toByteArray())
        
        val buffer = ByteArray(1024)
        val bytes = socket.inputStream.read(buffer)
        val response = String(buffer, 0, bytes)

        socket.close()
        return@withContext response
    } catch (e: Exception) {
        return@withContext "Hiba: ${e.message}"
    }
}