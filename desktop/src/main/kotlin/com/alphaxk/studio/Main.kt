package com.alphaxk.studio

import androidx.compose.foundation.*
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.*
import androidx.compose.ui.window.*
import java.awt.Font
import java.awt.image.BufferedImage
import java.io.File
import java.util.Properties
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream
import javax.imageio.ImageIO
import javax.swing.JFileChooser
import javax.swing.filechooser.FileNameExtensionFilter
import kotlin.math.roundToInt
import org.json.JSONArray
import org.json.JSONObject

private val bg = Color(0xFF090A12)
private val panel = Color(0xFF171827)
private val accent = Color(0xFFB56CFF)
private val colors = listOf(Color.White, Color(0xFFFFD166), Color(0xFFFF4F87), Color(0xFF8B75FF), Color(0xFF51D6FF), Color(0xFF5DE0A5))

private data class Layer(var id: Long, var text: String, var color: Int = 0xFFFFFFFF.toInt(), var size: Float = 56f, var bold: Boolean = true, var visible: Boolean = true, var shadow: Boolean = true, var x: Float = 0f, var y: Float = 0f, var font: String = "Alexandria")
private data class EditProject(val layers: List<Layer>, val image: BufferedImage?, val selectedId: Long)

fun main() = application {
    Window(onCloseRequest = ::exitApplication, title = "EDIT Studio") {
        DesktopEditor()
    }
}

