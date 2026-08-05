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
import androidx.compose.material.icons.filled.KeyboardArrowLeft
import androidx.compose.material.icons.filled.KeyboardArrowRight
import androidx.compose.material3.IconButton
import java.time.LocalDate
import com.google.android.gms.location.Priority
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.foundation.clickable
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupProperties
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.Map
import com.google.android.gms.tasks.CancellationTokenSource
import androidx.compose.material.icons.filled.BatteryFull
import androidx.compose.material.icons.filled.BluetoothConnected
import androidx.compose.material.icons.filled.FilterCenterFocus
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.Visibility
import androidx.activity.compose.BackHandler
import androidx.compose.animation.Crossfade
import androidx.compose.material.icons.filled.ArrowBackIosNew
import androidx.compose.material.icons.filled.Camera
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.TextButton
import androidx.compose.material.icons.filled.Memory
import androidx.compose.material.icons.filled.SdStorage
import androidx.compose.material.icons.filled.Usb
import androidx.compose.material.icons.filled.Numbers
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.material.icons.filled.CloudDownload
import androidx.compose.material.icons.filled.DownloadDone
import androidx.compose.material.icons.filled.Image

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
            // 1. LÉPÉS: A forma kivágása
            .clip(RoundedCornerShape(28.dp))
            // 2. LÉPÉS: Mélység adása (Árnyék helyett egy finom sötétítő réteg alulra)
            .background(Color.Black.copy(alpha = 0.2f))
            // 3. LÉPÉS: Maga az üveg (nagyon halvány opálos fehér réteg rárakva)
            .background(Color.White.copy(alpha = 0.08f))
            // 4. LÉPÉS: A csillogó perem (vonal)
            .border(
                width = 1.dp,
                brush = Brush.verticalGradient(
                    listOf(Color.White.copy(alpha = 0.2f), Color.White.copy(alpha = 0.01f))
                ),
                shape = RoundedCornerShape(28.dp)
            )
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

    var showLocationMenu by remember { mutableStateOf(false) }
    var showLocationPicker by remember { mutableStateOf(false) }
    var pickerTab by remember { mutableStateOf(0) }
    var searchText by remember { mutableStateOf("") }

    val permissionLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { permissions ->
        val isGranted = permissions[Manifest.permission.ACCESS_FINE_LOCATION] == true || permissions[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        if (isGranted && ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED) {

            // Létrehozunk egy tokent, amit a getCurrentLocation kér
            val cancellationTokenSource = CancellationTokenSource()

            fusedLocationClient.getCurrentLocation(Priority.PRIORITY_HIGH_ACCURACY, cancellationTokenSource.token)
                .addOnSuccessListener { location ->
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
                                } else {
                                    // Ha a Google nem tudja lefordítani a helyet
                                    withContext(Dispatchers.Main) {
                                        locationName = "Hely: ${location.latitude.toString().take(5)}, ${location.longitude.toString().take(5)}"
                                    }
                                }
                            } catch (e: Exception) {
                                // Ha nincs internet a fordításhoz, vagy hiba van
                                withContext(Dispatchers.Main) {
                                    locationName = "Hiba: ${location.latitude.toString().take(5)}, ${location.longitude.toString().take(5)}"
                                }
                            }
                        }
                    } else {
                        locationName = "Nem található GPS jel!"
                    }
                }
                .addOnFailureListener {
                    locationName = "GPS hiba történt!"
                }
        } else {
            locationName = "Nincs GPS engedély"
        }
    }

    LaunchedEffect(Unit) {
        permissionLauncher.launch(arrayOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION))
    }

    // --- SÖTÉT ABLAK: LOKÁCIÓ VÁLASZTÓ (Keresés / Térkép) - Ez változatlan maradt ---
    if (showLocationPicker) {
        Dialog(
            onDismissRequest = { showLocationPicker = false },
            properties = DialogProperties(usePlatformDefaultWidth = false)
        ) {
            Box(modifier = Modifier.fillMaxSize().background(Color(0xFF121212))) {
                Column(modifier = Modifier.fillMaxSize()) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(16.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(onClick = { showLocationPicker = false }, modifier = Modifier.size(48.dp).background(Color.White.copy(alpha = 0.1f), CircleShape)) {
                            Icon(Icons.Default.Close, contentDescription = "Bezár", tint = Color.White)
                        }
                        Row(modifier = Modifier.background(Color.White.copy(alpha = 0.1f), RoundedCornerShape(24.dp)).padding(4.dp)) {
                            Box(modifier = Modifier.clip(RoundedCornerShape(20.dp)).background(if (pickerTab == 0) Color.White.copy(alpha = 0.2f) else Color.Transparent).clickable { pickerTab = 0 }.padding(horizontal = 16.dp, vertical = 8.dp)) {
                                Text("Keresés", color = Color.White, fontWeight = if (pickerTab == 0) FontWeight.Bold else FontWeight.Normal)
                            }
                            Box(modifier = Modifier.clip(RoundedCornerShape(20.dp)).background(if (pickerTab == 1) Color.White.copy(alpha = 0.2f) else Color.Transparent).clickable { pickerTab = 1 }.padding(horizontal = 16.dp, vertical = 8.dp)) {
                                Text("Térkép", color = Color.White, fontWeight = if (pickerTab == 1) FontWeight.Bold else FontWeight.Normal)
                            }
                        }
                        IconButton(onClick = { showLocationPicker = false; locationName = "Kiválasztott hely (Demo)" }, modifier = Modifier.size(48.dp).background(Color(0xFF81C784).copy(alpha = 0.2f), CircleShape)) {
                            Icon(Icons.Default.Check, contentDescription = "Mentés", tint = Color(0xFF81C784))
                        }
                    }

                    if (pickerTab == 0) {
                        Column(modifier = Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.Bottom) {
                            Text("Keresési eredmények helye...", color = Color.White.copy(alpha = 0.4f), modifier = Modifier.weight(1f).align(Alignment.CenterHorizontally))
                            OutlinedTextField(
                                value = searchText,
                                onValueChange = { searchText = it },
                                placeholder = { Text("Írj be egy várost...", color = Color.White.copy(alpha = 0.5f)) },
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(24.dp),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = Color(0xFFFFB74D),
                                    unfocusedBorderColor = Color.White.copy(alpha = 0.3f),
                                    focusedTextColor = Color.White,
                                    unfocusedTextColor = Color.White
                                )
                            )
                            Spacer(modifier = Modifier.height(16.dp))
                        }
                    } else {
                        Box(modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp, vertical = 16.dp).clip(RoundedCornerShape(24.dp)).background(Color.White.copy(alpha = 0.05f))) {
                            Text("Itt lesz a Google Térkép", color = Color.White.copy(alpha = 0.4f), modifier = Modifier.align(Alignment.TopCenter).padding(16.dp))
                            Icon(Icons.Default.Add, contentDescription = "Középpont", tint = Color(0xFFFFB74D), modifier = Modifier.align(Alignment.Center).size(36.dp))
                        }
                    }
                }
            }
        }
    }

    // --- ALAP KÉPERNYŐ (Mögöttes tartalom) ---
    Column(modifier = Modifier.fillMaxSize().padding(top = 24.dp)) {

        // --- PRÉMIUM LOKÁCIÓ BUBORÉK ÉS KÖZÉPRE IGAZÍTOTT EGYEDI MENÜ ---
        Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {

            // Hatalmas, hangsúlyos gomb (Buborék)
            Surface(
                color = Color.White.copy(alpha = 0.15f),
                shape = RoundedCornerShape(32.dp), // Még jobban lekerekítve
                modifier = Modifier.clickable { showLocationMenu = true }
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    // Megnövelt belső térköz (padding) hogy nagyobb legyen a gomb
                    modifier = Modifier.padding(horizontal = 32.dp, vertical = 16.dp)
                ) {
                    // Nagyobb ikon
                    Icon(Icons.Default.LocationOn, contentDescription = null, tint = Color.White, modifier = Modifier.size(28.dp))
                    Spacer(modifier = Modifier.width(12.dp))
                    // Nagyobb betűméret
                    Text(locationName, fontSize = 22.sp, fontWeight = FontWeight.Bold, color = Color.White)
                }
            }

            // --- SAJÁT KÉSZÍTÉSŰ POPUP MENÜ (A "gagyi kocka" helyett) ---
            if (showLocationMenu) {
                Popup(
                    alignment = Alignment.TopCenter, // Középre igazodik a gombhoz képest!
                    onDismissRequest = { showLocationMenu = false },
                    properties = PopupProperties(focusable = true)
                ) {
                    // Ezzel toljuk le a gomb alá (Margó)
                    Box(modifier = Modifier.padding(top = 75.dp)) {
                        Surface(
                            shape = RoundedCornerShape(24.dp), // Gyönyörűen lekerekített
                            color = Color(0xFF2C2C2C), // Szilárd, átlátszatlan sötét háttér
                            modifier = Modifier
                                .width(260.dp)
                                .shadow(16.dp, RoundedCornerShape(24.dp)) // Kis térbeli árnyék
                        ) {
                            Column(modifier = Modifier.padding(8.dp)) {

                                // 1. Menüpont: Jelenlegi helyzet
                                // 1. Menüpont: Jelenlegi helyzet
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(16.dp))
                                        .clickable {
                                            showLocationMenu = false // Menü bezárása
                                            if (ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED) {
                                                locationName = "Helyzet keresése..." // Töltés jelzése

                                                val cancellationTokenSource = CancellationTokenSource()
                                                fusedLocationClient.getCurrentLocation(Priority.PRIORITY_HIGH_ACCURACY, cancellationTokenSource.token)
                                                    .addOnSuccessListener { location ->
                                                        if (location != null) {
                                                            // Élő időjárás lekérése
                                                            viewModel.getLiveWeather(location.latitude, location.longitude)

                                                            // Városnév fordítása
                                                            CoroutineScope(Dispatchers.IO).launch {
                                                                try {
                                                                    val geocoder = Geocoder(context, Locale.getDefault())
                                                                    val addresses = geocoder.getFromLocation(location.latitude, location.longitude, 1)
                                                                    if (!addresses.isNullOrEmpty()) {
                                                                        val address = addresses[0]
                                                                        val resolvedName = address.locality ?: address.subAdminArea ?: address.adminArea ?: "Ismeretlen régió"
                                                                        withContext(Dispatchers.Main) { locationName = resolvedName }
                                                                    } else {
                                                                        withContext(Dispatchers.Main) { locationName = "Hely: ${location.latitude.toString().take(5)}, ${location.longitude.toString().take(5)}" }
                                                                    }
                                                                } catch (e: Exception) {
                                                                    withContext(Dispatchers.Main) { locationName = "GPS: ${location.latitude.toString().take(5)}, ${location.longitude.toString().take(5)}" }
                                                                }
                                                            }
                                                        } else {
                                                            locationName = "Nem található GPS jel!"
                                                        }
                                                    }
                                                    .addOnFailureListener {
                                                        locationName = "GPS hiba történt!"
                                                    }
                                            } else {
                                                locationName = "Nincs GPS engedély"
                                            }
                                        }
                                        .padding(16.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(Icons.Default.MyLocation, contentDescription = null, tint = Color.White)
                                    Spacer(modifier = Modifier.width(16.dp))
                                    Text("Jelenlegi helyzet", color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.Medium)
                                }

                                // 2. Menüpont: Lokáció választás
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(16.dp))
                                        .clickable {
                                            showLocationMenu = false
                                            showLocationPicker = true
                                        }
                                        .padding(16.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(Icons.Default.Map, contentDescription = null, tint = Color(0xFFFFB74D))
                                    Spacer(modifier = Modifier.width(16.dp))
                                    Text("Válassz lokációt", color = Color(0xFFFFB74D), fontSize = 16.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // --- IDŐJÁRÁS ÉS ALPENGLOW LAPOZÓ (Változatlan marad) ---
        HorizontalPager(state = pagerState, modifier = Modifier.weight(1f)) { page ->
            when (page) {
                0 -> WeatherForecastPage(uiState = viewModel.weatherUiState, onRetry = {
                    if (ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED) {
                        fusedLocationClient.getCurrentLocation(Priority.PRIORITY_HIGH_ACCURACY, null).addOnSuccessListener { loc ->
                            if (loc != null) viewModel.getLiveWeather(loc.latitude, loc.longitude)
                        }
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
    // --- ÁLLAPOT: Melyik napot nézzük? (-1 = Tegnap, 0 = Ma, 1 = Holnap, 2-3 = +2/+3 nap)
    var selectedDayOffset by remember { mutableStateOf(0) }

    // Dátum kiszámítása és formázása
    val currentDate = LocalDate.now().plusDays(selectedDayOffset.toLong())
    val dateText = when (selectedDayOffset) {
        -1 -> "Tegnap"
        0 -> "Ma"
        1 -> "Holnap"
        else -> {
            val months = listOf("január", "február", "március", "április", "május", "június", "július", "augusztus", "szeptember", "október", "november", "december")
            "${months[currentDate.monthValue - 1]} ${currentDate.dayOfMonth}."
        }
    }

    // --- DUMMY ADATOK A NAPI IDŐVONALHOZ ---
    val photoPhases = listOf(
        Triple("Éjszaka", "00:00 - 04:30", Color(0xFF9E9E9E)),
        Triple("Első fény", "04:30 - 05:00", Color(0xFFB39DDB)),
        Triple("Reggeli kék óra", "05:00 - 05:30", Color(0xFF4FC3F7)),
        Triple("Napkelte", "05:30", Color(0xFFFFB74D)),
        Triple("Reggeli aranyóra", "05:30 - 06:30", Color(0xFFFFD54F)),
        Triple("Nappal", "06:30 - 19:30", Color.White),
        Triple("Esti aranyóra", "19:30 - 20:30", Color(0xFFFFD54F)),
        Triple("Naplemente", "20:30", Color(0xFFFFB74D)),
        Triple("Esti kék óra", "20:30 - 21:00", Color(0xFF4FC3F7)),
        Triple("Utolsó fény", "21:00 - 21:30", Color(0xFFB39DDB)),
        Triple("Éjszaka", "21:30 - 00:00", Color(0xFF9E9E9E))
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState()),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {

        // --- 1. DÁTUM VÁLASZTÓ (Szervező sáv) ---
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Bal gomb (Tegnap felé)
            val isLeftEnabled = selectedDayOffset > -1
            IconButton(
                onClick = { if (isLeftEnabled) selectedDayOffset-- },
                modifier = Modifier
                    .size(42.dp)
                    .background(Color.White.copy(alpha = if (isLeftEnabled) 0.15f else 0.05f), CircleShape)
            ) {
                Icon(
                    imageVector = Icons.Default.KeyboardArrowLeft,
                    contentDescription = "Előző nap",
                    tint = if (isLeftEnabled) Color.White else Color.White.copy(alpha = 0.3f)
                )
            }

            // Középső szöveg
            Text(dateText, fontSize = 20.sp, fontWeight = FontWeight.Bold, color = Color.White)

            // Jobb gomb (Jövő felé, max +3 nap)
            val isRightEnabled = selectedDayOffset < 3
            IconButton(
                onClick = { if (isRightEnabled) selectedDayOffset++ },
                modifier = Modifier
                    .size(42.dp)
                    .background(Color.White.copy(alpha = if (isRightEnabled) 0.15f else 0.05f), CircleShape)
            ) {
                Icon(
                    imageVector = Icons.Default.KeyboardArrowRight,
                    contentDescription = "Következő nap",
                    tint = if (isRightEnabled) Color.White else Color.White.copy(alpha = 0.3f)
                )
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // --- 2. ELŐREJELZŐ KÁRTYA (Csak ha Ma vagy Jövőbeli nap van kiválasztva) ---
        if (selectedDayOffset >= 0) {
            // A kártyán belüli lapozó állapota (0 = Napkelte, 1 = Naplemente)
            val predictionPagerState = rememberPagerState(pageCount = { 2 })

            GlassCard {
                Column(modifier = Modifier.fillMaxWidth()) {

                    // Maga a lapozható tartalom
                    HorizontalPager(state = predictionPagerState) { page ->
                        val isSunrise = (page == 0)

                        // Dummy adatok attól függően, hogy melyik oldalon állunk
                        val targetPercentage = if (isSunrise) 85 else 42
                        val eventName = if (isSunrise) "Napkelte" else "Naplemente"
                        val eventTime = if (isSunrise) "05:30" else "20:30"
                        val timeRemaining = if (isSunrise) "Még 5 óra 27 perc" else "Még 20 óra 27 perc"

                        val (qualityText, qualityColor) = when (targetPercentage) {
                            in 0..30 -> "Nem extra" to Color(0xFF9E9E9E)
                            in 31..50 -> "Elmegy" to Color(0xFFFFF176)
                            in 51..75 -> "Jó" to Color(0xFFFFB74D)
                            else -> "Nagyon szép" to Color(0xFFFF8A65)
                        }

                        Column(modifier = Modifier.fillMaxWidth()) {
                            Text(
                                text = "KÖVETKEZŐ: ${eventName.uppercase()}",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color.White.copy(alpha = 0.6f),
                                letterSpacing = 1.sp
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Row(verticalAlignment = Alignment.Bottom) {
                                Text(qualityText, fontSize = 32.sp, fontWeight = FontWeight.Bold, color = qualityColor)
                                Spacer(modifier = Modifier.width(12.dp))
                                Text("$targetPercentage%", fontSize = 18.sp, fontWeight = FontWeight.Medium, color = Color.White.copy(alpha = 0.8f), modifier = Modifier.padding(bottom = 5.dp))
                            }
                            Spacer(modifier = Modifier.height(16.dp))
                            androidx.compose.material3.LinearProgressIndicator(
                                progress = targetPercentage / 100f,
                                modifier = Modifier.fillMaxWidth().height(10.dp).clip(RoundedCornerShape(5.dp)),
                                color = qualityColor,
                                trackColor = Color.White.copy(alpha = 0.15f)
                            )
                            Spacer(modifier = Modifier.height(16.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(eventTime, fontSize = 18.sp, fontWeight = FontWeight.Bold, color = Color.White)
                                Text(timeRemaining, fontSize = 14.sp, color = Color.White.copy(alpha = 0.6f))
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    // Pöttyök a kártya alján (Napkelte / Naplemente jelzők)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.Center
                    ) {
                        repeat(2) { iteration ->
                            val color = if (predictionPagerState.currentPage == iteration) Color.White else Color.White.copy(alpha = 0.3f)
                            Box(
                                modifier = Modifier
                                    .padding(horizontal = 4.dp)
                                    .clip(CircleShape)
                                    .background(color)
                                    .size(6.dp)
                            )
                        }
                    }
                }
            }
            Spacer(modifier = Modifier.height(16.dp))
        }

        // --- 3. ALSÓ KÁRTYA: Napi fényviszonyok (Idővonal) ---
        GlassCard {
            Text("Napi Fényviszonyok", fontSize = 18.sp, fontWeight = FontWeight.Bold, color = Color.White)
            Spacer(modifier = Modifier.height(16.dp))

            photoPhases.forEachIndexed { index, phase ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = phase.second,
                        color = Color.White.copy(alpha = 0.7f),
                        fontSize = 13.sp,
                        modifier = Modifier.width(90.dp)
                    )

                    Box(
                        modifier = Modifier
                            .padding(horizontal = 12.dp)
                            .size(10.dp)
                            .clip(CircleShape)
                            .background(phase.third)
                    )

                    Text(
                        text = phase.first,
                        color = if (phase.first == "Napkelte" || phase.first == "Naplemente") phase.third else Color.White,
                        fontSize = 16.sp,
                        fontWeight = if (phase.first == "Napkelte" || phase.first == "Naplemente") FontWeight.Bold else FontWeight.Medium
                    )
                }

                if (index < photoPhases.size - 1) {
                    HorizontalDivider(color = Color.White.copy(alpha = 0.1f), thickness = 1.dp)
                }
            }
        }

        Spacer(modifier = Modifier.height(24.dp))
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
    var activePage by remember { mutableStateOf("dashboard") }

    BackHandler(enabled = activePage != "dashboard") {
        activePage = "dashboard"
    }

    Crossfade(targetState = activePage, label = "CameraPages") { page ->
        when (page) {
            "dashboard" -> CameraDashboard(onNavigate = { activePage = it })
            "live_view" -> LiveViewPage(onBack = { activePage = "dashboard" })
            "exposure" -> ExposurePage(onBack = { activePage = "dashboard" })
            "info" -> CameraInfoPage(onBack = { activePage = "dashboard" })
            "gallery" -> GalleryPage(onBack = { activePage = "dashboard" }) // ÚJ SOR
        }
    }
}

@Composable
fun CameraDashboard(onNavigate: (String) -> Unit) {
    val isConnected = true
    val cameraName = "Nikon D610"
    val batteryLevel = 85

    Column(
        modifier = Modifier.fillMaxSize().padding(top = 24.dp).verticalScroll(rememberScrollState()),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // ... (A fenti rész marad változatlan a kamera ikonnal és az akkuval) ...
        Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(top = 16.dp, bottom = 8.dp)) {
            if (isConnected) {
                Box(modifier = Modifier.size(110.dp).background(brush = Brush.radialGradient(colors = listOf(Color(0xFF81C784).copy(alpha = 0.4f), Color.Transparent)), shape = CircleShape))
            }
            Icon(Icons.Default.CameraAlt, contentDescription = "Kamera", tint = Color.White, modifier = Modifier.size(54.dp))
        }

        Text(if (isConnected) cameraName else "Nincs kamera", fontSize = 24.sp, fontWeight = FontWeight.Bold, color = Color.White)
        Spacer(modifier = Modifier.height(12.dp))

        if (isConnected) {
            Row(horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.BluetoothConnected, contentDescription = null, tint = Color(0xFF4FC3F7), modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text("Aktív", color = Color(0xFF4FC3F7), fontSize = 14.sp, fontWeight = FontWeight.Medium)
                Spacer(modifier = Modifier.width(20.dp))
                Icon(Icons.Default.BatteryFull, contentDescription = null, tint = Color(0xFF81C784), modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text("$batteryLevel%", color = Color(0xFF81C784), fontSize = 14.sp, fontWeight = FontWeight.Medium)
            }
        }

        Spacer(modifier = Modifier.height(32.dp))

        Row(modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
            MenuGlassCard(title = "Élőkép", icon = Icons.Default.Visibility, modifier = Modifier.weight(1f)) { onNavigate("live_view") }
            MenuGlassCard(title = "Expozíció", icon = Icons.Default.Tune, modifier = Modifier.weight(1f)) { onNavigate("exposure") }
        }
        Spacer(modifier = Modifier.height(16.dp))
        Row(modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
            MenuGlassCard(title = "Kamera Infó", icon = Icons.Default.Info, modifier = Modifier.weight(1f)) { onNavigate("info") }

            // JAVÍTÁS: Galéria gomb bekötése!
            MenuGlassCard(title = "Galéria", icon = Icons.Default.PhotoLibrary, modifier = Modifier.weight(1f)) { onNavigate("gallery") }
        }
        Spacer(modifier = Modifier.height(16.dp))
        Row(modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
            MenuGlassCard(title = "Időzítő", icon = Icons.Default.Timer, modifier = Modifier.weight(1f)) { /* TODO */ }
            MenuGlassCard(title = "Fókusz", icon = Icons.Default.FilterCenterFocus, modifier = Modifier.weight(1f)) { /* TODO */ }
        }
        Spacer(modifier = Modifier.height(32.dp))
    }
}

@Composable
fun MenuGlassCard(title: String, icon: ImageVector, modifier: Modifier = Modifier, onClick: () -> Unit) {
    Box(
        modifier = modifier
            .aspectRatio(1.1f)
            .clip(RoundedCornerShape(24.dp))
            .background(Color.Black.copy(alpha = 0.2f))
            .background(Color.White.copy(alpha = 0.08f))
            .border(1.dp, Brush.verticalGradient(listOf(Color.White.copy(alpha = 0.2f), Color.White.copy(alpha = 0.01f))), RoundedCornerShape(24.dp))
            .clickable { onClick() }
    ) {
        Column(modifier = Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.Center, horizontalAlignment = Alignment.CenterHorizontally) {
            Icon(imageVector = icon, contentDescription = title, tint = Color(0xFFFFB74D), modifier = Modifier.size(36.dp))
            Spacer(modifier = Modifier.height(12.dp))
            Text(text = title, color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.Bold, maxLines = 1)
        }
    }
}

// --- ÚJ FELÜLET: ÉLŐKÉP NÉZET ---
// --- ÉLŐKÉP NÉZET ---
@Composable
fun LiveViewPage(onBack: () -> Unit) {
    // 1. Állapotok a jelenlegi beállításokhoz
    var currentShutter by remember { mutableStateOf("1/250") }
    var currentAperture by remember { mutableStateOf("f/2.8") }
    var currentIso by remember { mutableStateOf("ISO 800") }

    // 2. Állapot a felugró ablakhoz
    var showSettingsDialog by remember { mutableStateOf(false) }

    // --- FELUGRÓ BEÁLLÍTÁS ABLAK ---
    if (showSettingsDialog) {
        // Ideiglenes állapotok a "Mégse/Vissza" funkció miatt (hogy amíg tekerget, ne írja át az élőkép alatti adatokat, csak ha ment)
        var tempShutter by remember { mutableStateOf(currentShutter) }
        var tempAperture by remember { mutableStateOf(currentAperture) }
        var tempIso by remember { mutableStateOf(currentIso) }

        Dialog(onDismissRequest = { showSettingsDialog = false }) {
            Surface(
                shape = RoundedCornerShape(24.dp),
                color = Color(0xFF2C2C2C), // Sötétszürke szilárd háttér
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(24.dp)) {
                    Text(
                        text = "Expozíció Beállítása",
                        color = Color.White,
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.align(Alignment.CenterHorizontally)
                    )

                    Spacer(modifier = Modifier.height(24.dp))

                    // A három görgethető oszlop egymás mellett
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceEvenly
                    ) {
                        ScrollablePicker(
                            label = "Záridő",
                            items = listOf("1/4000", "1/2000", "1/1000", "1/500", "1/250", "1/125", "1/60", "1/30", "1/15"),
                            selectedValue = tempShutter
                        ) { tempShutter = it }

                        ScrollablePicker(
                            label = "Rekesz",
                            items = listOf("f/1.4", "f/1.8", "f/2.8", "f/4", "f/5.6", "f/8", "f/11", "f/16"),
                            selectedValue = tempAperture
                        ) { tempAperture = it }

                        ScrollablePicker(
                            label = "ISO",
                            items = listOf("ISO 100", "ISO 200", "ISO 400", "ISO 800", "ISO 1600", "ISO 3200", "ISO 6400"),
                            selectedValue = tempIso
                        ) { tempIso = it }
                    }

                    Spacer(modifier = Modifier.height(32.dp))

                    // Alsó gombok: Vissza és Mentés
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        TextButton(onClick = { showSettingsDialog = false }) {
                            Text("Vissza", color = Color.White.copy(alpha = 0.6f), fontSize = 16.sp)
                        }

                        Button(
                            onClick = {
                                // Mentés gomb megnyomása: az ideiglenes értékek véglegesítése
                                currentShutter = tempShutter
                                currentAperture = tempAperture
                                currentIso = tempIso
                                showSettingsDialog = false
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFFFB74D))
                        ) {
                            Text("Mentés", color = Color.Black, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }

    // --- AZ ÉLŐKÉP EREDETI FELÜLETE ---
    Column(modifier = Modifier.fillMaxSize().padding(top = 16.dp)) {

        // 1. FEJLÉC
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack) {
                Icon(Icons.Default.ArrowBackIosNew, contentDescription = "Vissza", tint = Color.White)
            }
            Text(
                text = "Élőkép folyamatban",
                color = Color.White,
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(start = 8.dp)
            )
        }

        Spacer(modifier = Modifier.height(16.dp))

        // 2. ÉLŐKÉP HELYE (D610: 3:2 képarány)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .aspectRatio(3f / 2f)
                .clip(RoundedCornerShape(16.dp))
                .background(Color.Black.copy(alpha = 0.5f))
                .border(1.dp, Color.White.copy(alpha = 0.2f), RoundedCornerShape(16.dp)),
            contentAlignment = Alignment.Center
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Icon(Icons.Default.Visibility, contentDescription = null, tint = Color.White.copy(alpha = 0.3f), modifier = Modifier.size(48.dp))
                Spacer(modifier = Modifier.height(8.dp))
                Text("Várakozás a kamera jelére...", color = Color.White.copy(alpha = 0.5f))
            }
        }

        Spacer(modifier = Modifier.weight(1f))

        // 3. GYORS INFORMÁCIÓK ÉS EXPO GOMB
        Column(
            modifier = Modifier.fillMaxWidth().padding(bottom = 32.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Aktuális beállítások (MOST MÁR KATTINTHATÓ ÉS DINAMIKUS!)
            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(20.dp))
                    .background(Color.Black.copy(alpha = 0.4f))
                    .clickable { showSettingsDialog = true } // Kattintásra nyílik az ablak
                    .padding(horizontal = 32.dp, vertical = 12.dp), // Kicsit nagyobb, könnyebb megnyomni
                horizontalArrangement = Arrangement.spacedBy(32.dp)
            ) {
                Text(currentShutter, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                Text(currentAperture, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                Text(currentIso, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 16.sp)
            }

            Spacer(modifier = Modifier.height(24.dp))

            // Hatalmas Exponáló Gomb
            Box(
                modifier = Modifier
                    .size(80.dp)
                    .clip(CircleShape)
                    .background(Color.White)
                    .clickable { /* TODO: Exponálás küldése a Pi-nek */ },
                contentAlignment = Alignment.Center
            ) {
                Box(modifier = Modifier.size(70.dp).border(3.dp, Color.Black.copy(alpha = 0.8f), CircleShape))
            }
        }
    }
}

// --- ÚJ KOMPONENS: A "Tekerős" Ébresztőórás Picker Helyettesítője ---
@Composable
fun ScrollablePicker(
    label: String,
    items: List<String>,
    selectedValue: String,
    onValueChange: (String) -> Unit
) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        // Oszlop címe (pl. ISO)
        Text(text = label.uppercase(), color = Color.White.copy(alpha = 0.5f), fontSize = 11.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)

        Spacer(modifier = Modifier.height(12.dp))

        // Görgethető terület (Wheel)
        LazyColumn(
            modifier = Modifier
                .height(140.dp) // Pont annyira magas, hogy szépen látszódjon a görgetés
                .width(80.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            items(items) { item ->
                val isSelected = item == selectedValue

                Text(
                    text = item,
                    // Ha ki van választva, narancssárga és vastag. Ha nincs, akkor halvány szürke.
                    color = if (isSelected) Color(0xFFFFB74D) else Color.White.copy(alpha = 0.3f),
                    fontSize = if (isSelected) 22.sp else 16.sp,
                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                    modifier = Modifier
                        .padding(vertical = 10.dp)
                        .clickable { onValueChange(item) } // Kattintással is azonnal kiválasztható
                )
            }
        }
    }
}

// --- ÚJ FELÜLET: EXPOZÍCIÓ (PRO BEÁLLÍTÁSOK) ---
@Composable
fun ExposurePage(onBack: () -> Unit) {
    // 1. Állapotok az összes D610/gPhoto2 beállításhoz
    var shutter by remember { mutableStateOf("1/250") }
    var aperture by remember { mutableStateOf("f/2.8") }
    var iso by remember { mutableStateOf("ISO 800") }
    var ev by remember { mutableStateOf("0.0") }

    var whiteBalance by remember { mutableStateOf("Auto") }
    var format by remember { mutableStateOf("RAW") }

    var focusMode by remember { mutableStateOf("AF-S") }
    var metering by remember { mutableStateOf("Mátrix") }
    var driveMode by remember { mutableStateOf("Egyképes (S)") }
    var target by remember { mutableStateOf("SD Kártya") }

    // 2. Melyik beállítást szerkesztjük éppen? (Ha null, nincs nyitva ablak)
    var activeSettingToEdit by remember { mutableStateOf<String?>(null) }

    // Ideiglenes érték a Picker-hez
    var tempValue by remember { mutableStateOf("") }

    // --- FELUGRÓ ABLAK A BEÁLLÍTÁSHOZ ---
    if (activeSettingToEdit != null) {
        val (title, options, currentValue) = when (activeSettingToEdit) {
            "Záridő" -> Triple("Záridő", listOf("1/4000", "1/2000", "1/1000", "1/500", "1/250", "1/125", "1/60", "1/30", "1/15", "1\"", "30\"", "Bulb"), shutter)
            "Rekesz" -> Triple("Rekesz", listOf("f/1.4", "f/1.8", "f/2.8", "f/4", "f/5.6", "f/8", "f/11", "f/16", "f/22"), aperture)
            "ISO" -> Triple("ISO", listOf("100", "200", "400", "800", "1600", "3200", "6400", "Hi-1", "Hi-2"), iso)
            "Expo. Komp." -> Triple("Expozíció Kompenzáció", listOf("-3.0", "-2.0", "-1.0", "0.0", "+1.0", "+2.0", "+3.0"), ev)
            "Fehéregyensúly" -> Triple("Fehéregyensúly", listOf("Auto", "Napfény", "Felhős", "Árnyék", "Izzólámpa", "Fénycső", "Vaku", "Kelvin"), whiteBalance)
            "Formátum" -> Triple("Képformátum", listOf("RAW", "JPEG Fine", "JPEG Normal", "RAW + JPEG"), format)
            "Fókusz Mód" -> Triple("Fókusz Mód", listOf("AF-S (Single)", "AF-C (Continuous)", "AF-A (Auto)", "MF (Manuális)"), focusMode)
            "Fénymérés" -> Triple("Fénymérés", listOf("Mátrix", "Középre súlyozott", "Szpot"), metering)
            "Hajtásmód" -> Triple("Hajtásmód", listOf("Egyképes (S)", "Sorozat L", "Sorozat H", "Időzítő (10s)", "Csendes (Q)"), driveMode)
            "Mentés helye" -> Triple("Mentés helye (Target)", listOf("SD Kártya", "SD + Pi RAM", "Csak Pi RAM"), target)
            else -> Triple("", emptyList(), "")
        }

        // Amikor megnyílik az ablak, beállítjuk a temp értéket az aktuálisra
        LaunchedEffect(activeSettingToEdit) { tempValue = currentValue }

        Dialog(onDismissRequest = { activeSettingToEdit = null }) {
            Surface(shape = RoundedCornerShape(24.dp), color = Color(0xFF2C2C2C), modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(text = title, color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.Bold)
                    Spacer(modifier = Modifier.height(24.dp))

                    // A meglévő tekerőnk újrahasznosítva!
                    ScrollablePicker(label = title, items = options, selectedValue = tempValue) { tempValue = it }

                    Spacer(modifier = Modifier.height(32.dp))
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        TextButton(onClick = { activeSettingToEdit = null }) {
                            Text("Mégse", color = Color.White.copy(alpha = 0.6f), fontSize = 16.sp)
                        }
                        Button(
                            onClick = {
                                // Mentés visszairányítása a megfelelő változóba
                                when (activeSettingToEdit) {
                                    "Záridő" -> shutter = tempValue
                                    "Rekesz" -> aperture = tempValue
                                    "ISO" -> iso = tempValue
                                    "Expo. Komp." -> ev = tempValue
                                    "Fehéregyensúly" -> whiteBalance = tempValue
                                    "Formátum" -> format = tempValue
                                    "Fókusz Mód" -> focusMode = tempValue
                                    "Fénymérés" -> metering = tempValue
                                    "Hajtásmód" -> driveMode = tempValue
                                    "Mentés helye" -> target = tempValue
                                }
                                activeSettingToEdit = null
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFFFB74D))
                        ) {
                            Text("Mentés", color = Color.Black, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }

    // --- MAGA AZ OLDAL ELRENDEZÉSE ---
    Column(modifier = Modifier.fillMaxSize().padding(top = 16.dp)) {

        // 1. FEJLÉC
        Row(modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) { Icon(Icons.Default.ArrowBackIosNew, contentDescription = "Vissza", tint = Color.White) }
            Text("Expozíció Beállítások", color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(start = 8.dp))
        }

        Spacer(modifier = Modifier.height(16.dp))

        // 2. GÖRGETHETŐ BEÁLLÍTÁSI LISTA
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f) // Kitölti a helyet az expógombig
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp)
        ) {

            // Szekció: Expozíciós Háromszög
            Text("ALAPBEÁLLÍTÁSOK", color = Color.White.copy(alpha = 0.5f), fontSize = 12.sp, fontWeight = FontWeight.Bold)
            Spacer(modifier = Modifier.height(8.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                SettingTile(title = "Záridő", value = shutter, modifier = Modifier.weight(1f)) { activeSettingToEdit = "Záridő" }
                SettingTile(title = "Rekesz", value = aperture, modifier = Modifier.weight(1f)) { activeSettingToEdit = "Rekesz" }
            }
            Spacer(modifier = Modifier.height(12.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                SettingTile(title = "ISO", value = iso, modifier = Modifier.weight(1f)) { activeSettingToEdit = "ISO" }
                SettingTile(title = "Expo. Komp.", value = ev, modifier = Modifier.weight(1f)) { activeSettingToEdit = "Expo. Komp." }
            }

            Spacer(modifier = Modifier.height(24.dp))

            // Szekció: Képminőség
            Text("MINŐSÉG ÉS SZÍN", color = Color.White.copy(alpha = 0.5f), fontSize = 12.sp, fontWeight = FontWeight.Bold)
            Spacer(modifier = Modifier.height(8.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                SettingTile(title = "Fehéregyensúly", value = whiteBalance, modifier = Modifier.weight(1f)) { activeSettingToEdit = "Fehéregyensúly" }
                SettingTile(title = "Formátum", value = format, modifier = Modifier.weight(1f)) { activeSettingToEdit = "Formátum" }
            }

            Spacer(modifier = Modifier.height(24.dp))

            // Szekció: Fókusz és Mérés
            Text("FÓKUSZ ÉS MÉRÉS", color = Color.White.copy(alpha = 0.5f), fontSize = 12.sp, fontWeight = FontWeight.Bold)
            Spacer(modifier = Modifier.height(8.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                SettingTile(title = "Fókusz Mód", value = focusMode, modifier = Modifier.weight(1f)) { activeSettingToEdit = "Fókusz Mód" }
                SettingTile(title = "Fénymérés", value = metering, modifier = Modifier.weight(1f)) { activeSettingToEdit = "Fénymérés" }
            }

            Spacer(modifier = Modifier.height(24.dp))

            // Szekció: Rendszer
            Text("RENDSZER ÉS MENTÉS", color = Color.White.copy(alpha = 0.5f), fontSize = 12.sp, fontWeight = FontWeight.Bold)
            Spacer(modifier = Modifier.height(8.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                SettingTile(title = "Hajtásmód", value = driveMode, modifier = Modifier.weight(1f)) { activeSettingToEdit = "Hajtásmód" }
                SettingTile(title = "Mentés helye", value = target, modifier = Modifier.weight(1f)) { activeSettingToEdit = "Mentés helye" }
            }

            Spacer(modifier = Modifier.height(24.dp))
        }

        // 3. ALSÓ SÁV: ÓRIÁS EXPÓ GOMB
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(Color(0xFF121212)) // Sötét alsó sáv
                .padding(vertical = 16.dp),
            contentAlignment = Alignment.Center
        ) {
            Box(
                modifier = Modifier
                    .size(80.dp)
                    .clip(CircleShape)
                    .background(Color.White)
                    .clickable { /* TODO: Exponálás küldése a Pi-nek (Capture Target alapján) */ },
                contentAlignment = Alignment.Center
            ) {
                Box(modifier = Modifier.size(70.dp).border(3.dp, Color.Black.copy(alpha = 0.8f), CircleShape))
            }
        }
    }
}

// Segédkomponens egy beállítás-kártyához
@Composable
fun SettingTile(title: String, value: String, modifier: Modifier = Modifier, onClick: () -> Unit) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .background(Color.White.copy(alpha = 0.1f))
            .clickable { onClick() }
            .padding(16.dp)
    ) {
        Text(text = title, color = Color.White.copy(alpha = 0.6f), fontSize = 12.sp)
        Spacer(modifier = Modifier.height(4.dp))
        Text(text = value, color = Color(0xFFFFB74D), fontSize = 16.sp, fontWeight = FontWeight.Bold) // Narancs értékek
    }
}

// --- ÚJ FELÜLET: KAMERA INFÓ ---
@Composable
fun CameraInfoPage(onBack: () -> Unit) {
    Column(modifier = Modifier.fillMaxSize().padding(top = 16.dp)) {

        // 1. FEJLÉC
        Row(modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) { Icon(Icons.Default.ArrowBackIosNew, contentDescription = "Vissza", tint = Color.White) }
            Text("Kamera Információk", color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(start = 8.dp))
        }

        Spacer(modifier = Modifier.height(16.dp))

        // 2. GÖRGETHETŐ INFÓ KÁRTYÁK
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp)
        ) {

            // Fő "Hero" szekció (Nagy kamera név)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(24.dp))
                    .background(Brush.linearGradient(listOf(Color(0xFF2C2C2C), Color(0xFF1A1A1A))))
                    .padding(24.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(Icons.Default.CameraAlt, contentDescription = null, tint = Color(0xFFFFB74D), modifier = Modifier.size(48.dp))
                    Spacer(modifier = Modifier.height(12.dp))
                    Text("Nikon D610", color = Color.White, fontSize = 24.sp, fontWeight = FontWeight.Bold)
                    Text("PTP Csatlakozás (gPhoto2)", color = Color.White.copy(alpha = 0.6f), fontSize = 14.sp)
                }
            }

            Spacer(modifier = Modifier.height(24.dp))

            // 1. Kártya: Állapot és Tárhely
            InfoCard(title = "TÁRHELY ÉS ÁLLAPOT") {
                InfoRow(icon = Icons.Default.BatteryFull, label = "Akkumulátor szint", value = "85%")
                InfoRow(icon = Icons.Default.SdStorage, label = "Szabad hely (SD)", value = "14.2 GB")
                InfoRow(icon = Icons.Default.PhotoLibrary, label = "Hátralévő képek (~)", value = "420 (RAW)")
            }

            Spacer(modifier = Modifier.height(16.dp))

            // 2. Kártya: Hardver és Szoftver
            InfoCard(title = "HARDVER") {
                InfoRow(icon = Icons.Default.Memory, label = "Firmware verzió", value = "C: 1.04, L: 2.017")
                InfoRow(icon = Icons.Default.Numbers, label = "Szériaszám", value = "6023412")
                InfoRow(icon = Icons.Default.FilterCenterFocus, label = "Csatlakoztatott Objektív", value = "50mm f/1.8G")
            }

            Spacer(modifier = Modifier.height(16.dp))

            // 3. Kártya: Raspberry Pi Kapcsolat
            InfoCard(title = "HÁLÓZAT (RASPBERRY PI)") {
                InfoRow(icon = Icons.Default.BluetoothConnected, label = "Bluetooth jel (RSSI)", value = "-42 dBm (Kiváló)")
                InfoRow(icon = Icons.Default.Usb, label = "USB Port", value = "usb:001,005")
            }

            Spacer(modifier = Modifier.height(32.dp))
        }
    }
}

// --- SEGÉDKOMPONENSEK AZ INFÓ KÁRTYÁKHOZ ---

@Composable
fun InfoCard(title: String, content: @Composable () -> Unit) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Text(
            text = title,
            color = Color.White.copy(alpha = 0.5f),
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(start = 8.dp, bottom = 8.dp)
        )
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(Color.White.copy(alpha = 0.05f))
        ) {
            content()
        }
    }
}

@Composable
fun InfoRow(icon: ImageVector, label: String, value: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 14.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(imageVector = icon, contentDescription = null, tint = Color.White.copy(alpha = 0.4f), modifier = Modifier.size(20.dp))
            Spacer(modifier = Modifier.width(12.dp))
            Text(text = label, color = Color.White.copy(alpha = 0.8f), fontSize = 15.sp)
        }
        Text(text = value, color = Color(0xFFFFB74D), fontSize = 15.sp, fontWeight = FontWeight.Bold) // A kiemelt értékek narancssárgák
    }

    // Halvány elválasztó vonal (ha szükséges lenne sorok közé, most a kártya dizájn letisztult enélkül is, de tehetünk be)
    HorizontalDivider(color = Color.White.copy(alpha = 0.05f), modifier = Modifier.padding(horizontal = 16.dp))
}

// --- ADATSZERKEZET A GALÉRIÁHOZ ---
data class PhotoItem(
    val id: String,
    val filename: String,
    val format: String, // RAW vagy JPEG
    val shutter: String,
    val aperture: String,
    val iso: String,
    val isDownloaded: Boolean // Letöltöttük-e már a telefonra?
)

// --- ÚJ FELÜLET: GALÉRIA ---
@Composable
fun GalleryPage(onBack: () -> Unit) {
    // Dummy adatbázis a képekkel
    val dummyPhotos = remember {
        listOf(
            PhotoItem("1", "DSC_4021.NEF", "RAW", "1/250", "f/2.8", "ISO 800", true),
            PhotoItem("2", "DSC_4022.NEF", "RAW", "1/500", "f/4.0", "ISO 400", false),
            PhotoItem("3", "DSC_4023.JPG", "JPEG", "1/1000", "f/1.8", "ISO 100", true),
            PhotoItem("4", "DSC_4024.NEF", "RAW", "1/60", "f/8.0", "ISO 1600", false),
            PhotoItem("5", "DSC_4025.NEF", "RAW", "1/125", "f/5.6", "ISO 3200", false),
            PhotoItem("6", "DSC_4026.JPG", "JPEG", "2\"", "f/11", "ISO 100", false)
        )
    }

    // Melyik képet nyitottuk meg teljes méretben? (Ha null, akkor a rácsot látjuk)
    var selectedPhoto by remember { mutableStateOf<PhotoItem?>(null) }

    // Rendszerszintű visszalépés kezelése a Részletes nézetből
    BackHandler(enabled = selectedPhoto != null) {
        selectedPhoto = null
    }

    // Ha van kiválasztott kép, mutassuk a Részletes Nézetet
    if (selectedPhoto != null) {
        PhotoDetailPage(
            photo = selectedPhoto!!,
            onBack = { selectedPhoto = null }
        )
    } else {
        // --- 1. GALÉRIA RÁCS NÉZET ---
        Column(modifier = Modifier.fillMaxSize().padding(top = 16.dp)) {

            // Fejléc
            Row(modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack) { Icon(Icons.Default.ArrowBackIosNew, contentDescription = "Vissza", tint = Color.White) }
                Text("Kamera Galéria", color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(start = 8.dp).weight(1f))

                // Opció: Szűrés vagy Kijelölés gomb (későbbre)
                TextButton(onClick = { /* TODO: Többszörös kijelölés */ }) {
                    Text("Kiválaszt", color = Color(0xFFFFB74D), fontWeight = FontWeight.Bold)
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            // Fénykép Rács (3 oszlop)
            LazyVerticalGrid(
                columns = GridCells.Fixed(3),
                contentPadding = PaddingValues(horizontal = 2.dp, vertical = 2.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                items(dummyPhotos) { photo ->
                    Box(
                        modifier = Modifier
                            .aspectRatio(1f) // Négyzet alakú bélyegkép
                            .padding(2.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(Brush.linearGradient(listOf(Color(0xFF2C2C2C), Color(0xFF1A1A1A))))
                            .clickable { selectedPhoto = photo },
                        contentAlignment = Alignment.Center
                    ) {
                        // Kép helyőrző ikon
                        Icon(Icons.Default.Image, contentDescription = null, tint = Color.White.copy(alpha = 0.2f), modifier = Modifier.size(32.dp))

                        // Felső sor: RAW/JPEG jelző
                        Box(
                            modifier = Modifier.align(Alignment.TopStart).padding(4.dp).background(Color.Black.copy(alpha = 0.6f), RoundedCornerShape(4.dp)).padding(horizontal = 4.dp, vertical = 2.dp)
                        ) {
                            Text(photo.format, color = Color.White, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                        }

                        // Alsó sor: Letöltés állapot
                        if (photo.isDownloaded) {
                            Icon(
                                Icons.Default.DownloadDone,
                                contentDescription = "Letöltve",
                                tint = Color(0xFF81C784), // Zöld pipa
                                modifier = Modifier.align(Alignment.BottomEnd).padding(4.dp).size(16.dp).background(Color.Black.copy(alpha = 0.5f), CircleShape).padding(2.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

// --- ÚJ FELÜLET: KÉP RÉSZLETEZŐ NÉZET (TELJES KÉPERNYŐ) ---
@Composable
fun PhotoDetailPage(photo: PhotoItem, onBack: () -> Unit) {
    Column(modifier = Modifier.fillMaxSize().padding(top = 16.dp).background(Color(0xFF121212))) {

        // 1. Fejléc
        Row(modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) { Icon(Icons.Default.ArrowBackIosNew, contentDescription = "Vissza", tint = Color.White) }
            Text(photo.filename, color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(start = 8.dp))
        }

        Spacer(modifier = Modifier.height(16.dp))

        // 2. Kép (Nagy nézet)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f) // Kitölti a középső űrt
                .background(Color.Black),
            contentAlignment = Alignment.Center
        ) {
            Icon(Icons.Default.Image, contentDescription = null, tint = Color.White.copy(alpha = 0.1f), modifier = Modifier.size(120.dp))
            Text("Nagy felbontású kép helye", color = Color.White.copy(alpha = 0.3f), modifier = Modifier.align(Alignment.BottomCenter).padding(16.dp))
        }

        // 3. Alsó EXIF sáv és Vezérlők
        Column(
            modifier = Modifier.fillMaxWidth().background(Color(0xFF1E1E1E)).padding(16.dp)
        ) {
            // EXIF Adatok sorban
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly
            ) {
                ExifItem("ZÁRIDŐ", photo.shutter)
                ExifItem("REKESZ", photo.aperture)
                ExifItem("ISO", photo.iso)
            }

            Spacer(modifier = Modifier.height(24.dp))

            // Műveletek (Gomb)
            Button(
                onClick = { /* TODO: Fájl letöltése a Pi-ről a telefonra */ },
                modifier = Modifier.fillMaxWidth().height(50.dp),
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (photo.isDownloaded) Color(0xFF388E3C) else Color(0xFFFFB74D) // Zöld ha kész, Narancs ha még nincs
                )
            ) {
                Icon(
                    imageVector = if (photo.isDownloaded) Icons.Default.DownloadDone else Icons.Default.CloudDownload,
                    contentDescription = null,
                    tint = if (photo.isDownloaded) Color.White else Color.Black
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = if (photo.isDownloaded) "Letöltve a telefonra" else "Kép letöltése (Teljes méret)",
                    color = if (photo.isDownloaded) Color.White else Color.Black,
                    fontWeight = FontWeight.Bold,
                    fontSize = 16.sp
                )
            }
        }
    }
}

// Segédkomponens az EXIF adatok kiírásához
@Composable
fun ExifItem(label: String, value: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(text = label, color = Color.White.copy(alpha = 0.5f), fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
        Spacer(modifier = Modifier.height(4.dp))
        Text(text = value, color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.Bold)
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