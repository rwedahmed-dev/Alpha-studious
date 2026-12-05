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
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.FileDownload
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.Image as ImageIcon
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.Movie
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.TextFields
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.io.ByteArrayOutputStream
import java.util.Date
import java.util.Locale
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream
import kotlin.math.roundToInt
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

private val Ink = Color(0xFF090A12)
private val Panel = Color(0xFF171827)
private val Panel2 = Color(0xFF202235)
private val Violet = Color(0xFFB56CFF)
private val Pink = Color(0xFFFF4FA3)
private val Palette = listOf(Color.White, Color(0xFFFFD166), Color(0xFFFF4F87), Color(0xFF8B75FF), Color(0xFF51D6FF), Color(0xFF5DE0A5), Color(0xFF11131F))

private data class TypefaceChoice(val name: String, val family: FontFamily, val asset: String? = null)
private val typefaces = listOf(
    TypefaceChoice("Alexandria", FontFamily(Font(R.font.alexandria)), "fonts/alexandria.ttf"),
    TypefaceChoice("Beiruti", FontFamily(Font(R.font.beiruti)), "fonts/beiruti.ttf"),
    TypefaceChoice("Kufam", FontFamily(Font(R.font.kufam)), "fonts/kufam.ttf"),
    TypefaceChoice("Sans", FontFamily.SansSerif), TypefaceChoice("Serif", FontFamily.Serif),
    TypefaceChoice("Mono", FontFamily.Monospace), TypefaceChoice("Cursive", FontFamily.Cursive)
)

