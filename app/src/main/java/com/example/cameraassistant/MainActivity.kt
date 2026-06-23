package com.example.cameraassistant

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.filled.Cloud
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.DeviceThermostat
import androidx.compose.material.icons.filled.Map
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.WaterDrop
import androidx.compose.material.icons.filled.WbSunny
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.compose.*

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

// Navigációs elemek definíciója
sealed class BottomNavItem(val route: String, val icon: ImageVector, val label: String) {
    object Weather : BottomNavItem("weather", Icons.Default.WbSunny, "Időjárás")
    object Camera : BottomNavItem("camera", Icons.Default.CameraAlt, "Kamera")
    object Map : BottomNavItem("map", Icons.Default.Map, "Térkép")
    object AI : BottomNavItem("ai", Icons.Default.Star, "AI Labor")
}

// 1. ÚJ KOMPONENS: A menő, fotós hangulatú színátmenetes háttér
@Composable
fun MainBackground(content: @Composable () -> Unit) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                brush = Brush.verticalGradient(
                    colors = listOf(
                        Color(0xFF1A1C29), // Mély éjszakai kék/fekete
                        Color(0xFF321E30), // Alkonyati lila
                        Color(0xFF4A2832), // Sötét magenta
                        Color(0xFF743A36)  // Napkelte narancs alul
                    )
                )
            )
    ) {
        content()
    }
}

// 2. ÚJ KOMPONENS: Az újrahasznosítható LIQUID GLASS (üveg) kártya
@Composable
fun GlassCard(
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp)
            .shadow(
                elevation = 12.dp,
                shape = RoundedCornerShape(28.dp),
                clip = false,
                ambientColor = Color.Black.copy(alpha = 0.5f),
                spotColor = Color.Black.copy(alpha = 0.1f)
            )
            .clip(RoundedCornerShape(28.dp))
            .background(Color.White.copy(alpha = 0.07f)) // Rendkívül finom, áttetsző fehér alap
            .border(
                width = 1.dp,
                brush = Brush.verticalGradient(
                    colors = listOf(
                        Color.White.copy(alpha = 0.15f), // Felül csillanó fehér él
                        Color.White.copy(alpha = 0.02f)  // Alul elmosódó él
                    )
                ),
                shape = RoundedCornerShape(28.dp)
            )
    ) {
        Column(
            modifier = Modifier.padding(24.dp),
            content = content
        )
        }
    }


@Composable
fun MainAppScreen() {
    val navController = rememberNavController()

    // Beágyazzuk az egész appot a színátmenetes háttérbe
    MainBackground {
        Scaffold(
            // Átlátszóvá tesszük a Scaffold hátterét, hogy látszódjon a színátmenetünk
            containerColor = Color.Transparent,
            bottomBar = { AppBottomNavigation(navController = navController) }
        ) { innerPadding ->
            NavHost(
                navController = navController,
                startDestination = BottomNavItem.Weather.route,
                modifier = Modifier.padding(innerPadding)
            ) {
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
    val items = listOf(
        BottomNavItem.Weather,
        BottomNavItem.Camera,
        BottomNavItem.Map,
        BottomNavItem.AI
    )

    // Az alsó sávot is picit üveghatásúvá tesszük
    NavigationBar(
        containerColor = Color.Black.copy(alpha = 0.3f),
        tonalElevation = 0.dp
    ) {
        val navBackStackEntry by navController.currentBackStackEntryAsState()
        val currentRoute = navBackStackEntry?.destination?.route

        items.forEach { item ->
            val selected = currentRoute == item.route
            NavigationBarItem(
                icon = {
                    Icon(
                        item.icon,
                        contentDescription = item.label,
                        tint = if (selected) Color(0xFFFFB74D) else Color.White.copy(alpha = 0.6f)
                    )
                },
                label = {
                    Text(
                        item.label,
                        color = if (selected) Color(0xFFFFB74D) else Color.White.copy(alpha = 0.6f)
                    )
                },
                selected = selected,
                colors = NavigationBarItemDefaults.colors(
                    indicatorColor = Color.White.copy(alpha = 0.1f)
                ),
                onClick = {
                    navController.navigate(item.route) {
                        popUpTo(navController.graph.findStartDestination().id) { saveState = true }
                        launchSingleTop = true
                        restoreState = true
                    }
                }
            )
        }
    }
}

// --- 3. LÉPÉS: A FŐ KÉPERNYŐK FELVÁZOLÁSA MODERN DESIGNNAL ---

@Composable
fun WeatherScreen() {
    // Ez a PagerState felelős a lapozásért és a pöttyök állapotáért (3 oldalunk van)
    val pagerState = rememberPagerState(pageCount = { 3 })

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(top = 24.dp)
    ) {
        // Fejléc, ami fix marad lapozáskor is
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text("Debrecen", fontSize = 28.sp, fontWeight = FontWeight.Bold, color = Color.White)
            Text("Jelenlegi helyzeted", fontSize = 14.sp, color = Color.White.copy(alpha = 0.6f))
        }

        Spacer(modifier = Modifier.height(16.dp))

        // A lapozható tartalom
        HorizontalPager(
            state = pagerState,
            modifier = Modifier.weight(1f) // Kitölti a maradék helyet a pöttyök felett
        ) { page ->
            // Az alapján, hogy melyik oldalon vagyunk, más tartalmat töltünk be
            when (page) {
                0 -> WeatherForecastPage()
                1 -> AlpenglowPage()
                2 -> PiSensorPage()
            }
        }

        // A 3 pötty (Page Indicator) alul
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 16.dp),
            horizontalArrangement = Arrangement.Center
        ) {
            repeat(3) { iteration ->
                // Ha a pötty az aktuális oldalhoz tartozik, világít, ha nem, halvány
                val color = if (pagerState.currentPage == iteration) {
                    Color.White
                } else {
                    Color.White.copy(alpha = 0.3f)
                }
                Box(
                    modifier = Modifier
                        .padding(4.dp)
                        .clip(CircleShape)
                        .background(color)
                        .size(8.dp)
                )
            }
        }
    }
}

