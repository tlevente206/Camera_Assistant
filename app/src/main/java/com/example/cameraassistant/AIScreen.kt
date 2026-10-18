package com.example.cameraassistant

import android.content.Context
import android.graphics.Bitmap
import android.graphics.ImageDecoder
import android.net.Uri
import android.os.Build
import android.provider.MediaStore
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import coil.compose.AsyncImage
import com.google.ai.client.generativeai.GenerativeModel
import com.google.ai.client.generativeai.type.content
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
fun AIScreen() {
    val pagerState = rememberPagerState(pageCount = { 2 })

    Column(modifier = Modifier.fillMaxSize().padding(top = 24.dp)) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
            Text("AI Fotólabor", fontSize = 28.sp, fontWeight = FontWeight.Bold, color = Color.White)
            Text(if (pagerState.currentPage == 0) "Kép utólagos elemzése" else "Előzetes beállítás-értékelő", fontSize = 14.sp, color = Color.White.copy(alpha = 0.5f))
        }

        Spacer(modifier = Modifier.height(24.dp))

        HorizontalPager(
            state = pagerState,
            modifier = Modifier.weight(1f)
        ) { page ->
            when (page) {
                0 -> AIImageAnalyzerPage()
                1 -> AISettingsEvaluatorPage()
            }
        }

        Row(modifier = Modifier.fillMaxWidth().padding(bottom = 16.dp), horizontalArrangement = Arrangement.Center) {
            repeat(2) { iteration ->
                val color = if (pagerState.currentPage == iteration) Color.White else Color.White.copy(alpha = 0.3f)
                Box(modifier = Modifier.padding(4.dp).clip(CircleShape).background(color).size(8.dp))
            }
        }
    }
}

@Composable
fun AIImageAnalyzerPage() {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()

    var showSourceMenu by remember { mutableStateOf(false) }
    var selectedImageUri by remember { mutableStateOf<Uri?>(null) }
    var isRawImage by remember { mutableStateOf(false) }
    var aiResponse by remember { mutableStateOf("") }
    var isAnalyzing by remember { mutableStateOf(false) }

    val photoPickerLauncher = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) {
            selectedImageUri = uri
            showSourceMenu = false
            val filename = uri.path?.lowercase() ?: ""
            isRawImage = filename.endsWith(".dng") || filename.endsWith(".nef") || filename.endsWith(".cr2") || filename.endsWith(".arw")

            coroutineScope.launch {
                isAnalyzing = true
                aiResponse = ""
                analyzeImageWithGemini(context, uri, isRawImage) { result ->
                    aiResponse = result
                    isAnalyzing = false
                }
            }
        }
    }

    if (showSourceMenu) {
        Dialog(onDismissRequest = { showSourceMenu = false }) {
            Surface(shape = RoundedCornerShape(24.dp), color = Color(0xFF2C2C2C), modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(24.dp)) {
                    Text("Kép kiválasztása", color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.Bold)
                    Spacer(modifier = Modifier.height(24.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(Color.White.copy(alpha = 0.1f)).clickable {
                            photoPickerLauncher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                        }.padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Default.PhotoLibrary, contentDescription = null, tint = Color(0xFFFFB74D))
                        Spacer(modifier = Modifier.width(16.dp))
                        Text("Telefon Galériájából", color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.Medium)
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(Color.White.copy(alpha = 0.1f)).clickable {
                            showSourceMenu = false
                            Toast.makeText(context, "Csatlakozz a Raspberry Pi-hez a képek eléréséhez!", Toast.LENGTH_SHORT).show()
                        }.padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Default.CameraAlt, contentDescription = null, tint = Color(0xFF81C784))
                        Spacer(modifier = Modifier.width(16.dp))
                        Text("Kamera SD Kártyájáról", color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.Medium)
                    }
                }
            }
        }
    }

    Column(modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()), horizontalAlignment = Alignment.CenterHorizontally) {
        if (selectedImageUri == null) {
            Spacer(modifier = Modifier.height(32.dp))
            Box(
                modifier = Modifier.size(120.dp).clip(CircleShape).background(Color.White.copy(alpha = 0.1f)).border(2.dp, Color.White.copy(alpha = 0.3f), CircleShape).clickable { showSourceMenu = true },
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Default.Add, contentDescription = "Kép hozzáadása", tint = Color.White, modifier = Modifier.size(48.dp))
            }
            Spacer(modifier = Modifier.height(24.dp))
            Text("Tölts fel egy képet az elemzéshez!", color = Color.White.copy(alpha = 0.6f))
        } else {
            Box(modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp).height(250.dp).clip(RoundedCornerShape(24.dp)).clickable { showSourceMenu = true }) {
                AsyncImage(model = selectedImageUri, contentDescription = "Kiválasztott fotó", contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
                Box(modifier = Modifier.align(Alignment.TopStart).padding(16.dp).background(Color.Black.copy(alpha = 0.7f), RoundedCornerShape(8.dp)).padding(horizontal = 8.dp, vertical = 4.dp)) {
                    Text(if (isRawImage) "RAW FOTÓ" else "JPG FOTÓ", color = Color(0xFFFFB74D), fontWeight = FontWeight.Bold, fontSize = 12.sp)
                }
            }
            Spacer(modifier = Modifier.height(24.dp))
            GlassCard {
                if (isAnalyzing) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
                        CircularProgressIndicator(color = Color(0xFFFFB74D))
                        Spacer(modifier = Modifier.height(16.dp))
                        Text("A Gemini elemzi a képedet...", color = Color.White)
                    }
                } else {
                    Column {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.AutoAwesome, contentDescription = null, tint = Color(0xFFFFB74D))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Szakmai Értékelés", fontSize = 18.sp, fontWeight = FontWeight.Bold, color = Color.White)
                        }
                        Spacer(modifier = Modifier.height(16.dp))
                        Text(text = aiResponse, color = Color.White.copy(alpha = 0.85f), fontSize = 15.sp, lineHeight = 22.sp)
                    }
                }
            }
            Spacer(modifier = Modifier.height(32.dp))
        }
    }
}

