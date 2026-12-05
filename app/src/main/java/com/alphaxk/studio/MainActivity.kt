package com.alphaxk.studio

import android.content.ContentValues
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas as NativeCanvas
import android.graphics.Paint
import android.graphics.Typeface
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.MediaStore
import android.widget.VideoView
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.text.TextStyle
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private val Backdrop = Color(0xFF090A12)
private val Panel = Color(0xFF171827)
private val Accent = Color(0xFFB56CFF)
private val Accent2 = Color(0xFFFF4FA3)

private data class FontChoice(val title: String, val family: FontFamily, val nativeName: String, val bold: Boolean = false)
private val builtInFonts = listOf(
    FontChoice("عربي واضح", FontFamily.SansSerif, "sans-serif"),
    FontChoice("عريض", FontFamily.SansSerif, "sans-serif", true),
    FontChoice("نسخ", FontFamily.Serif, "serif"),
    FontChoice("كلاسيك", FontFamily.Serif, "serif", true),
    FontChoice("هندسي", FontFamily.SansSerif, "sans-serif-medium"),
    FontChoice("ناعم", FontFamily.SansSerif, "sans-serif-light"),
    FontChoice("مكثف", FontFamily.SansSerif, "sans-serif-condensed"),
    FontChoice("أحادي", FontFamily.Monospace, "monospace"),
    FontChoice("يدوي", FontFamily.Cursive, "cursive"),
    FontChoice("Alexandria", FontFamily(Font(R.font.alexandria)), "fonts/alexandria.ttf"),
    FontChoice("Beiruti", FontFamily(Font(R.font.beiruti)), "fonts/beiruti.ttf"),
    FontChoice("Kufam", FontFamily(Font(R.font.kufam)), "fonts/kufam.ttf")
)
private val swatches = listOf(Color.White, Color(0xFFFFD166), Color(0xFFFF4F87), Color(0xFF8B75FF), Color(0xFF51D6FF), Color(0xFF5DE0A5), Color.Black)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.statusBarColor = android.graphics.Color.rgb(9, 10, 18)
        window.navigationBarColor = android.graphics.Color.rgb(9, 10, 18)
        setContent { EditApp() }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun EditApp() {
    val context = LocalContext.current
    var imageUri by remember { mutableStateOf<Uri?>(null) }
    var videoUri by remember { mutableStateOf<Uri?>(null) }
    var overlay by remember { mutableStateOf("اكتب حاجتك هنا") }
    var selectedFont by remember { mutableStateOf(builtInFonts[0]) }
    var textColor by remember { mutableStateOf(Color.White) }
    var textSize by remember { mutableFloatStateOf(34f) }
    var bold by remember { mutableStateOf(false) }
    var shadow by remember { mutableStateOf(true) }
    var activeTab by remember { mutableStateOf("نص") }
    var status by remember { mutableStateOf("جاهز للتصميم") }
    var showFonts by remember { mutableStateOf(false) }

    val imagePicker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri != null) { imageUri = uri; videoUri = null; status = "تم فتح الصورة" }
    }
    val videoPicker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri != null) { videoUri = uri; imageUri = null; status = "تم فتح الفيديو / الحركة" }
    }

    MaterialTheme(colorScheme = darkColorScheme(
        background = Backdrop, surface = Panel, primary = Accent,
        secondary = Accent2, onBackground = Color.White, onSurface = Color.White
    )) {
        Scaffold(
            containerColor = Backdrop,
            topBar = {
                TopAppBar(
                    title = {
                        Column {
                            Text("EDIT", fontWeight = FontWeight.Black, letterSpacing = 3.sp)
                            Text("PHOTO & MOTION STUDIO", fontSize = 9.sp, color = Accent, letterSpacing = 2.sp)
                        }
                    },
                    actions = {
                        TextButton(onClick = {
                            val uri = imageUri
                            if (uri == null) status = "افتح صورة أولاً لحفظ التصميم"
                            else {
                                val result = exportImage(context, uri, overlay, textColor, textSize, selectedFont.nativeName, bold || selectedFont.bold, shadow)
                                status = result
                            }
                        }) { Text("حفظ الصورة", color = Accent, fontWeight = FontWeight.Bold) }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(containerColor = Backdrop, titleContentColor = Color.White)
                )
            },
            bottomBar = {
                NavigationBar(containerColor = Panel, contentColor = Color.White) {
                    listOf("نص", "خطوط", "تأثيرات", "حركة").forEach { tab ->
                        NavigationBarItem(
                            selected = activeTab == tab,
                            onClick = { activeTab = tab; if (tab == "خطوط") showFonts = true },
                            icon = { Text(when(tab) { "نص" -> "T"; "خطوط" -> "Aa"; "تأثيرات" -> "✦"; else -> "▶" }, fontWeight = FontWeight.Bold) },
                            label = { Text(tab, fontSize = 10.sp) },
                            colors = NavigationBarItemDefaults.colors(selectedIconColor = Accent, selectedTextColor = Accent, indicatorColor = Color(0xFF332244))
                        )
                    }
                }
            }
        ) { padding ->
            Column(
                Modifier.fillMaxSize().padding(padding).padding(horizontal = 14.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(onClick = { imagePicker.launch("image/*") }, modifier = Modifier.weight(1f), shape = RoundedCornerShape(14.dp)) { Text("＋ صورة") }
                    OutlinedButton(onClick = { videoPicker.launch("video/*") }, modifier = Modifier.weight(1f), shape = RoundedCornerShape(14.dp)) { Text("▶ Live / فيديو") }
                }

                Box(
                    Modifier.fillMaxWidth().weight(1f).clip(RoundedCornerShape(22.dp)).background(Color(0xFF111321)),
                    contentAlignment = Alignment.Center
                ) {
                    val currentImage = imageUri
                    val currentVideo = videoUri
                    when {
                        currentVideo != null -> {
                            AndroidView(
                                modifier = Modifier.fillMaxSize(),
                                factory = { ctx -> VideoView(ctx).apply {
                                    setVideoURI(currentVideo)
                                    setOnPreparedListener { player -> player.isLooping = true; start() }
                                } },
                                update = { view -> if (view.tag != currentVideo) { view.tag = currentVideo; view.setVideoURI(currentVideo); view.setOnPreparedListener { it.isLooping = true; view.start() } } }
                            )
                        }
                        currentImage != null -> {
                            val bitmap = remember(currentImage) {
                                runCatching { context.contentResolver.openInputStream(currentImage)?.use { BitmapFactory.decodeStream(it) } }.getOrNull()
                            }
                            if (bitmap != null) Image(bitmap.asImageBitmap(), null, Modifier.fillMaxSize(), contentScale = ContentScale.Fit)
                            else EmptyCanvas()
                        }
                        else -> EmptyCanvas()
                    }
                    if (overlay.isNotBlank()) {
                        Text(
                            overlay,
                            modifier = Modifier.align(Alignment.Center).padding(20.dp),
                            color = textColor,
                            fontSize = textSize.sp,
                            fontFamily = selectedFont.family,
                            fontWeight = if (bold || selectedFont.bold) FontWeight.Bold else FontWeight.Normal,
                            textAlign = TextAlign.Center,
                            style = TextStyle(shadow = if (shadow) androidx.compose.ui.graphics.Shadow(Color.Black.copy(alpha = .8f), androidx.compose.ui.geometry.Offset(2f, 3f), 8f) else null)
                        )
                    }
                    Surface(Modifier.align(Alignment.TopStart).padding(10.dp), color = Color(0xAA111321), shape = RoundedCornerShape(8.dp)) {
                        Text(if (currentVideo != null) "● LIVE PREVIEW" else "EDIT CANVAS", Modifier.padding(horizontal = 10.dp, vertical = 6.dp), color = Accent, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                    }
                }

                when (activeTab) {
                    "نص" -> {
                        OutlinedTextField(
                            value = overlay, onValueChange = { overlay = it },
                            modifier = Modifier.fillMaxWidth(), label = { Text("النص اللي هيظهر على التصميم") },
                            minLines = 1, maxLines = 3, shape = RoundedCornerShape(14.dp)
                        )
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text("حجم النص", color = Color.LightGray, fontSize = 12.sp)
                            Slider(value = textSize, onValueChange = { textSize = it }, valueRange = 14f..76f, modifier = Modifier.weight(1f))
                            Text(textSize.toInt().toString(), color = Accent, fontSize = 12.sp)
                        }
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            swatches.forEach { c ->
                                Surface(
                                    modifier = Modifier.size(28.dp),
                                    shape = RoundedCornerShape(50),
                                    color = c,
                                    border = androidx.compose.foundation.BorderStroke(if (textColor == c) 3.dp else 1.dp, if (textColor == c) Accent else Color.Gray),
                                    onClick = { textColor = c }
                                ) {}
                            }
                            Spacer(Modifier.weight(1f))
                            FilterChip(selected = bold, onClick = { bold = !bold }, label = { Text("عريض") })
                            FilterChip(selected = shadow, onClick = { shadow = !shadow }, label = { Text("ظل") })
                        }
                    }
                    "تأثيرات" -> {
                        Text("تأثيرات النص", color = Accent, fontWeight = FontWeight.Bold)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            FilterChip(selected = shadow, onClick = { shadow = !shadow }, label = { Text("Shadow") })
                            FilterChip(selected = bold, onClick = { bold = !bold }, label = { Text("Bold") })
                            FilterChip(selected = false, onClick = { textColor = Accent2 }, label = { Text("Neon Pink") })
                            FilterChip(selected = false, onClick = { textColor = Color(0xFF7B8CFF) }, label = { Text("Glow Blue") })
                        }
                    }
                    "حركة" -> {
                        Text("معاينة الصور المتحركة", color = Accent, fontWeight = FontWeight.Bold)
                        Text("افتح فيديو أو ملف الحركة المصاحب للصورة (MOV / MP4) لمعاينته بشكل متكرر. ملفات Live Photo من iPhone قد تحتاج اختيار ملف الفيديو المصاحب يدويًا.", color = Color.LightGray, fontSize = 12.sp)
                    }
                    else -> {
                        Text("الخطوط الجاهزة", color = Accent)
                    }
                }
                Text(status, color = Color.Gray, fontSize = 10.sp, modifier = Modifier.padding(bottom = 4.dp))
            }
        }
    }

    if (showFonts) {
        AlertDialog(
            onDismissRequest = { showFonts = false },
            containerColor = Panel,
            title = { Text("مكتبة الخطوط الجاهزة", color = Color.White) },
            text = {
                Column(Modifier.heightIn(max = 420.dp).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    builtInFonts.forEach { font ->
                        Surface(
                            color = if (selectedFont == font) Color(0xFF302142) else Color(0xFF202235),
                            shape = RoundedCornerShape(12.dp),
                            onClick = { selectedFont = font; showFonts = false; activeTab = "نص" }
                        ) {
                            Column(Modifier.fillMaxWidth().padding(12.dp)) {
                                Text(font.title, color = Accent, fontSize = 11.sp)
                                Text("معاينة الخط العربي English 123", color = Color.White, fontFamily = font.family, fontWeight = if (font.bold) FontWeight.Bold else FontWeight.Normal, fontSize = 20.sp)
                            }
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { showFonts = false }) { Text("تم") } }
        )
    }
}

@Composable
private fun EmptyCanvas() {
    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text("✦", color = Accent, fontSize = 42.sp)
        Text("ابدأ تصميمك", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 20.sp)
        Text("اختار صورة أو فيديو من جهازك", color = Color.LightGray, fontSize = 12.sp)
    }
}