@Composable
private fun DesktopEditor() {
    var image by remember { mutableStateOf<BufferedImage?>(null) }
    var imageFile by remember { mutableStateOf<File?>(null) }
    var layers by remember { mutableStateOf(listOf(Layer(1, "اكتب عنوانك هنا"))) }
    var selected by remember { mutableLongStateOf(1L) }
    var nextId by remember { mutableLongStateOf(2L) }
    var fontMenu by remember { mutableStateOf(false) }
    var notice by remember { mutableStateOf("افتح صورة أو ابدأ بإضافة النصوص") }
    val current = layers.firstOrNull { it.id == selected }

    MaterialTheme(colorScheme = darkColorScheme(background = bg, surface = panel, primary = accent)) {
        Row(Modifier.fillMaxSize().background(bg).padding(18.dp), horizontalArrangement = Arrangement.spacedBy(18.dp)) {
            Column(Modifier.weight(1f).fillMaxHeight(), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) { Text("EDIT", color = Color.White, fontSize = 24.sp, fontWeight = FontWeight.Black, letterSpacing = 4.sp); Text("PHOTO STUDIO  •  WINDOWS", color = accent, fontSize = 10.sp, letterSpacing = 2.sp) }
                    OutlinedButton(onClick = {
                        val picker = JFileChooser().apply { dialogTitle = "اختر صورة"; fileFilter = FileNameExtensionFilter("Images", "png", "jpg", "jpeg", "webp", "bmp") }
                        if (picker.showOpenDialog(null) == JFileChooser.APPROVE_OPTION) runCatching { imageFile = picker.selectedFile; image = ImageIO.read(picker.selectedFile); notice = "تم فتح ${picker.selectedFile.name}" }.onFailure { notice = "تعذرت قراءة الصورة" }
                    }) { Text("فتح صورة") }
                    Spacer(Modifier.width(8.dp))
                    Button(onClick = { val bitmap = image; if (bitmap == null) notice = "افتح صورة قبل التصدير" else exportImage(bitmap, layers).also { notice = if (it) "تم تصدير PNG" else "فشل تصدير الصورة" } }) { Text("تصدير PNG") }
                    Spacer(Modifier.width(8.dp))
                    OutlinedButton(onClick = { saveProject(layers, selected, image).also { notice = if (it) "تم حفظ المشروع" else "فشل حفظ المشروع" } }) { Text("حفظ المشروع") }
                    Spacer(Modifier.width(8.dp))
                    OutlinedButton(onClick = {
                        val chooser = JFileChooser().apply { dialogTitle = "فتح مشروع EDIT"; fileFilter = FileNameExtensionFilter("EDIT project", "edit") }
                        if (chooser.showOpenDialog(null) == JFileChooser.APPROVE_OPTION) runCatching {
                            val restored = loadProject(chooser.selectedFile)
                            layers = restored.layers
                            selected = restored.selectedId
                            nextId = (layers.maxOfOrNull { it.id } ?: 0L) + 1
                            imageFile = null
                            image = restored.image
                            notice = "تم فتح المشروع"
                        }.onFailure { notice = "تعذر فتح المشروع: ${it.localizedMessage}" }
                    }) { Text("فتح مشروع") }
                }
                Box(Modifier.weight(1f).fillMaxWidth().background(Color(0xFF111321), RoundedCornerShape(20.dp)).padding(20.dp), contentAlignment = Alignment.Center) {
                    val bitmap = image
                    if (bitmap == null) Text("افتح صورة للبدء", color = Color.LightGray, fontSize = 19.sp)
                    else Image(bitmap.toComposeImageBitmap(), null, Modifier.fillMaxSize(), contentScale = ContentScale.Fit)
                    BoxWithConstraints(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        layers.filter { it.visible }.forEach { layer ->
                            key(layer.id) {
                                Text(layer.text.ifBlank { "نص جديد" }, color = Color(layer.color), fontSize = (layer.size * (maxWidth.value / (bitmap?.width?.coerceAtLeast(1) ?: 1000))).coerceIn(16f, 96f).sp, fontWeight = if (layer.bold) FontWeight.Bold else FontWeight.Normal,
                                    style = androidx.compose.ui.text.TextStyle(shadow = if (layer.shadow) androidx.compose.ui.graphics.Shadow(Color.Black.copy(alpha = .85f), androidx.compose.ui.geometry.Offset(2f, 3f), 8f) else null),
                                    modifier = Modifier.offset { IntOffset((layer.x * maxWidth.roundToPx()).roundToInt(), (layer.y * maxHeight.roundToPx()).roundToInt()) }.background(if (layer.id == selected) Color(0x33202035) else Color.Transparent, RoundedCornerShape(5.dp)).clickable { selected = layer.id }.pointerInput(layer.id) { detectDragGestures { change, drag -> change.consume(); selected = layer.id; layers = layers.map { if (it.id == layer.id) it.copy(x = (it.x + drag.x / size.width).coerceIn(-.45f, .45f), y = (it.y + drag.y / size.height).coerceIn(-.45f, .45f)) else it } } }.padding(6.dp))
                            }
                        }
                    }
                }
                Text(notice, color = Color.Gray, fontSize = 11.sp)
            }
            Column(Modifier.width(320.dp).fillMaxHeight().background(panel, RoundedCornerShape(18.dp)).padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) { Text("الطبقات", color = Color.White, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f)); Button(onClick = { val id = nextId++; layers = layers + Layer(id, "نص جديد"); selected = id }) { Text("+ نص") } }
                Column(Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    layers.asReversed().forEach { layer ->
                        Row(Modifier.fillMaxWidth().background(if (layer.id == selected) Color(0xFF302142) else Color(0xFF202235), RoundedCornerShape(9.dp)).clickable { selected = layer.id }.padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
                            Text(if (layer.visible) "◉" else "○", color = accent, modifier = Modifier.clickable { layers = layers.map { if (it.id == layer.id) it.copy(visible = !it.visible) else it } }); Spacer(Modifier.width(9.dp)); Text(layer.text.ifBlank { "نص فارغ" }.take(24), color = Color.White, maxLines = 1)
                        }
                    }
                }
                if (current != null) {
                    Text("خصائص النص", color = accent, fontWeight = FontWeight.Bold)
                    BasicTextField(value = current.text, onValueChange = { value -> layers = layers.map { if (it.id == selected) it.copy(text = value) else it } }, modifier = Modifier.fillMaxWidth().background(Color(0xFF202235), RoundedCornerShape(8.dp)).padding(12.dp), textStyle = androidx.compose.ui.text.TextStyle(color = Color.White, fontSize = 14.sp), decorationBox = { inner -> if (current.text.isEmpty()) Text("اكتب النص هنا", color = Color.Gray); inner() })
                    Row(verticalAlignment = Alignment.CenterVertically) { Text("الحجم", color = Color.LightGray); Slider(value = current.size, onValueChange = { v -> layers = layers.map { if (it.id == selected) it.copy(size = v) else it } }, valueRange = 20f..110f) }
                    Row(horizontalArrangement = Arrangement.spacedBy(7.dp)) { colors.forEach { c -> Box(Modifier.size(25.dp).background(c, RoundedCornerShape(50)).clickable { layers = layers.map { if (it.id == selected) it.copy(color = c.toArgb()) else it } }) } }
                    Box {
                        OutlinedButton(onClick = { fontMenu = true }) { Text(current.font) }
                        DropdownMenu(expanded = fontMenu, onDismissRequest = { fontMenu = false }) {
                            listOf("Alexandria", "Beiruti", "Kufam", "Sans").forEach { name -> DropdownMenuItem(text = { Text(name) }, onClick = { layers = layers.map { if (it.id == selected) it.copy(font = name) else it }; fontMenu = false }) }
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) { FilterChip(current.bold, { layers = layers.map { if (it.id == selected) it.copy(bold = !it.bold) else it } }, label = { Text("عريض") }); FilterChip(current.shadow, { layers = layers.map { if (it.id == selected) it.copy(shadow = !it.shadow) else it } }, label = { Text("ظل") }) }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(onClick = { layers = layers.map { if (it.id == selected) it.copy(x = (it.x - .03f).coerceAtLeast(-.45f)) else it } }) { Text("←") }
                        OutlinedButton(onClick = { layers = layers.map { if (it.id == selected) it.copy(x = (it.x + .03f).coerceAtMost(.45f)) else it } }) { Text("→") }
                        OutlinedButton(onClick = { layers = layers.map { if (it.id == selected) it.copy(y = (it.y - .03f).coerceAtLeast(-.45f)) else it } }) { Text("↑") }
                        OutlinedButton(onClick = { layers = layers.map { if (it.id == selected) it.copy(y = (it.y + .03f).coerceAtMost(.45f)) else it } }) { Text("↓") }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                        OutlinedButton(onClick = { if (layers.size > 1) { layers = layers.filterNot { it.id == selected }; selected = layers.last().id } }, enabled = layers.size > 1) { Text("حذف") }
                        OutlinedButton(onClick = { val id = nextId++; val copy = current.copy(id = id); layers = layers + copy; selected = id }) { Text("نسخ") }
                    }
                }
            }
        }
    }
}