@Composable
fun AISettingsEvaluatorPage() {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()

    // A 15 választható fotós téma
    val photographySubjects = listOf(
        "Tájkép (Nappal)", "Tájkép (Napkelte/Naplemente)", "Portré (Természetes fény)", "Portré (Vakuval)",
        "Makró (Rovarok, Virágok)", "Vadállatok / Madarak", "Sport / Gyors mozgás", "Tejút / Éjszakai égbolt",
        "Hosszú expozíció (Vízesés)", "Éjszakai városkép", "Utcafotózás (Street)", "Építészet / Ingatlan",
        "Esemény / Esküvő", "Tárgyfotó / Termék", "Asztrofotó (Mélyég)"
    )

    var expanded by remember { mutableStateOf(false) }
    var selectedSubject by remember { mutableStateOf(photographySubjects[0]) }

    var currentSettings by remember { mutableStateOf("Még nincs lekérve (Kattints a gombra)") }
    var envData by remember { mutableStateOf("Környezeti adatok: Még nincsenek lekérve") }
    var isFetchingData by remember { mutableStateOf(false) }

    var isAnalyzing by remember { mutableStateOf(false) }
    var aiResponse by remember { mutableStateOf("") }

    Column(modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()), horizontalAlignment = Alignment.CenterHorizontally) {

        GlassCard {
            Text("1. Mit szeretnél fotózni?", fontSize = 16.sp, fontWeight = FontWeight.Bold, color = Color.White)
            Spacer(modifier = Modifier.height(12.dp))

            Box(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(Color.White.copy(alpha = 0.1f)).clickable { expanded = true }.padding(16.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(selectedSubject, color = Color.White, fontSize = 16.sp)
                    Icon(if (expanded) Icons.Default.KeyboardArrowUp else Icons.Default.KeyboardArrowDown, contentDescription = null, tint = Color(0xFFFFB74D))
                }

                DropdownMenu(
                    expanded = expanded,
                    onDismissRequest = { expanded = false },
                    modifier = Modifier.fillMaxWidth(0.9f).background(Color(0xFF2C2C2C))
                ) {
                    photographySubjects.forEach { subject ->
                        DropdownMenuItem(
                            text = { Text(subject, color = Color.White) },
                            onClick = {
                                selectedSubject = subject
                                expanded = false
                                aiResponse = ""
                            }
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        GlassCard {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("2. Valós Adatok", fontSize = 16.sp, fontWeight = FontWeight.Bold, color = Color.White)

                Button(
                    onClick = {
                        if (!isFetchingData) {
                            isFetchingData = true
                            coroutineScope.launch {
                                val statusResponse = sendBluetoothCommand(context, "GET_STATUS")
                                var shutterVal = "--"
                                var apertureVal = "--"
                                var isoVal = "--"

                                if (!statusResponse.contains("ERROR") && statusResponse.contains("SHUTTER=")) {
                                    statusResponse.split(";").forEach { part ->
                                        val kv = part.split("=")
                                        if (kv.size == 2) {
                                            when (kv[0]) {
                                                "SHUTTER" -> shutterVal = kv[1]
                                                "APERTURE" -> apertureVal = kv[1]
                                                "ISO" -> isoVal = kv[1]
                                            }
                                        }
                                    }
                                }
                                currentSettings = "Záridő: $shutterVal, Rekesz: $apertureVal, ISO: $isoVal"

                                val sensorResponse = sendBluetoothCommand(context, "GET_SENSORS")
                                var windVal = "--"
                                var tempVal = "--"

                                if (!sensorResponse.contains("ERROR") && sensorResponse.contains("WIND=")) {
                                    sensorResponse.split(";").forEach { part ->
                                        val kv = part.split("=")
                                        if (kv.size == 2) {
                                            when (kv[0]) {
                                                "WIND" -> windVal = kv[1]
                                                "TEMP" -> tempVal = kv[1]
                                            }
                                        }
                                    }
                                }
                                envData = "Pi Szenzorok -> Hőmérséklet: $tempVal °C | Szélsebesség: $windVal km/h"

                                isFetchingData = false
                                Toast.makeText(context, "Adatok sikeresen frissítve!", Toast.LENGTH_SHORT).show()
                            }
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFFFB74D)),
                    shape = RoundedCornerShape(10.dp),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                ) {
                    if (isFetchingData) {
                        CircularProgressIndicator(color = Color.Black, modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                    } else {
                        Icon(Icons.Default.Tune, contentDescription = null, tint = Color.Black, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Frissítés", color = Color.Black, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.CameraAlt, contentDescription = null, tint = Color.White.copy(alpha = 0.6f), modifier = Modifier.size(20.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text("Kamera: ", color = Color.White.copy(alpha = 0.6f), fontSize = 14.sp)
                Text(currentSettings, color = Color(0xFFFFB74D), fontWeight = FontWeight.Bold, fontSize = 14.sp)
            }
            Spacer(modifier = Modifier.height(8.dp))
            HorizontalDivider(color = Color.White.copy(alpha = 0.1f))
            Spacer(modifier = Modifier.height(8.dp))
            Text(envData, color = Color.White.copy(alpha = 0.6f), fontSize = 13.sp, lineHeight = 18.sp)
        }

        Spacer(modifier = Modifier.height(24.dp))

        Button(
            onClick = {
                coroutineScope.launch {
                    isAnalyzing = true
                    aiResponse = ""
                    evaluateSettingsWithGemini(selectedSubject, currentSettings, envData) { result ->
                        aiResponse = result
                        isAnalyzing = false
                    }
                }
            },
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp).height(56.dp),
            shape = RoundedCornerShape(16.dp),
            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFFFB74D))
        ) {
            Icon(Icons.Default.AutoAwesome, contentDescription = null, tint = Color.Black)
            Spacer(modifier = Modifier.width(8.dp))
            Text("Beállítások Értékelése", color = Color.Black, fontWeight = FontWeight.Bold, fontSize = 16.sp)
        }

        Spacer(modifier = Modifier.height(24.dp))

        // Eredmény kártya
        if (isAnalyzing || aiResponse.isNotEmpty()) {
            GlassCard {
                if (isAnalyzing) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
                        CircularProgressIndicator(color = Color(0xFFFFB74D))
                        Spacer(modifier = Modifier.height(16.dp))
                        Text("Valós szenzor és kamera adatok elemzése...", color = Color.White)
                    }
                } else {
                    Column {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.AutoAwesome, contentDescription = null, tint = Color(0xFFFFB74D))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("AI Javaslat", fontSize = 18.sp, fontWeight = FontWeight.Bold, color = Color.White)
                        }
                        Spacer(modifier = Modifier.height(16.dp))
                        Text(text = aiResponse, color = Color.White.copy(alpha = 0.85f), fontSize = 15.sp, lineHeight = 22.sp)
                    }
                }
            }
            Spacer(modifier = Modifier.height(32.dp))
        }
    }
}