private data class TextLayer(
    val id: Long,
    val text: String,
    val color: Int = android.graphics.Color.WHITE,
    val size: Float = 34f,
    val font: String = "Alexandria",
    val bold: Boolean = false,
    val shadow: Boolean = true,
    val visible: Boolean = true,
    val x: Float = 0f,
    val y: Float = 0f
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.statusBarColor = android.graphics.Color.rgb(9, 10, 18)
        window.navigationBarColor = android.graphics.Color.rgb(9, 10, 18)
        setContent { EditStudio() }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun EditStudio() {
    val context = LocalContext.current
    var imageUri by remember { mutableStateOf<Uri?>(null) }
    var imageBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var videoUri by remember { mutableStateOf<Uri?>(null) }
    var layers by remember { mutableStateOf(listOf(TextLayer(1, "اكتب عنوانك هنا"))) }
    var selectedId by remember { mutableLongStateOf(1L) }
    var nextId by remember { mutableLongStateOf(2L) }
    var activePanel by remember { mutableStateOf("النص") }
    var status by remember { mutableStateOf("ابدأ تصميمًا جديدًا") }
    var showFonts by remember { mutableStateOf(false) }
    val selected = layers.firstOrNull { it.id == selectedId }

    LaunchedEffect(imageUri) {
        val source = imageUri
        imageBitmap = if (source == null) null else withContext(Dispatchers.IO) {
            runCatching { decodeImage(context, source) }.getOrNull()
        }
    }

    val photoPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) { runCatching { context.contentResolver.takePersistableUriPermission(uri, android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION) }; imageUri = uri; videoUri = null; status = "تم فتح الصورة" }
    }
    val videoPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) { runCatching { context.contentResolver.takePersistableUriPermission(uri, android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION) }; videoUri = uri; status = "تم فتح الفيديو للمعاينة" }
    }
    val projectSaver = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/zip")) { uri ->
        if (uri != null) {
            runCatching {
                val target = context.contentResolver.openOutputStream(uri) ?: error("تعذر إنشاء ملف المشروع")
                target.use { stream -> ZipOutputStream(stream).use { zip ->
                    zip.putNextEntry(ZipEntry("project.json")); zip.write(projectJson(layers, selectedId).toByteArray(Charsets.UTF_8)); zip.closeEntry()
                    imageBitmap?.let { bitmap -> ByteArrayOutputStream().use { bytes -> bitmap.compress(Bitmap.CompressFormat.PNG, 100, bytes); zip.putNextEntry(ZipEntry("background.png")); zip.write(bytes.toByteArray()); zip.closeEntry() } }
                } }
            }
                .onSuccess { status = "تم حفظ ملف المشروع" }.onFailure { status = "تعذر حفظ المشروع: ${it.localizedMessage}" }
        }
    }
    val projectOpener = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) runCatching {
            context.contentResolver.takePersistableUriPermission(uri, android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION)
            val source = context.contentResolver.openInputStream(uri) ?: error("ملف المشروع فارغ")
            var json: JSONObject? = null
            var background: Bitmap? = null
            ZipInputStream(source).use { zip ->
                var entry = zip.nextEntry
                while (entry != null) {
                    val bytes = zip.readBytes()
                    if (entry.name == "project.json") json = JSONObject(bytes.toString(Charsets.UTF_8))
                    if (entry.name == "background.png") background = BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
                    zip.closeEntry(); entry = zip.nextEntry
                }
            }
            val manifest = json ?: error("ملف المشروع لا يحتوي على بيانات")
            require(manifest.optString("format") == "edit-project") { "ملف المشروع غير صالح" }
            val restored = manifest.getJSONArray("layers").let { array -> (0 until array.length()).map { i ->
                val item = array.getJSONObject(i)
                TextLayer(item.getLong("id"), item.optString("text"), item.optInt("color", android.graphics.Color.WHITE), item.optDouble("size", 34.0).toFloat(), item.optString("font", "Alexandria"), item.optBoolean("bold"), item.optBoolean("shadow", true), item.optBoolean("visible", true), item.optDouble("x").toFloat(), item.optDouble("y").toFloat())
            } }.ifEmpty { listOf(TextLayer(1, "")) }
            layers = restored; selectedId = manifest.optLong("selectedLayer", restored.first().id); nextId = (restored.maxOfOrNull { it.id } ?: 0L) + 1
            imageUri = null; imageBitmap = background
            videoUri = null; status = "تم فتح المشروع"
        }.onFailure { status = "تعذر فتح المشروع: ${it.localizedMessage ?: "ملف غير صالح"}" }
    }
    fun updateLayer(transform: (TextLayer) -> TextLayer) {
        layers = layers.map { if (it.id == selectedId) transform(it) else it }
    }

    MaterialTheme(colorScheme = darkColorScheme(background = Ink, surface = Panel, primary = Violet, secondary = Pink, onSurface = Color.White)) {
        Scaffold(
            containerColor = Ink,
            topBar = {
                TopAppBar(
                    title = { Column { Text("EDIT", fontWeight = FontWeight.Black, letterSpacing = 3.sp); Text("PHOTO STUDIO  •  مساحة إبداعك", fontSize = 9.sp, color = Violet, letterSpacing = 1.sp) } },
                    actions = {
                        IconButton(onClick = { projectSaver.launch("EDIT_Project.edit") }) { Icon(Icons.Default.Save, "حفظ المشروع", tint = Violet) }
                        IconButton(onClick = { projectOpener.launch(arrayOf("application/zip", "application/octet-stream", "*/*")) }) { Icon(Icons.Default.FolderOpen, "فتح مشروع", tint = Violet) }
                        IconButton(onClick = {
                            val bitmap = imageBitmap
                            if (bitmap == null) status = "افتح صورة قبل التصدير"
                            else status = exportPng(context, bitmap, layers)
                        }) { Icon(Icons.Default.FileDownload, "تصدير PNG", tint = Violet) }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(containerColor = Ink, titleContentColor = Color.White)
                )
            },
            bottomBar = {
                NavigationBar(containerColor = Panel, contentColor = Color.White) {
                    listOf("النص" to Icons.Default.TextFields, "الطبقات" to Icons.Default.Layers, "التأثيرات" to Icons.Default.Add, "الحركة" to Icons.Default.Movie).forEach { (label, icon) ->
                        NavigationBarItem(selected = activePanel == label, onClick = { activePanel = label; if (label == "النص" && selected == null) addLayer(layers, nextId) { newList, id -> layers = newList; selectedId = id; nextId = id + 1 } }, icon = { Icon(icon, label) }, label = { Text(label, fontSize = 10.sp) })
                    }
                }
            }
        ) { insets ->
            Column(Modifier.fillMaxSize().padding(insets).padding(horizontal = 14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(onClick = { photoPicker.launch(arrayOf("image/*")) }, modifier = Modifier.weight(1f), shape = RoundedCornerShape(13.dp)) { Icon(Icons.Default.ImageIcon, null); Spacer(Modifier.width(6.dp)); Text("فتح صورة") }
                    OutlinedButton(onClick = { videoPicker.launch(arrayOf("video/*")) }, modifier = Modifier.weight(1f), shape = RoundedCornerShape(13.dp)) { Icon(Icons.Default.Movie, null); Spacer(Modifier.width(6.dp)); Text("معاينة فيديو") }
                }
                EditorCanvas(imageBitmap, videoUri, layers, selectedId, modifier = Modifier.fillMaxWidth().weight(1f), onSelect = { selectedId = it }, onDrag = { id, dx, dy ->
                    val w = (imageBitmap?.width ?: 420).toFloat().coerceAtLeast(1f)
                    val h = (imageBitmap?.height ?: 420).toFloat().coerceAtLeast(1f)
                    layers = layers.map { if (it.id == id) it.copy(x = (it.x + dx / w).coerceIn(-.45f, .45f), y = (it.y + dy / h).coerceIn(-.45f, .45f)) else it }
                })
                when (activePanel) {
                    "النص" -> TextControls(selected, onChange = ::updateLayer, onFonts = { showFonts = true }, status = status)
                    "الطبقات" -> LayersPanel(layers, selectedId, onSelect = { selectedId = it }, onToggle = { id -> layers = layers.map { if (it.id == id) it.copy(visible = !it.visible) else it } }, onAdd = { addLayer(layers, nextId) { newList, id -> layers = newList; selectedId = id; nextId = id + 1 } }, onDelete = {
                        if (layers.size > 1) { layers = layers.filterNot { it.id == selectedId }; selectedId = layers.last { it.visible || layers.size == 1 }.id }
                    }, onRaise = { id -> layers = raiseLayer(layers, id) })
                    "التأثيرات" -> EffectsPanel(selected, onChange = ::updateLayer)
                    else -> MotionPanel(status)
                }
                Text(status, color = Color.Gray, fontSize = 10.sp, modifier = Modifier.padding(bottom = 4.dp))
            }
        }
    }

    if (showFonts) {
        AlertDialog(onDismissRequest = { showFonts = false }, containerColor = Panel,
            title = { Text("مكتبة الخطوط", color = Color.White) },
            text = { Column(Modifier.heightIn(max = 420.dp).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(7.dp)) {
                typefaces.forEach { font ->
                    Surface(color = if (selected?.font == font.name) Color(0xFF302142) else Panel2, shape = RoundedCornerShape(12.dp), onClick = { updateLayer { it.copy(font = font.name) }; showFonts = false }) {
                        Column(Modifier.fillMaxWidth().padding(12.dp)) { Text(font.name, color = Violet, fontSize = 12.sp); Text("معاينة عربية  Aa  123", color = Color.White, fontFamily = font.family, fontSize = 20.sp) }
                    }
                }
            } }, confirmButton = { TextButton(onClick = { showFonts = false }) { Text("إغلاق") } })
    }
}

