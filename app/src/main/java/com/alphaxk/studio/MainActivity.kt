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
import android.os.Handler
import android.os.Looper
import android.provider.MediaStore
import android.widget.VideoView
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.snapshots.SnapshotStateList
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.nio.charset.StandardCharsets

private val Backdrop = Color(0xFF090A12)
private val Panel = Color(0xFF171827)
private val Accent = Color(0xFFB56CFF)
private val Accent2 = Color(0xFFFF4FA3)

private data class FontChoice(val title: String, val family: FontFamily, val nativeName: String, val bold: Boolean = false)
private val fontChoices = listOf(
    FontChoice("عربي واضح", FontFamily.SansSerif, "sans-serif"),
    FontChoice("عريض", FontFamily.SansSerif, "sans-serif", true),
    FontChoice("نسخ", FontFamily.Serif, "serif"),
    FontChoice("كلاسيك", FontFamily.Serif, "serif", true),
    FontChoice("هندسي", FontFamily.SansSerif, "sans-serif-medium"),
    FontChoice("ناعم", FontFamily.SansSerif, "sans-serif-light"),
    FontChoice("مكثف", FontFamily.SansSerif, "sans-serif-condensed"),
    FontChoice("أحادي", FontFamily.Monospace, "monospace"),
    FontChoice("Alexandria", FontFamily(Font(R.font.alexandria)), "fonts/alexandria.ttf"),
    FontChoice("Beiruti", FontFamily(Font(R.font.beiruti)), "fonts/beiruti.ttf"),
    FontChoice("Kufam", FontFamily(Font(R.font.kufam)), "fonts/kufam.ttf")
)
private val swatches = listOf(Color.White, Color(0xFFFFD166), Color(0xFFFF4F87), Color(0xFF8B75FF), Color(0xFF51D6FF), Color(0xFF5DE0A5), Color.Black)
private val effects = listOf("None", "Glow", "Neon", "3D", "Shadow", "Outline")