suspend fun analyzeImageWithGemini(context: Context, imageUri: Uri, isRaw: Boolean, onResult: (String) -> Unit) {
    withContext(Dispatchers.IO) {
        try {
            val bitmap = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                val source = ImageDecoder.createSource(context.contentResolver, imageUri)
                ImageDecoder.decodeBitmap(source)
            } else {
                @Suppress("DEPRECATION")
                MediaStore.Images.Media.getBitmap(context.contentResolver, imageUri)
            }
            val softwareBitmap = bitmap.copy(Bitmap.Config.ARGB_8888, true)

            val generativeModel = GenerativeModel(
                modelName = "gemini-3.6-flash",
                apiKey = "INSERT API KEY HERE"
            )

            val prompt = if (isRaw) {
                """
                Te egy profi, díjnyertes fotós mentor vagy. Vizsgáld meg a mellékelt nyers (RAW) fotót!
                Kérlek, a következő szempontok alapján adj részletes, tagolt szakmai értékelést:
                1. Téma és Műfaj: Állapítsd meg, mi a fotó fő témája és elemezd a kompozíciót.
                2. Technikai minőség: Értékeld a fókuszt, az expozíciót és a fényeket.
                3. Utómunka potenciál: Mivel ez egy RAW kép, mit lehetne kihozni belőle utómunkával? (Árnyékok, csúcsfények, fehéregyensúly, színek).
                4. BÓNUSZ TIPP: Mitől lehetett volna még jobb a kép már az elkészítésekor?
                """
            } else {
                """
                Te egy profi, díjnyertes fotós mentor vagy. Vizsgáld meg a mellékelt feldolgozott (JPG/Kész) fotót!
                Kérlek, a következő szempontok alapján adj részletes, tagolt szakmai értékelést:
                1. Téma és Műfaj: Állapítsd meg, mi a fotó fő témája és elemezd a kompozíciót.
                2. Látvány: Értékeld a színeket, az expozíciót, a fényeket és a hangulatot.
                3. Hibák: Emeld ki, ha vannak zavaró elemek vagy technikai hibák.
                4. BÓNUSZ TIPP: Mitől lehetne még profibb vagy ütősebb ez a kép?
                """
            }

            val response = generativeModel.generateContent(content { image(softwareBitmap); text(prompt) })
            withContext(Dispatchers.Main) { onResult(response.text ?: "Nem érkezett válasz az AI-tól.") }
        } catch (e: Exception) {
            withContext(Dispatchers.Main) { onResult("Hiba történt az elemzés során:\n${e.localizedMessage}") }
        }
    }
}