private fun BufferedImage.toComposeImageBitmap(): ImageBitmap = org.jetbrains.skia.Image.makeFromEncoded(bytes()).asImageBitmap()
private fun BufferedImage.bytes(): ByteArray = java.io.ByteArrayOutputStream().use { ImageIO.write(this, "png", it); it.toByteArray() }

private fun exportImage(source: BufferedImage, layers: List<Layer>): Boolean = runCatching {
    val result = BufferedImage(source.width, source.height, BufferedImage.TYPE_INT_ARGB)
    val g = result.createGraphics()
    g.drawImage(source, 0, 0, null)
    layers.filter { it.visible && it.text.isNotBlank() }.forEach { layer ->
        val font = studioFont(layer.font, layer.bold, layer.size * (source.width / 1000f).coerceAtLeast(.7f))
        g.font = font
        val metrics = g.fontMetrics
        val lines = layer.text.split('\n')
        val centerX = source.width * (.5f + layer.x)
        val centerY = source.height * (.5f + layer.y)
        val top = centerY - (lines.size - 1) * metrics.height / 2f - (metrics.ascent + metrics.descent) / 2f
        lines.forEachIndexed { i, line ->
            val x = centerX - metrics.stringWidth(line) / 2f
            val y = top + i * metrics.height
            if (layer.shadow) { g.color = java.awt.Color(0, 0, 0, 190); g.drawString(line, x + 3, y + 3) }
            g.color = java.awt.Color(layer.color, true); g.drawString(line, x, y)
        }
    }
    g.dispose()
    val chooser = JFileChooser().apply { dialogTitle = "تصدير صورة"; selectedFile = File("EDIT_Design.png") }
    chooser.showSaveDialog(null) == JFileChooser.APPROVE_OPTION && ImageIO.write(result, "png", ensureExtension(chooser.selectedFile, "png"))
}.getOrDefault(false)