// --- AZ 1. OLDAL: IDŐJÁRÁS ELŐREJELZÉS ---
@Composable
fun WeatherForecastPage() {
    // A verticalScroll lehetővé teszi, hogy lefelé görgethető legyen a 7 napos lista
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState()),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // Jelenlegi fő adatok
        GlassCard {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text("21°C", fontSize = 54.sp, fontWeight = FontWeight.Light, color = Color.White)
                    Text("Tiszta égbolt", fontSize = 16.sp, color = Color.White.copy(alpha = 0.8f))
                }
                Icon(
                    Icons.Default.WbSunny,
                    contentDescription = null,
                    tint = Color(0xFFFFB74D),
                    modifier = Modifier.size(64.dp)
                )
            }
        }

        // 7 Napos előrejelzés lista
        GlassCard {
            Text("7 Napos Előrejelzés", fontSize = 18.sp, fontWeight = FontWeight.Bold, color = Color.White)
            Spacer(modifier = Modifier.height(16.dp))

            // Dummy adatok a látvány kedvéért
            val days = listOf("Ma", "Hétfő", "Kedd", "Szerda", "Csütörtök", "Péntek", "Szombat")
            val temps = listOf("21° / 12°", "23° / 14°", "19° / 11°", "20° / 10°", "22° / 13°", "25° / 16°", "26° / 17°")

            days.forEachIndexed { index, day ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(day, color = Color.White, modifier = Modifier.weight(1f))
                    // Váltogatjuk az ikont a látvány kedvéért
                    Icon(
                        if (index % 3 == 0) Icons.Default.Cloud else Icons.Default.WbSunny,
                        contentDescription = null,
                        tint = if (index % 3 == 0) Color.White.copy(alpha = 0.7f) else Color(0xFFFFB74D),
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(16.dp))
                    Text(temps[index], color = Color.White, fontWeight = FontWeight.Medium)
                }
                // Vékony elválasztó vonal a napok között (az utolsónál nem kell)
                if (index != days.size - 1) {
                    Divider(color = Color.White.copy(alpha = 0.1f), thickness = 1.dp)
                }
            }
        }
    }
}

// --- A 2. OLDAL: ALPENGLOW ÉS FOTÓS ADATOK ---
@Composable
fun AlpenglowPage() {
    Column(
        modifier = Modifier.fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        GlassCard {
            Text("Alpenglow Előrejelzés", fontSize = 18.sp, fontWeight = FontWeight.Bold, color = Color.White)
            Spacer(modifier = Modifier.height(16.dp))

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Column {
                    Text("Minőség", fontSize = 12.sp, color = Color.White.copy(alpha = 0.6f))
                    Text("Kiváló (85%)", fontSize = 16.sp, fontWeight = FontWeight.Medium, color = Color(0xFF81C784))
                }
                Column(horizontalAlignment = Alignment.End) {
                    Text("Naplemente", fontSize = 12.sp, color = Color.White.copy(alpha = 0.6f))
                    Text("20:14", fontSize = 16.sp, fontWeight = FontWeight.Medium, color = Color.White)
                }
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

// --- A 3. OLDAL: RASPBERRY PI SZENZOROK ---
@Composable
fun PiSensorPage() {
    Column(
        modifier = Modifier.fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        GlassCard {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier.size(10.dp).clip(CircleShape).background(Color(0xFF81C784))
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text("Raspberry Pi - Élő adatok", fontSize = 18.sp, fontWeight = FontWeight.Bold, color = Color.White)
            }

            Spacer(modifier = Modifier.height(24.dp))

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(Icons.Default.DeviceThermostat, contentDescription = null, tint = Color(0xFFFF5252), modifier = Modifier.size(32.dp))
                    Text("Hőmérséklet", fontSize = 12.sp, color = Color.White.copy(alpha = 0.6f))
                    Text("18.4 °C", fontSize = 20.sp, fontWeight = FontWeight.Medium, color = Color.White)
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(Icons.Default.WaterDrop, contentDescription = null, tint = Color(0xFF4FC3F7), modifier = Modifier.size(32.dp))
                    Text("Páratartalom", fontSize = 12.sp, color = Color.White.copy(alpha = 0.6f))
                    Text("52 %", fontSize = 20.sp, fontWeight = FontWeight.Medium, color = Color.White)
                }
            }
        }
    }
}

