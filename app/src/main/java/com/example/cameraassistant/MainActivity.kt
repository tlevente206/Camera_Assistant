package com.example.cameraassistant

import android.Manifest
import android.content.pm.PackageManager
import android.location.Geocoder
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.compose.*
import com.google.android.gms.location.LocationServices
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.Locale

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MaterialTheme {
                MainAppScreen()
            }
        }
    }
}

sealed class BottomNavItem(val route: String, val icon: ImageVector, val label: String) {
    object Weather : BottomNavItem("weather", Icons.Default.WbSunny, "Időjárás")
    object Camera : BottomNavItem("camera", Icons.Default.CameraAlt, "Kamera")
    object Map : BottomNavItem("map", Icons.Default.Map, "Térkép")
    object AI : BottomNavItem("ai", Icons.Default.Star, "AI Labor")
}

@Composable
fun MainBackground(content: @Composable () -> Unit) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                brush = Brush.verticalGradient(
                    colors = listOf(Color(0xFF1A1C29), Color(0xFF321E30), Color(0xFF4A2832), Color(0xFF743A36))
                )
            )
    ) { content() }
}

@Composable
fun GlassCard(modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp)
            .shadow(12.dp, RoundedCornerShape(28.dp), clip = false, ambientColor = Color.Black.copy(alpha = 0.5f), spotColor = Color.Black.copy(alpha = 0.5f))
            .clip(RoundedCornerShape(28.dp))
            .background(Color.White.copy(alpha = 0.07f))
            .border(1.dp, Brush.verticalGradient(listOf(Color.White.copy(alpha = 0.15f), Color.White.copy(alpha = 0.02f))), RoundedCornerShape(28.dp))
    ) {
        Column(modifier = Modifier.padding(24.dp), content = content)
    }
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
            }
        }
    }
}