@Composable
private fun EditorCanvas(bitmap: Bitmap?, video: Uri?, layers: List<TextLayer>, selectedId: Long, modifier: Modifier = Modifier, onSelect: (Long) -> Unit, onDrag: (Long, Float, Float) -> Unit) {
    BoxWithConstraints(modifier.heightIn(min = 240.dp).clip(RoundedCornerShape(22.dp)).background(Color(0xFF111321)), contentAlignment = Alignment.Center) {
        if (video != null) AndroidView(modifier = Modifier.fillMaxSize(), factory = { ctx -> VideoView(ctx).apply { setVideoURI(video); setOnPreparedListener { it.isLooping = true; start() } } }, update = { view -> if (view.tag != video) { view.tag = video; view.setVideoURI(video); view.setOnPreparedListener { it.isLooping = true; view.start() } } })
        else if (bitmap != null) Image(bitmap.asImageBitmap(), null, Modifier.fillMaxSize(), contentScale = ContentScale.Fit)
        else Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("✦", color = Violet, fontSize = 42.sp); Text("ابدأ تصميمك", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 20.sp); Text("اختر صورة من جهازك لإضافتها", color = Color.LightGray, fontSize = 12.sp)
        }
        layers.filter { it.visible }.forEach { layer ->
            val color = Color(layer.color)
            val typeface = typefaces.firstOrNull { it.name == layer.font }?.family ?: FontFamily.SansSerif
            Text(layer.text.ifBlank { "نص جديد" }, modifier = Modifier.offset { IntOffset((layer.x * maxWidth.toPx()).roundToInt(), (layer.y * maxHeight.toPx()).roundToInt()) }.clip(RoundedCornerShape(6.dp)).background(if (selectedId == layer.id) Color(0x33202035) else Color.Transparent).clickable { onSelect(layer.id) }.padding(5.dp).pointerInput(layer.id, layer.x, layer.y) { detectDragGestures { change, drag -> change.consume(); onSelect(layer.id); onDrag(layer.id, drag.x, drag.y) } },
                color = color, fontSize = layer.size.sp, fontFamily = typeface, fontWeight = if (layer.bold) FontWeight.Bold else FontWeight.Normal, textAlign = TextAlign.Center,
                style = androidx.compose.ui.text.TextStyle(shadow = if (layer.shadow) Shadow(Color.Black.copy(alpha = .85f), androidx.compose.ui.geometry.Offset(2f, 3f), 8f) else null))
        }
        Surface(Modifier.align(Alignment.TopStart).padding(10.dp), color = Color(0xAA111321), shape = RoundedCornerShape(8.dp)) { Text("EDIT CANVAS", Modifier.padding(horizontal = 10.dp, vertical = 6.dp), color = Violet, fontSize = 9.sp, fontWeight = FontWeight.Bold) }
    }
}