@Composable
fun CameraScreen() {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(top = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text("Távvezérlés", fontSize = 28.sp, fontWeight = FontWeight.Bold, color = Color.White)
        Text("Raspberry Pi & Fényképező", fontSize = 14.sp, color = Color.White.copy(alpha = 0.6f))

        Spacer(modifier = Modifier.height(16.dp))

        // 1. Kártya: Bluetooth kapcsolat állapota
        GlassCard {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text("Állapot: Nincs csatlakozva", fontSize = 16.sp, color = Color.White)
                    Text("Keresés folyamatban...", fontSize = 12.sp, color = Color.White.copy(alpha = 0.6f))
                }
                Button(
                    onClick = { /* Majd ide jön a Bluetooth logika */ },
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF1976D2))
                ) {
                    Text("Csatlakozás")
                }
            }
        }

        // 2. Kártya: Exponáló gomb és beállítások
        GlassCard {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text("Kamera Vezérlő", fontSize = 18.sp, fontWeight = FontWeight.Bold, color = Color.White)
                Spacer(modifier = Modifier.height(24.dp))

                // Nagy exponáló gomb imitáció
                Button(
                    onClick = { /* Fénykép készítése */ },
                    modifier = Modifier.size(100.dp),
                    shape = RoundedCornerShape(50.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = Color.White.copy(alpha = 0.2f))
                ) {
                    Icon(
                        Icons.Default.CameraAlt,
                        contentDescription = "Exponálás",
                        modifier = Modifier.size(48.dp),
                        tint = Color.White
                    )
                }

                Spacer(modifier = Modifier.height(24.dp))

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceAround) {
                    Text("ISO: Auto", color = Color.White.copy(alpha = 0.7f))
                    Text("Zár: 1/200", color = Color.White.copy(alpha = 0.7f))
                }
            }
        }
    }
}

@Composable
fun AIScreen() {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(top = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text("AI Fotólabor", fontSize = 28.sp, fontWeight = FontWeight.Bold, color = Color.White)
        Text("Kompozíció és minőség elemzés", fontSize = 14.sp, color = Color.White.copy(alpha = 0.6f))

        Spacer(modifier = Modifier.height(16.dp))

        // 1. Kártya: Képfeltöltés
        GlassCard {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(150.dp)
                        .background(Color.White.copy(alpha = 0.1f), RoundedCornerShape(16.dp))
                        .border(1.dp, Color.White.copy(alpha = 0.3f), RoundedCornerShape(16.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Text("Válassz ki egy képet a galériából", color = Color.White.copy(alpha = 0.5f))
                }

                Spacer(modifier = Modifier.height(16.dp))

                Button(
                    onClick = { /* Képkiválasztó logika */ },
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF8E24AA)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Kép kiválasztása")
                }
            }
        }

        // 2. Kártya: AI Eredmény vázlat
        GlassCard {
            Text("AI Értékelés (Minta)", fontSize = 18.sp, fontWeight = FontWeight.Bold, color = Color.White)
            Spacer(modifier = Modifier.height(12.dp))
            Text("Kompozíció: A harmadolási szabályt remekül alkalmaztad. A fények dinamikája megfelelő, de a bal alsó sarok kissé alulexponált.",
                fontSize = 14.sp,
                color = Color.White.copy(alpha = 0.8f))
        }
    }
}

@Composable
fun MapScreen() {
    MainBackground {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            GlassCard {
                Text("Térkép és Strava Integráció", fontSize = 20.sp, fontWeight = FontWeight.Bold, color = Color.White)
                Spacer(modifier = Modifier.height(8.dp))
                Text("Itt jelenik majd meg az útvonalad és a pozíciód.", color = Color.White.copy(alpha = 0.7f))
            }
        }
    }
}



// --- ELŐNÉZET ---
@Preview(showBackground = true, showSystemUi = true)
@Composable
fun MainAppPreview() {
    MaterialTheme {
        MainAppScreen()
    }
}