@Composable
fun AppBottomNavigation(navController: NavHostController) {
    val items = listOf(BottomNavItem.Weather, BottomNavItem.Camera, BottomNavItem.Map, BottomNavItem.AI)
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

@Suppress("DEPRECATION")
@Composable
fun WeatherScreen(viewModel: WeatherViewModel = viewModel()) {
    val pagerState = rememberPagerState(pageCount = { 3 })
    val context = LocalContext.current
    var locationName by remember { mutableStateOf("Helyzet keresése...") }
    val fusedLocationClient = remember { LocationServices.getFusedLocationProviderClient(context) }

    val permissionLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { permissions ->
        val isGranted = permissions[Manifest.permission.ACCESS_FINE_LOCATION] == true || permissions[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        if (isGranted && ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED) {
            fusedLocationClient.lastLocation.addOnSuccessListener { location ->
                if (location != null) {
                    viewModel.getLiveWeather(location.latitude, location.longitude)
                    CoroutineScope(Dispatchers.IO).launch {
                        try {
                            val geocoder = Geocoder(context, Locale.getDefault())
                            val addresses = geocoder.getFromLocation(location.latitude, location.longitude, 1)
                            if (!addresses.isNullOrEmpty()) {
                                val address = addresses[0]
                                val resolvedName = address.locality ?: address.subAdminArea ?: address.adminArea ?: "Ismeretlen régió"
                                withContext(Dispatchers.Main) { locationName = resolvedName }
                            }
                        } catch (e: Exception) { withContext(Dispatchers.Main) { locationName = "Ismeretlen hely" } }
                    }
                } else {
                    viewModel.getLiveWeather(47.53, 21.62)
                    locationName = "Debrecen (Alapértelmezett)"
                }
            }
        } else {
            viewModel.getLiveWeather(47.53, 21.62)
            locationName = "Debrecen (Alapértelmezett)"
        }
    }

    LaunchedEffect(Unit) {
        permissionLauncher.launch(arrayOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION))
    }

    Column(modifier = Modifier.fillMaxSize().padding(top = 24.dp)) {
        Column(modifier = Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(locationName, fontSize = 28.sp, fontWeight = FontWeight.Bold, color = Color.White)
            Text("Jelenlegi helyzeted", fontSize = 14.sp, color = Color.White.copy(alpha = 0.6f))
        }

        Spacer(modifier = Modifier.height(16.dp))

        HorizontalPager(state = pagerState, modifier = Modifier.weight(1f)) { page ->
            when (page) {
                0 -> WeatherForecastPage(uiState = viewModel.weatherUiState, onRetry = {
                    if (ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED) {
                        fusedLocationClient.lastLocation.addOnSuccessListener { loc -> if (loc != null) viewModel.getLiveWeather(loc.latitude, loc.longitude) }
                    }
                })
                1 -> AlpenglowPage()
                2 -> PiSensorPage()
            }
        }

        Row(modifier = Modifier.fillMaxWidth().padding(bottom = 16.dp), horizontalArrangement = Arrangement.Center) {
            repeat(3) { iteration ->
                val color = if (pagerState.currentPage == iteration) Color.White else Color.White.copy(alpha = 0.3f)
                Box(modifier = Modifier.padding(4.dp).clip(CircleShape).background(color).size(8.dp))
            }
        }
    }
}

// IKONOK BEÁLLÍTÁSA EMOJIK HELYETT
@Composable
fun getWeatherIconVector(iconType: WeatherIconType): ImageVector {
    return when (iconType) {
        WeatherIconType.SUN -> Icons.Default.WbSunny
        WeatherIconType.MOON -> Icons.Default.Nightlight
        WeatherIconType.CLOUD -> Icons.Default.Cloud
        WeatherIconType.RAIN -> Icons.Default.WaterDrop
        WeatherIconType.SNOW -> Icons.Default.AcUnit
        WeatherIconType.STORM -> Icons.Default.FlashOn
        WeatherIconType.FOG -> Icons.Default.BlurOn
        WeatherIconType.SUNRISE, WeatherIconType.SUNSET -> Icons.Default.WbTwilight
    }
}

@Composable
fun WeatherForecastPage(uiState: WeatherUiState, onRetry: () -> Unit) {
    Column(modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()), horizontalAlignment = Alignment.CenterHorizontally) {
        when (uiState) {
            is WeatherUiState.Loading -> {
                GlassCard { Box(modifier = Modifier.fillMaxWidth().padding(16.dp), contentAlignment = Alignment.Center) { CircularProgressIndicator(color = Color.White) } }
            }
            is WeatherUiState.Success -> {
                GlassCard {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Column {
                            Text("${uiState.temperature}°C", fontSize = 54.sp, fontWeight = FontWeight.Light, color = Color.White)
                            Text(uiState.condition, fontSize = 16.sp, color = Color.White.copy(alpha = 0.8f))
                        }
                        Icon(if (uiState.condition == "Tiszta égbolt") Icons.Default.WbSunny else Icons.Default.Cloud, contentDescription = null, tint = Color(0xFFFFB74D), modifier = Modifier.size(64.dp))
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                GlassCard {
                    Text("Óránkénti előrejelzés", fontSize = 16.sp, fontWeight = FontWeight.Bold, color = Color.White)
                    Spacer(modifier = Modifier.height(16.dp))

                    LazyRow(horizontalArrangement = Arrangement.spacedBy(16.dp), modifier = Modifier.fillMaxWidth()) {
                        items(uiState.hourlyForecasts) { forecast ->
                            Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.width(65.dp).padding(vertical = 4.dp)) {
                                Text(forecast.temperature, fontSize = if (forecast.isSpecial) 11.sp else 16.sp, color = if (forecast.isSpecial) Color(0xFFFFB74D) else Color.White, fontWeight = if (forecast.isSpecial) FontWeight.Bold else FontWeight.Medium, maxLines = 1)
                                Spacer(modifier = Modifier.height(8.dp))
                                // MODERN IKON KIRAJZOLÁSA
                                Icon(
                                    imageVector = getWeatherIconVector(forecast.iconType),
                                    contentDescription = null,
                                    tint = if (forecast.iconType == WeatherIconType.SUN || forecast.isSpecial) Color(0xFFFFB74D) else Color.White.copy(alpha = 0.8f),
                                    modifier = Modifier.size(28.dp)
                                )
                                Spacer(modifier = Modifier.height(8.dp))
                                Text(forecast.time, fontSize = 13.sp, color = if (forecast.isSpecial) Color(0xFFFFB74D) else Color.White.copy(alpha = 0.6f), fontWeight = if (forecast.isSpecial) FontWeight.Bold else FontWeight.Normal)
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                GlassCard {
                    Text("7 Napos Előrejelzés", fontSize = 18.sp, fontWeight = FontWeight.Bold, color = Color.White)
                    Spacer(modifier = Modifier.height(16.dp))

                    uiState.dailyForecasts.forEachIndexed { index, forecast ->
                        Row(modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text(forecast.dayName, color = Color.White, modifier = Modifier.weight(1f))

                            // MODERN IKON KIRAJZOLÁSA
                            Icon(
                                imageVector = getWeatherIconVector(forecast.iconType),
                                contentDescription = null,
                                tint = if (forecast.iconType == WeatherIconType.SUN) Color(0xFFFFB74D) else Color.White.copy(alpha = 0.8f),
                                modifier = Modifier.size(24.dp)
                            )

                            Spacer(modifier = Modifier.width(16.dp))
                            Text("${forecast.maxTemp}° / ${forecast.minTemp}°", color = Color.White, fontWeight = FontWeight.Medium)
                        }
                        if (index != uiState.dailyForecasts.size - 1) {
                            HorizontalDivider(color = Color.White.copy(alpha = 0.1f), thickness = 1.dp)
                        }
                    }
                }
            }
            is WeatherUiState.Error -> {
                GlassCard {
                    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
                        Text(uiState.message, color = Color.Red, fontSize = 14.sp)
                        Spacer(modifier = Modifier.height(8.dp))
                        Button(onClick = onRetry) { Text("Újra") }
                    }
                }
            }
        }
    }
}

// ---------------- AL-OLDALAK (EGYELŐRE STATIKUS VÁZLATOK) ----------------
@Composable
fun AlpenglowPage() {
    Column(modifier = Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally) {
        GlassCard {
            Text("Alpenglow Előrejelzés", fontSize = 18.sp, fontWeight = FontWeight.Bold, color = Color.White)
            Spacer(modifier = Modifier.height(16.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Column { Text("Minőség", fontSize = 12.sp, color = Color.White.copy(alpha = 0.6f)); Text("Kiváló (85%)", fontSize = 16.sp, fontWeight = FontWeight.Medium, color = Color(0xFF81C784)) }
                Column(horizontalAlignment = Alignment.End) { Text("Naplemente", fontSize = 12.sp, color = Color.White.copy(alpha = 0.6f)); Text("20:14", fontSize = 16.sp, fontWeight = FontWeight.Medium, color = Color.White) }
            }
        }
        GlassCard {
            Text("Fotós Időablakok", fontSize = 18.sp, fontWeight = FontWeight.Bold, color = Color.White)
            Spacer(modifier = Modifier.height(12.dp))
            Text("Aranyóra (Reggel)", fontSize = 12.sp, color = Color.White.copy(alpha = 0.6f))
            Text("05:12 - 06:05", fontSize = 16.sp, color = Color(0xFFFFB74D))
            Spacer(modifier = Modifier.height(8.dp))
            Text("Kékóra (Este)", fontSize = 12.sp, color = Color.White.copy(alpha = 0.6f))
            Text("20:35 - 21:10", fontSize = 16.sp, color = Color(0xFF64B5F6))
        }
    }
}

@Composable
fun PiSensorPage() {
    Column(modifier = Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally) {
        GlassCard {
            Row(verticalAlignment = Alignment.CenterVertically) { Box(modifier = Modifier.size(10.dp).clip(CircleShape).background(Color(0xFF81C784))); Spacer(modifier = Modifier.width(8.dp)); Text("Raspberry Pi - Élő adatok", fontSize = 18.sp, fontWeight = FontWeight.Bold, color = Color.White) }
            Spacer(modifier = Modifier.height(24.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) { Icon(Icons.Default.DeviceThermostat, contentDescription = null, tint = Color(0xFFFF5252), modifier = Modifier.size(32.dp)); Text("Hőmérséklet", fontSize = 12.sp, color = Color.White.copy(alpha = 0.6f)); Text("18.4 °C", fontSize = 20.sp, fontWeight = FontWeight.Medium, color = Color.White) }
                Column(horizontalAlignment = Alignment.CenterHorizontally) { Icon(Icons.Default.WaterDrop, contentDescription = null, tint = Color(0xFF4FC3F7), modifier = Modifier.size(32.dp)); Text("Páratartalom", fontSize = 12.sp, color = Color.White.copy(alpha = 0.6f)); Text("52 %", fontSize = 20.sp, fontWeight = FontWeight.Medium, color = Color.White) }
            }
        }
    }
}

@Composable
fun CameraScreen() {
    Column(modifier = Modifier.fillMaxSize().padding(top = 24.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Text("Távvezérlés", fontSize = 28.sp, fontWeight = FontWeight.Bold, color = Color.White)
        Text("Raspberry Pi & Fényképező", fontSize = 14.sp, color = Color.White.copy(alpha = 0.6f))
    }
}

@Composable
fun MapScreen() {
    Column(modifier = Modifier.fillMaxSize().padding(top = 24.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Text("Térkép", fontSize = 28.sp, fontWeight = FontWeight.Bold, color = Color.White)
    }
}

@Composable
fun AIScreen() {
    Column(modifier = Modifier.fillMaxSize().padding(top = 24.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Text("AI Fotólabor", fontSize = 28.sp, fontWeight = FontWeight.Bold, color = Color.White)
    }
}

@Preview(showBackground = true, showSystemUi = true)
@Composable
fun MainAppPreview() {
    MaterialTheme {
        MainAppScreen()
    }
}