@Composable
private fun TextControls(layer: TextLayer?, onChange: ((TextLayer) -> TextLayer) -> Unit, onFonts: () -> Unit, status: String) {
    if (layer == null) { Text("اختر طبقة نص لإعدادها", color = Color.LightGray); return }
    Column(Modifier.fillMaxWidth().heightIn(max = 250.dp).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        OutlinedTextField(value = layer.text, onValueChange = { v -> onChange { it.copy(text = v) } }, modifier = Modifier.fillMaxWidth(), label = { Text("النص") }, minLines = 1, maxLines = 3, shape = RoundedCornerShape(14.dp))
        Row(verticalAlignment = Alignment.CenterVertically) { Text("الحجم", color = Color.LightGray, fontSize = 12.sp); Slider(value = layer.size, onValueChange = { v -> onChange { it.copy(size = v) } }, valueRange = 14f..88f, modifier = Modifier.weight(1f)); Text(layer.size.toInt().toString(), color = Violet) }
        Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(9.dp), verticalAlignment = Alignment.CenterVertically) {
            Palette.forEach { color -> Surface(onClick = { onChange { it.copy(color = color.toArgb()) } }, modifier = Modifier.size(28.dp), shape = CircleShape, color = color, border = BorderStroke(if (layer.color == color.toArgb()) 3.dp else 1.dp, if (layer.color == color.toArgb()) Violet else Color.Gray)) {} }
            FilterChip(selected = layer.bold, onClick = { onChange { it.copy(bold = !it.bold) } }, label = { Text("عريض") })
            FilterChip(selected = layer.shadow, onClick = { onChange { it.copy(shadow = !it.shadow) } }, label = { Text("ظل") })
            OutlinedButton(onClick = onFonts) { Text(layer.font) }
        }
    }
}

@Composable
private fun LayersPanel(layers: List<TextLayer>, selectedId: Long, onSelect: (Long) -> Unit, onToggle: (Long) -> Unit, onAdd: () -> Unit, onDelete: () -> Unit, onRaise: (Long) -> Unit) {
    Column(Modifier.fillMaxWidth().heightIn(max = 230.dp).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) { Button(onClick = onAdd) { Icon(Icons.Default.Add, null); Text("إضافة طبقة") }; OutlinedButton(onClick = onDelete, enabled = layers.size > 1) { Icon(Icons.Default.Delete, null); Text("حذف المحددة") } }
        layers.asReversed().forEach { layer ->
            Surface(color = if (layer.id == selectedId) Color(0xFF302142) else Panel2, shape = RoundedCornerShape(11.dp), onClick = { onSelect(layer.id) }) {
                Row(Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(if (layer.visible) "◉" else "○", color = Violet, modifier = Modifier.clickable { onToggle(layer.id) }); Spacer(Modifier.width(10.dp)); Text(layer.text.ifBlank { "نص فارغ" }.take(22), Modifier.weight(1f), maxLines = 1, color = Color.White); Text("↑", color = Violet, modifier = Modifier.clickable { onRaise(layer.id) }.padding(horizontal = 8.dp))
                }
            }
        }
    }
}

@Composable
private fun EffectsPanel(layer: TextLayer?, onChange: ((TextLayer) -> TextLayer) -> Unit) {
    if (layer == null) return
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text("تأثيرات النص", color = Violet, fontWeight = FontWeight.Bold)
        Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FilterChip(selected = layer.shadow, onClick = { onChange { it.copy(shadow = !it.shadow) } }, label = { Text("ظل ناعم") })
            FilterChip(selected = layer.color == Pink.toArgb(), onClick = { onChange { it.copy(color = Pink.toArgb(), shadow = true) } }, label = { Text("Neon Pink") })
            FilterChip(selected = layer.color == Color(0xFF51D6FF).toArgb(), onClick = { onChange { it.copy(color = Color(0xFF51D6FF).toArgb(), shadow = true) } }, label = { Text("Glow Blue") })
        }
        Text("اسحب النص مباشرة على مساحة العمل لتغيير موضعه.", color = Color.LightGray, fontSize = 11.sp)
    }
}