private fun exportImage(
    context: android.content.Context,
    source: Uri,
    text: String,
    textColor: Color,
    sizeSp: Float,
    fontName: String,
    bold: Boolean,
    shadow: Boolean
): String {
    return try {
        val bitmap = context.contentResolver.openInputStream(source)?.use { BitmapFactory.decodeStream(it) }
            ?: return "تعذر قراءة الصورة"
        val output = bitmap.copy(android.graphics.Bitmap.Config.ARGB_8888, true)
        val canvas = NativeCanvas(output)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            this.color = textColor.toArgb()
            textSize = sizeSp * (output.width / 420f).coerceAtLeast(1f)
            typeface = runCatching {
                if (fontName.startsWith("fonts/")) Typeface.createFromAsset(context.assets, fontName)
                else Typeface.create(fontName, if (bold) Typeface.BOLD else Typeface.NORMAL)
            }.getOrElse { Typeface.create("sans-serif", if (bold) Typeface.BOLD else Typeface.NORMAL) }
            textAlign = Paint.Align.CENTER
            if (shadow) setShadowLayer(8f, 2f, 3f, android.graphics.Color.BLACK)
        }
        val lines = text.split("\n")
        val lineHeight = paint.textSize * 1.25f
        val startY = output.height / 2f - (lines.size - 1) * lineHeight / 2f
        lines.forEachIndexed { index, line ->
            canvas.drawText(line, output.width / 2f, startY + index * lineHeight, paint)
        }
        val values = ContentValues().apply {
            put(MediaStore.Images.Media.DISPLAY_NAME, "EDIT_${SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date())}.png")
            put(MediaStore.Images.Media.MIME_TYPE, "image/png")
            if (Build.VERSION.SDK_INT >= 29) put(MediaStore.Images.Media.RELATIVE_PATH, "Pictures/EDIT")
        }
        val target = context.contentResolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values)
            ?: return "تعذر إنشاء ملف الحفظ"
        context.contentResolver.openOutputStream(target)?.use { output.compress(android.graphics.Bitmap.CompressFormat.PNG, 100, it) }
        "تم حفظ التصميم في Pictures/EDIT"
    } catch (error: Exception) {
        "فشل الحفظ: ${error.message ?: "خطأ غير معروف"}"
    }
}