private data class EditLayer(
    val id: Long,
    val name: String,
    val text: String = "اكتب النص هنا",
    val size: Float = 34f,
    val color: Int = android.graphics.Color.WHITE,
    val fontName: String = "sans-serif",
    val bold: Boolean = false,
    val effect: String = "None",
    val x: Float = 0f,
    val y: Float = 0f,
    val visible: Boolean = true
)
private data class EditProject(val version: Int = 1, val imagePath: String, val layers: List<EditLayer>, val brightness: Float = 1f)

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
    var imagePath by remember { mutableStateOf<String?>(null) }
    var videoUri by remember { mutableStateOf<Uri?>(null) }
    val layers = remember { mutableStateListOf<EditLayer>() }
    var selectedId by remember { mutableStateOf<Long?>(null) }
    var brightness by remember { mutableFloatStateOf(1f) }
    var status by remember { mutableStateOf("جاهز للتصميم") }
    var activeTab by remember { mutableStateOf("نص") }
    var showFonts by remember { mutableStateOf(false) }
    var showProjects by remember { mutableStateOf(false) }
    var projectFiles by remember { mutableStateOf(emptyList<File>()) }
    val selected = layers.firstOrNull { it.id == selectedId }
    val density = androidx.compose.ui.platform.LocalDensity.current.density
    val imagePicker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri != null) runCatching {
            val dir = File(context.filesDir, "EDIT/assets").apply { mkdirs() }
            val target = File(dir, "image_${System.currentTimeMillis()}.source")
            context.contentResolver.openInputStream(uri)?.use { input -> target.outputStream().use { input.copyTo(it) } }
                ?: error("تعذر قراءة الصورة")
            imagePath = target.absolutePath
            videoUri = null
            status = "تم فتح الصورة"
        }.onFailure { status = "تعذر فتح الصورة: ${it.message}" }
    }
    val videoPicker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri != null) { videoUri = uri; imagePath = null; status = "تم فتح الفيديو للمعاينة" }
    }

    fun updateLayer(transform: (EditLayer) -> EditLayer) {
        val index = layers.indexOfFirst { it.id == selectedId }
        if (index >= 0) layers[index] = transform(layers[index])
    }
    fun saveProject() {
        val path = imagePath ?: run { status = "افتح صورة أولاً"; return }
        runCatching {
            val dir = File(context.filesDir, "EDIT/projects").apply { mkdirs() }
            val file = File(dir, "Project_${SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date())}.editproject")
            val root = JSONObject().put("version", 1).put("imagePath", path).put("brightness", brightness)
            val savedLayers = JSONArray()
            layers.forEach { layer ->
                savedLayers.put(JSONObject()
                    .put("id", layer.id).put("name", layer.name).put("text", layer.text)
                    .put("size", layer.size).put("color", layer.color).put("fontName", layer.fontName)
                    .put("bold", layer.bold).put("effect", layer.effect).put("x", layer.x)
                    .put("y", layer.y).put("visible", layer.visible))
            }
            root.put("layers", savedLayers)
            file.writeText(root.toString(2))
            status = "تم حفظ المشروع"
        }.onFailure { status = "فشل حفظ المشروع: ${it.message}" }
    }
    fun loadProject(file: File) {
        runCatching {
            val project = JSONObject(file.readText())
            val savedImage = project.getString("imagePath")
            require(File(savedImage).exists()) { "ملف الصورة الأصلي غير موجود" }
            imagePath = savedImage
            layers.clear()
            val savedLayers = project.optJSONArray("layers") ?: JSONArray()
            for (i in 0 until savedLayers.length()) {
                val item = savedLayers.getJSONObject(i)
                layers.add(EditLayer(
                    id = item.optLong("id", System.nanoTime()),
                    name = item.optString("name", "Text"),
                    text = item.optString("text", ""),
                    size = item.optDouble("size", 34.0).toFloat(),
                    color = item.optInt("color", android.graphics.Color.WHITE),
                    fontName = item.optString("fontName", "sans-serif"),
                    bold = item.optBoolean("bold", false),
                    effect = item.optString("effect", "None"),
                    x = item.optDouble("x", 0.0).toFloat(),
                    y = item.optDouble("y", 0.0).toFloat(),
                    visible = item.optBoolean("visible", true)
                ))
            }
            selectedId = layers.firstOrNull()?.id
            brightness = project.optDouble("brightness", 1.0).toFloat()
            videoUri = null
            status = "تم فتح المشروع"
        }.onFailure { status = "تعذر فتح المشروع: ${it.message}" }
    }
    fun export() {
        val path = imagePath ?: run { status = "افتح صورة أولاً للتصدير"; return }
        val result = exportImage(context, File(path), layers.toList(), brightness)
        status = result
    }

    MaterialTheme(colorScheme = darkColorScheme(background = Backdrop, surface = Panel, primary = Accent, secondary = Accent2)) {
        Scaffold(
            containerColor = Backdrop,
            topBar = {
                TopAppBar(
                    title = { Column { Text("EDIT", fontWeight = FontWeight.Black, letterSpacing = 3.sp); Text("PHOTO & MOTION STUDIO", fontSize = 9.sp, color = Accent, letterSpacing = 2.sp) } },
                    actions = {
                        TextButton(onClick = ::saveProject) { Text("حفظ مشروع", color = Accent) }
                        TextButton(onClick = ::export) { Text("تصدير", color = Accent2, fontWeight = FontWeight.Bold) }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(containerColor = Backdrop, titleContentColor = Color.White)
                )
            },
            bottomBar = {
                NavigationBar(containerColor = Panel, contentColor = Color.White) {
                    listOf("نص", "طبقات", "خطوط", "تأثيرات", "حركة").forEach { tab ->
                        NavigationBarItem(
                            selected = activeTab == tab,
                            onClick = { activeTab = tab; if (tab == "خطوط") showFonts = true },
                            icon = { Text(when(tab) { "نص" -> "T"; "طبقات" -> "▱"; "خطوط" -> "Aa"; "تأثيرات" -> "✦"; else -> "▶" }, fontWeight = FontWeight.Bold) },
                            label = { Text(tab, fontSize = 9.sp) },
                            colors = NavigationBarItemDefaults.colors(selectedIconColor = Accent, selectedTextColor = Accent, indicatorColor = Color(0xFF332244))
                        )
                    }
                }
            }
        ) { padding ->
            Column(Modifier.fillMaxSize().padding(padding).padding(horizontal = 12.dp), verticalArrangement = Arrangement.spacedBy(9.dp)) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(onClick = { imagePicker.launch("image/*") }, modifier = Modifier.weight(1f), shape = RoundedCornerShape(13.dp)) { Text("＋ صورة") }
                    OutlinedButton(onClick = { videoPicker.launch("video/*") }, modifier = Modifier.weight(1f), shape = RoundedCornerShape(13.dp)) { Text("▶ فيديو / Live") }
                    OutlinedButton(onClick = {
                        projectFiles = File(context.filesDir, "EDIT/projects").listFiles()?.filter { it.extension == "editproject" }?.sortedByDescending { it.lastModified() } ?: emptyList()
                        showProjects = true
                    }, shape = RoundedCornerShape(13.dp)) { Text("مشاريعي") }
                }
                Box(Modifier.fillMaxWidth().weight(1f).clip(RoundedCornerShape(20.dp)).background(Color(0xFF111321)).pointerInput(selectedId, imagePath) { detectDragGestures { change, drag -> change.consume(); updateLayer { it.copy(x = (it.x + drag.x / density).coerceIn(-500f, 500f), y = (it.y + drag.y / density).coerceIn(-500f, 500f)) } } }, contentAlignment = Alignment.Center) {
                    val currentVideo = videoUri
                    val path = imagePath
                    when {
                        currentVideo != null -> AndroidView(
                            modifier = Modifier.fillMaxSize(),
                            factory = { ctx -> VideoView(ctx).apply { setVideoURI(currentVideo); setOnPreparedListener { it.isLooping = true; start() } } },
                            update = { view -> if (view.tag != currentVideo) { view.tag = currentVideo; view.setVideoURI(currentVideo); view.setOnPreparedListener { it.isLooping = true; view.start() } } }
                        )
                        path != null -> {
                            val bitmap = remember(path) { runCatching { BitmapFactory.decodeFile(path) }.getOrNull() }
                            if (bitmap != null) {
                                Image(bitmap.asImageBitmap(), null, Modifier.fillMaxSize(), contentScale = ContentScale.Fit)
                                layers.filter { it.visible }.forEach { layer ->
                                    val font = fontChoices.firstOrNull { it.nativeName == layer.fontName }?.family ?: FontFamily.SansSerif
                                    Text(
                                        layer.text,
                                        modifier = Modifier.align(Alignment.Center).offset(x = layer.x.dp, y = layer.y.dp).padding(8.dp),
                                        color = Color(layer.color),
                                        fontSize = layer.size.sp,
                                        fontFamily = font,
                                        fontWeight = if (layer.bold) FontWeight.Bold else FontWeight.Normal,
                                        textAlign = TextAlign.Center,
                                        style = TextStyle(shadow = when(layer.effect) {
                                            "Glow", "Neon" -> Shadow(Color(layer.color).copy(alpha = .85f), Offset(0f, 0f), 18f)
                                            "3D" -> Shadow(Color.Black, Offset(5f, 5f), 0f)
                                            "Shadow" -> Shadow(Color.Black.copy(alpha = .9f), Offset(3f, 4f), 8f)
                                            "Outline" -> Shadow(Color.Black, Offset(1f, 1f), 2f)
                                            else -> null
                                        })
                                    )
                                }
                            } else EmptyCanvas()
                        }
                        else -> EmptyCanvas()
                    }
                    Surface(Modifier.align(Alignment.TopStart).padding(9.dp), color = Color(0xAA111321), shape = RoundedCornerShape(8.dp)) {
                        Text(if (currentVideo != null) "● LIVE PREVIEW" else "EDIT CANVAS", Modifier.padding(horizontal = 9.dp, vertical = 5.dp), color = Accent, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                    }
                }

                when (activeTab) {
                    "نص" -> {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("الطبقات", color = Accent, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                            TextButton(onClick = {
                                val id = System.nanoTime()
                                layers.add(EditLayer(id, "نص ${layers.size + 1}")); selectedId = id
                            }) { Text("＋ إضافة نص") }
                            TextButton(onClick = { selectedId?.let { id -> layers.removeAll { it.id == id }; selectedId = layers.firstOrNull()?.id } }) { Text("حذف المحدد", color = Accent2) }
                        }
                        if (selected != null) {
                            OutlinedTextField(selected.text, { value -> updateLayer { it.copy(text = value) } }, modifier = Modifier.fillMaxWidth(), label = { Text("النص") }, maxLines = 2, shape = RoundedCornerShape(12.dp))
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text("الحجم", color = Color.LightGray, fontSize = 11.sp)
                                Slider(selected.size, { v -> updateLayer { it.copy(size = v) } }, valueRange = 14f..82f, modifier = Modifier.weight(1f))
                                Text(selected.size.toInt().toString(), color = Accent, fontSize = 11.sp)
                            }
                            Text("الموضع الأفقي", color = Color.LightGray, fontSize = 11.sp)
                            Slider(selected.x, { v -> updateLayer { it.copy(x = v) } }, valueRange = -500f..500f)
                            Text("الموضع الرأسي", color = Color.LightGray, fontSize = 11.sp)
                            Slider(selected.y, { v -> updateLayer { it.copy(y = v) } }, valueRange = -500f..500f)
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                OutlinedButton(onClick = { updateLayer { it.copy(x = 0f, y = 0f) } }) { Text("توسيط النص") }
                                OutlinedButton(onClick = {
                                    val target = if (selected.text.any { it.code in 0x0600..0x06FF }) "en" else "ar"
                                    status = "جارٍ ترجمة النص..."
                                    Thread {
                                        val result = translateText(selected.text, target)
                                        Handler(Looper.getMainLooper()).post {
                                            if (result != null) { updateLayer { it.copy(text = result) }; status = "تمت الترجمة تلقائياً" }
                                            else status = "تعذرت الترجمة — تحقق من الإنترنت"
                                        }
                                    }.start()
                                }) { Text("ترجمة تلقائية") }
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                                swatches.forEach { c -> Surface(onClick = { updateLayer { it.copy(color = c.toArgb()) } }, modifier = Modifier.size(25.dp), shape = RoundedCornerShape(50), color = c, border = BorderStroke(if (selected.color == c.toArgb()) 3.dp else 1.dp, if (selected.color == c.toArgb()) Accent else Color.Gray)) {} }
                                Spacer(Modifier.weight(1f))
                                FilterChip(selected.bold, { updateLayer { it.copy(bold = !it.bold) } }, label = { Text("عريض") })
                            }
                        } else Text("أضف طبقة نص للبدء", color = Color.Gray, fontSize = 12.sp)
                    }
                    "طبقات" -> {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text("إدارة الطبقات", color = Accent, fontWeight = FontWeight.Bold)
                            Spacer(Modifier.weight(1f))
                            TextButton(onClick = { val id = System.nanoTime(); layers.add(EditLayer(id, "نص ${layers.size + 1}")); selectedId = id }) { Text("＋ طبقة") }
                        }
                        LazyColumn(Modifier.heightIn(max = 210.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                            items(layers, key = { it.id }) { layer ->
                                Surface(color = if (selectedId == layer.id) Color(0xFF302142) else Panel, shape = RoundedCornerShape(10.dp), onClick = { selectedId = layer.id }) {
                                    Row(Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 3.dp), verticalAlignment = Alignment.CenterVertically) {
                                        Checkbox(layer.visible, { checked -> val i = layers.indexOfFirst { it.id == layer.id }; if (i >= 0) layers[i] = layer.copy(visible = checked) })
                                        Column(Modifier.weight(1f)) { Text(layer.name, fontSize = 11.sp); Text(layer.text.take(25), color = Color.Gray, fontSize = 10.sp) }
                                        TextButton(onClick = {
                                            val index = layers.indexOfFirst { it.id == layer.id }
                                            if (index > 0) { val item = layers.removeAt(index); layers.add(index - 1, item) }
                                        }) { Text("↑", color = Accent) }
                                        TextButton(onClick = {
                                            val index = layers.indexOfFirst { it.id == layer.id }
                                            if (index in 0 until layers.lastIndex) { val item = layers.removeAt(index); layers.add(index + 1, item) }
                                        }) { Text("↓", color = Accent) }
                                        TextButton(onClick = {
                                            val copy = layer.copy(id = System.nanoTime(), name = "${layer.name} copy")
                                            val index = layers.indexOfFirst { it.id == layer.id }
                                            layers.add((index + 1).coerceAtLeast(0), copy); selectedId = copy.id
                                        }) { Text("⧉", color = Accent) }
                                        TextButton(onClick = { layers.removeAll { it.id == layer.id }; if (selectedId == layer.id) selectedId = layers.firstOrNull()?.id }) { Text("×", color = Accent2) }
                                    }
                                }
                            }
                        }
                    }
                    "تأثيرات" -> {
                        Text("تأثيرات النص", color = Accent, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                        Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                            effects.forEach { effect -> FilterChip(selected?.effect == effect, { updateLayer { it.copy(effect = effect) } }, label = { Text(effect, fontSize = 10.sp) }) }
                        }
                        Text("Brightness", color = Color.LightGray, fontSize = 11.sp)
                        Slider(brightness, { brightness = it }, valueRange = .5f..1.5f)
                    }
                    "حركة" -> Text("افتح فيديو أو ملف الحركة المصاحب للصورة لمعاينته بشكل متكرر. تصدير الفيديو ودمج Live Photo تلقائياً غير متاحين في هذه النسخة.", color = Color.LightGray, fontSize = 11.sp)
                    else -> {
                        Text("مكتبة الخطوط", color = Accent, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                        TextButton(onClick = { showFonts = true }) { Text("اختيار خط") }
                    }
                }
                Text(status, color = Color.Gray, fontSize = 10.sp, modifier = Modifier.padding(bottom = 3.dp))
            }
        }
    }

    if (showFonts) AlertDialog(
        onDismissRequest = { showFonts = false }, containerColor = Panel,
        title = { Text("مكتبة الخطوط", color = Color.White) },
        text = {
            Column(Modifier.heightIn(max = 380.dp).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                fontChoices.forEach { font ->
                    Surface(color = if (selected?.fontName == font.nativeName) Color(0xFF302142) else Color(0xFF202235), shape = RoundedCornerShape(10.dp), onClick = {
                        updateLayer { it.copy(fontName = font.nativeName, bold = it.bold || font.bold) }; showFonts = false
                    }) {
                        Column(Modifier.fillMaxWidth().padding(10.dp)) {
                            Text(font.title, color = Accent, fontSize = 10.sp)
                            Text("أبدع بدون حدود • EDIT Studio", color = Color.White, fontFamily = font.family, fontSize = 19.sp, fontWeight = if (font.bold) FontWeight.Bold else FontWeight.Normal)
                        }
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = { showFonts = false }) { Text("تم") } }
    )
    if (showProjects) AlertDialog(
        onDismissRequest = { showProjects = false }, containerColor = Panel,
        title = { Text("مشاريعي المحفوظة", color = Color.White) },
        text = {
            if (projectFiles.isEmpty()) Text("لا توجد مشاريع محفوظة بعد", color = Color.LightGray)
            else LazyColumn(Modifier.heightIn(max = 350.dp)) {
                items(projectFiles, key = { it.absolutePath }) { file ->
                    TextButton(onClick = { loadProject(file); showProjects = false }, modifier = Modifier.fillMaxWidth()) { Text(file.name, color = Color.White) }
                }
            }
        },
        confirmButton = { TextButton(onClick = { showProjects = false }) { Text("إغلاق") } }
    )
}


private fun translateText(value: String, target: String): String? = runCatching {
    val query = URLEncoder.encode(value, StandardCharsets.UTF_8.name())
    val url = URL("https://translate.googleapis.com/translate_a/single?client=gtx&sl=auto&tl=" + target + "&dt=t&q=" + query)
    val connection = url.openConnection() as HttpURLConnection
    connection.connectTimeout = 8000
    connection.readTimeout = 12000
    connection.setRequestProperty("User-Agent", "EDIT-Android/1.0")
    try {
        val response = connection.inputStream.bufferedReader().use { it.readText() }
        val segments = JSONArray(response).getJSONArray(0)
        buildString {
            for (i in 0 until segments.length()) {
                val segment = segments.optJSONArray(i)
                if (segment != null && !segment.isNull(0)) append(segment.optString(0))
            }
        }.takeIf { it.isNotBlank() }
    } finally { connection.disconnect() }
}.getOrNull()

@Composable
private fun EmptyCanvas() {
    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text("✦", color = Accent, fontSize = 42.sp)
        Text("ابدأ تصميمك", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 20.sp)
        Text("اختار صورة أو فيديو من جهازك", color = Color.LightGray, fontSize = 12.sp)
    }
}