private fun saveProject(layers: List<Layer>, selected: Long, image: BufferedImage?): Boolean = runCatching {
    val chooser = JFileChooser().apply { dialogTitle = "حفظ مشروع EDIT"; selectedFile = File("EDIT_Project.edit") }
    if (chooser.showSaveDialog(null) != JFileChooser.APPROVE_OPTION) return false
    val manifest = JSONObject().put("format", "edit-project").put("version", 1).put("selectedLayer", selected).put("layers", JSONArray().apply {
        layers.forEach { l -> put(JSONObject().put("id", l.id).put("text", l.text).put("color", l.color).put("size", l.size).put("font", l.font).put("bold", l.bold).put("visible", l.visible).put("shadow", l.shadow).put("x", l.x).put("y", l.y)) }
    })
    ZipOutputStream(ensureExtension(chooser.selectedFile, "edit").outputStream()).use { zip ->
        zip.putNextEntry(ZipEntry("project.json")); zip.write(manifest.toString(2).toByteArray(Charsets.UTF_8)); zip.closeEntry()
        if (image != null) { zip.putNextEntry(ZipEntry("background.png")); ImageIO.write(image, "png", zip); zip.closeEntry() }
    }
    true
}.getOrDefault(false)

private fun loadProject(file: File): EditProject {
    var manifest: JSONObject? = null
    var background: BufferedImage? = null
    ZipInputStream(file.inputStream()).use { zip ->
        var entry = zip.nextEntry
        while (entry != null) {
            val bytes = zip.readBytes()
            if (entry.name == "project.json") manifest = JSONObject(bytes.toString(Charsets.UTF_8))
            if (entry.name == "background.png") background = ImageIO.read(bytes.inputStream())
            zip.closeEntry(); entry = zip.nextEntry
        }
    }
    val root = manifest ?: error("ملف المشروع لا يحتوي على بيانات")
    require(root.optString("format") == "edit-project") { "ملف مشروع EDIT غير معروف" }
    val array = root.optJSONArray("layers") ?: JSONArray()
    val restored = (0 until array.length()).map { i ->
        val l = array.getJSONObject(i)
        Layer(l.getLong("id"), l.optString("text"), l.optInt("color", -1), l.optDouble("size", 56.0).toFloat(), l.optBoolean("bold"), l.optBoolean("visible", true), l.optBoolean("shadow", true), l.optDouble("x").toFloat(), l.optDouble("y").toFloat(), l.optString("font", "Alexandria"))
    }.ifEmpty { listOf(Layer(1, "")) }
    return EditProject(restored, background, root.optLong("selectedLayer", restored.first().id))
}

private fun ensureExtension(file: File, ext: String): File = if (file.extension.equals(ext, true)) file else File(file.parentFile, "${file.nameWithoutExtension}.$ext")

private fun studioFont(name: String, bold: Boolean, size: Float): Font {
    val base = runCatching {
        val stream = Thread.currentThread().contextClassLoader.getResourceAsStream("fonts/${name}.ttf") ?: error("font missing")
        stream.use { Font.createFont(Font.TRUETYPE_FONT, it) }
    }.getOrElse { Font(Font.SANS_SERIF, Font.PLAIN, 12) }
    return base.deriveFont(if (bold) Font.BOLD else Font.PLAIN, size.coerceAtLeast(8f))
}
