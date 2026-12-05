package com.alphaxk.studio

import android.graphics.Typeface
import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.TextFields
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import android.graphics.BitmapFactory
import java.io.File

private val Ink = Color(0xFF0B1020)
private val Panel = Color(0xFF151D32)
private val Accent = Color(0xFF8B7CFF)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { AlphaStudioApp() }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AlphaStudioApp() {
    val context = LocalContext.current
    var imageUri by remember { mutableStateOf<Uri?>(null) }
    var overlayText by remember { mutableStateOf("Your design starts here") }
    var importedFonts by remember { mutableStateOf(listOf<File>()) }
    var selectedFont by remember { mutableStateOf<File?>(null) }
    val imagePicker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { imageUri = it }
    val fontPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            runCatching {
                context.contentResolver.openInputStream(uri)?.use { input ->
                    val target = File(context.filesDir, "font_${System.currentTimeMillis()}.ttf")
                    target.outputStream().use(input::copyTo)
                    importedFonts = importedFonts + target
                    selectedFont = target
                }
            }
        }
    }
    val typeface = remember(selectedFont) {
        selectedFont?.let { runCatching { Typeface.createFromFile(it) }.getOrNull() }
    }

    MaterialTheme(colorScheme = darkColorScheme(
        background = Ink, surface = Panel, primary = Accent,
        onBackground = Color.White, onSurface = Color.White
    )) {
        Scaffold(containerColor = Ink, topBar = {
            CenterAlignedTopAppBar(
                title = { Text("ALPHA STUDIO", fontWeight = FontWeight.Black, letterSpacing = 2.sp) },
                colors = TopAppBarDefaults.centerAlignedTopAppBarColors(containerColor = Ink, titleContentColor = Color.White)
            )
        }) { padding ->
            LazyColumn(
                modifier = Modifier.fillMaxSize().padding(padding).padding(horizontal = 18.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
                contentPadding = PaddingValues(bottom = 28.dp)
            ) {
                item {
                    Text("CREATIVE WORKSPACE", color = Accent, fontSize = 11.sp, fontWeight = FontWeight.Bold, letterSpacing = 2.sp)
                    Text("Make it yours.", color = Color.White, fontSize = 30.sp, fontWeight = FontWeight.ExtraBold)
                    Text("A mobile design playground for your ideas.", color = Color.LightGray, fontSize = 14.sp)
                }
                item {
                    Card(colors = CardDefaults.cardColors(containerColor = Panel), shape = RoundedCornerShape(24.dp)) {
                        Box(Modifier.fillMaxWidth().height(270.dp).padding(14.dp).background(Color(0xFF202A43), RoundedCornerShape(18.dp)), contentAlignment = Alignment.Center) {
                            val uri = imageUri
                            if (uri != null) {
                                val bitmap = remember(uri) { runCatching {
                                    context.contentResolver.openInputStream(uri)?.use(BitmapFactory::decodeStream)
                                }.getOrNull() }
                                if (bitmap != null) Image(bitmap.asImageBitmap(), null, modifier = Modifier.fillMaxSize())
                            } else {
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Icon(Icons.Default.Image, null, tint = Accent, modifier = Modifier.size(42.dp))
                                    Text("Choose a canvas image", color = Color.LightGray)
                                }
                            }
                            Surface(color = Color(0x99070B16), shape = RoundedCornerShape(10.dp), modifier = Modifier.align(Alignment.BottomCenter).padding(10.dp)) {
                                Text(overlayText, color = Color.White, fontSize = 19.sp, fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp))
                            }
                        }
                    }
                }
                item {
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Button(onClick = { imagePicker.launch("image/*") }, modifier = Modifier.weight(1f)) {
                            Icon(Icons.Default.Image, null); Spacer(Modifier.width(6.dp)); Text("Add image")
                        }
                        OutlinedButton(onClick = { fontPicker.launch(arrayOf("font/ttf", "font/otf", "application/octet-stream")) }, modifier = Modifier.weight(1f)) {
                            Icon(Icons.Default.Add, null); Spacer(Modifier.width(6.dp)); Text("Import font")
                        }
                    }
                }
                item {
                    Card(colors = CardDefaults.cardColors(containerColor = Panel), shape = RoundedCornerShape(20.dp)) {
                        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Default.TextFields, null, tint = Accent)
                                Spacer(Modifier.width(8.dp))
                                Text("TEXT LAYER", fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
                            }
                            OutlinedTextField(value = overlayText, onValueChange = { overlayText = it }, modifier = Modifier.fillMaxWidth(), label = { Text("Your text") }, minLines = 2)
                            Text(if (selectedFont == null) "Font: Default" else "Font: ${selectedFont?.name}", color = Color.LightGray, fontSize = 12.sp)
                            if (typeface != null) Text("Imported font loaded ✓", color = Color(0xFF8DE6B1), fontSize = 12.sp)
                        }
                    }
                }
                item { Text("IMPORTED FONTS", color = Accent, fontWeight = FontWeight.Bold, letterSpacing = 1.sp) }
                if (importedFonts.isEmpty()) {
                    item { Text("No custom fonts yet. Import a TTF or OTF file you are licensed to use.", color = Color.LightGray, fontSize = 13.sp) }
                } else {
                    items(importedFonts) { font ->
                        Card(colors = CardDefaults.cardColors(containerColor = Panel), onClick = { selectedFont = font }) {
                            Row(Modifier.fillMaxWidth().padding(14.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text(font.name, color = Color.White)
                                Text(if (selectedFont == font) "Selected" else "Use font", color = Accent)
                            }
                        }
                    }
                }
                item {
                    Text("Starter build • More editing tools are planned", color = Color.Gray, fontSize = 11.sp)
                }
            }
        }
    }
}