private fun exportImage(context: android.content.Context, sourceFile: File, layers: List<EditLayer>, brightness: Float): String {
    return try {
        val bitmap = BitmapFactory.decodeFile(sourceFile.absolutePath) ?: return "تعذر قراءة الصورة"
        val output = bitmap.copy(Bitmap.Config.ARGB_8888, true)
        val canvas = NativeCanvas(output)
        val scale = (output.width / 420f).coerceAtLeast(1f)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply { textAlign = Paint.Align.CENTER }
        val visible = layers.filter { it.visible && it.text.isNotBlank() }
        visible.forEach { layer ->
            paint.color = layer.color
            paint.textSize = layer.size * scale
            paint.typeface = runCatching {
                if (layer.fontName.startsWith("fonts/")) Typeface.createFromAsset(context.assets, layer.fontName)
                else Typeface.create(layer.fontName, if (layer.bold) Typeface.BOLD else Typeface.NORMAL)
            }.getOrElse { Typeface.create("sans-serif", if (layer.bold) Typeface.BOLD else Typeface.NORMAL) }
            paint.clearShadowLayer()
            when (layer.effect) {
                "Glow", "Neon" -> paint.setShadowLayer(18f * scale, 0f, 0f, layer.color)
                "Shadow" -> paint.setShadowLayer(8f * scale, 3f * scale, 4f * scale, android.graphics.Color.BLACK)
                "3D" -> paint.setShadowLayer(0f, 5f * scale, 5f * scale, android.graphics.Color.DKGRAY)
                "Outline" -> paint.style = Paint.Style.STROKE
            }
            val lines = layer.text.split("\n")
            val lineHeight = paint.textSize * 1.25f
            val cx = output.width / 2f
            val cy = output.height / 2f
            val startY = cy - (lines.size - 1) * lineHeight / 2f
            lines.forEachIndexed { index, line ->
                val y = startY + index * lineHeight
                if (layer.effect == "Outline") {
                    paint.strokeWidth = 2.5f * scale
                    paint.color = android.graphics.Color.BLACK
                    canvas.drawText(line, cx + layer.x * output.width, y + layer.y * output.height, paint)
                    paint.style = Paint.Style.FILL
                    paint.color = layer.color
                }
                canvas.drawText(line, cx + layer.x * output.width, y + layer.y * output.height, paint)
                paint.style = Paint.Style.FILL
            }
        }
        if (brightness != 1f) {
            val factor = brightness.coerceIn(.5f, 1.5f)
            val colorMatrix = android.graphics.ColorMatrix().apply { setScale(factor, factor, factor, 1f) }
            val filter = android.graphics.ColorMatrixColorFilter(colorMatrix)
            val adjusted = Bitmap.createBitmap(output.width, output.height, Bitmap.Config.ARGB_8888)
            NativeCanvas(adjusted).drawBitmap(output, 0f, 0f, Paint().apply { colorFilter = filter })
            output.recycle()
            val values = ContentValues().apply {
                put(MediaStore.Images.Media.DISPLAY_NAME, "EDIT_${SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date())}.png")
                put(MediaStore.Images.Media.MIME_TYPE, "image/png")
                if (Build.VERSION.SDK_INT >= 29) put(MediaStore.Images.Media.RELATIVE_PATH, "Pictures/EDIT")
            }
            val target = context.contentResolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values) ?: return "تعذر إنشاء ملف الحفظ"
            context.contentResolver.openOutputStream(target)?.use { adjusted.compress(Bitmap.CompressFormat.PNG, 100, it) }
            adjusted.recycle()
        } else {
            val values = ContentValues().apply {
                put(MediaStore.Images.Media.DISPLAY_NAME, "EDIT_${SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date())}.png")
                put(MediaStore.Images.Media.MIME_TYPE, "image/png")
                if (Build.VERSION.SDK_INT >= 29) put(MediaStore.Images.Media.RELATIVE_PATH, "Pictures/EDIT")
            }
            val target = context.contentResolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values) ?: return "تعذر إنشاء ملف الحفظ"
            context.contentResolver.openOutputStream(target)?.use { output.compress(Bitmap.CompressFormat.PNG, 100, it) }
        }
        bitmap.recycle()
        output.recycle()
        "تم تصدير التصميم إلى Pictures/EDIT"
    } catch (error: Exception) {
        "فشل التصدير: ${error.message ?: "خطأ غير معروف"}"
    }
}