@Composable
private fun MotionPanel(status: String) { Text("معاينة الفيديو والحركة متاحة عبر زر «معاينة فيديو». تصدير الفيديو وLive Photo الكامل يحتاجان مسار معالجة منفصلًا.", color = Color.LightGray, fontSize = 12.sp) }

private fun addLayer(current: List<TextLayer>, id: Long, done: (List<TextLayer>, Long) -> Unit) { done(current + TextLayer(id, "نص جديد", x = .03f * (current.size % 4), y = .03f * (current.size % 3)), id) }
private fun raiseLayer(current: List<TextLayer>, id: Long): List<TextLayer> {
    val i = current.indexOfFirst { it.id == id }
    if (i < 0 || i == current.lastIndex) return current
    return current.toMutableList().also { val item = it.removeAt(i); it.add(i + 1, item) }
}

private fun projectJson(layers: List<TextLayer>, selected: Long): String = JSONObject().apply {
    put("format", "edit-project"); put("version", 1); put("selectedLayer", selected)
    put("layers", JSONArray().apply { layers.forEach { layer -> put(JSONObject().apply { put("id", layer.id); put("text", layer.text); put("color", layer.color); put("size", layer.size); put("font", layer.font); put("bold", layer.bold); put("shadow", layer.shadow); put("visible", layer.visible); put("x", layer.x); put("y", layer.y) }) } })
}.toString(2)

private fun decodeImage(context: android.content.Context, uri: Uri): Bitmap? {
    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    context.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds) }
    if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null
    val options = BitmapFactory.Options().apply {
        var sample = 1
        while (bounds.outWidth / sample > 4096 || bounds.outHeight / sample > 4096) sample *= 2
        inSampleSize = sample
    }
    return context.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, options) }
}

private fun exportPng(context: android.content.Context, source: Bitmap, layers: List<TextLayer>): String = try {
    val output = source.copy(Bitmap.Config.ARGB_8888, true)
    val canvas = NativeCanvas(output)
    layers.filter { it.visible && it.text.isNotBlank() }.forEach { layer ->
        val scale = output.width / 420f
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = layer.color; textSize = layer.size * scale.coerceAtLeast(1f); textAlign = Paint.Align.CENTER
            typeface = Typeface.create(layer.font.lowercase(Locale.ROOT), if (layer.bold) Typeface.BOLD else Typeface.NORMAL)
            if (layer.font in listOf("Alexandria", "Beiruti", "Kufam")) runCatching { typeface = Typeface.createFromAsset(context.assets, "fonts/${layer.font.lowercase(Locale.ROOT)}.ttf") }
            if (layer.shadow) setShadowLayer(8f * scale.coerceAtLeast(1f), 2f, 3f, android.graphics.Color.BLACK)
        }
        val lines = layer.text.split('\n')
        val lineHeight = paint.textSize * 1.2f
        val centerX = output.width * (.5f + layer.x)
        val centerY = output.height * (.5f + layer.y)
        val metrics = paint.fontMetrics
        val startY = centerY - (lines.size - 1) * lineHeight / 2f - (metrics.ascent + metrics.descent) / 2f
        lines.forEachIndexed { index, line -> canvas.drawText(line, centerX, startY + index * lineHeight, paint) }
    }
    val values = ContentValues().apply { put(MediaStore.Images.Media.DISPLAY_NAME, "EDIT_${SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date())}.png"); put(MediaStore.Images.Media.MIME_TYPE, "image/png"); if (Build.VERSION.SDK_INT >= 29) put(MediaStore.Images.Media.RELATIVE_PATH, "Pictures/EDIT") }
    val target = context.contentResolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values) ?: return "تعذر إنشاء ملف التصدير"
    context.contentResolver.openOutputStream(target)?.use { output.compress(Bitmap.CompressFormat.PNG, 100, it) }
    "تم تصدير التصميم إلى Pictures/EDIT"
} catch (e: Exception) { "فشل التصدير: ${e.localizedMessage ?: "خطأ غير معروف"}" }