suspend fun evaluateSettingsWithGemini(subject: String, settings: String, envData: String, onResult: (String) -> Unit) {
    withContext(Dispatchers.IO) {
        try {
            val generativeModel = GenerativeModel(
                modelName = "gemini-3.6-flash",
                apiKey = "INSERT API KEY HERE"
            )

            val prompt = """
                Te egy profi fotós mentor vagy. A tanítványod éppen kint van a terepen, és a következő képet szeretné elkészíteni: '$subject'.
                
                A rendelkezésre álló környezeti és szenzor adatok a következők:
                $envData
                
                A fényképezőgép jelenlegi beállításai, amivel lőni akar:
                $settings
                
                Kérlek, add meg a következőket egy laza, de szakmai, barátságos stílusban, markdown formázással tagolva:
                1. Jelenlegi beállítások értékelése: Jó lesz így, vagy elrontja a képet? (Vedd figyelembe az időjárást és a fényt is!)
                2. Ideális beállítások: Mik lennének az optimális értékek (Záridő, Rekesz, ISO) ehhez a témához és fényviszonyokhoz?
                3. BÓNUSZ TIPP: Egy profi trükk (pl. fókuszálási tipp, kompozíciós tanács, vagy figyelmeztetés a pára miatt).
            """.trimIndent()

            val response = generativeModel.generateContent(prompt)
            withContext(Dispatchers.Main) { onResult(response.text ?: "Nem érkezett válasz az AI-tól.") }
        } catch (e: Exception) {
            withContext(Dispatchers.Main) { onResult("Hiba történt:\n${e.localizedMessage}") }
        }
    }
}