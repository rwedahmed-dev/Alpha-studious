package com.alphaxk.editdesktop

import androidx.compose.foundation.*
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.graphics.Color as UiColor
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.toComposeImageBitmap
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.*
import androidx.compose.ui.window.Window
import androidx.compose.ui.window.application
import androidx.compose.ui.window.rememberWindowState
import com.google.gson.GsonBuilder
import com.google.gson.JsonParser
import java.awt.*
import java.awt.image.BufferedImage
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.nio.charset.StandardCharsets
import javax.swing.SwingUtilities
import javax.imageio.ImageIO
import javax.swing.JFileChooser
import javax.swing.filechooser.FileNameExtensionFilter
import kotlin.math.max

private val bg = UiColor(0xFF090A12)
private val panel = UiColor(0xFF171827)
private val purple = UiColor(0xFFB56CFF)
private val pink = UiColor(0xFFFF4FA3)

private data class TextLayer(
    val id: Long,
    var name: String,
    var text: String,
    var x: Float = .5f,
    var y: Float = .5f,
    var size: Float = 72f,
    var font: String = "Arial",
    var color: String = "#FFFFFF",
    var effect: String = "None",
    var visible: Boolean = true
)
private data class EditProject(val version: Int = 1, val imagePath: String, val layers: List<TextLayer>, val brightness: Float = 1f)

private fun chooseFile(vararg extensions: String): File? {
    val chooser = JFileChooser()
    chooser.fileFilter = FileNameExtensionFilter(extensions.joinToString(", ").uppercase(), *extensions)
    return if (chooser.showOpenDialog(null) == JFileChooser.APPROVE_OPTION) chooser.selectedFile else null
}
private fun colorOf(hex: String): Color = runCatching { Color.decode(hex) }.getOrDefault(Color.WHITE)
private fun render(source: BufferedImage, layers: List<TextLayer>, brightness: Float): BufferedImage {
    val out = BufferedImage(source.width, source.height, BufferedImage.TYPE_INT_ARGB)
    val g = out.createGraphics()
    g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON)
    g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON)
    val b = brightness.coerceIn(.2f, 2f)
    val pixels = source.getRGB(0, 0, source.width, source.height, null, 0, source.width)
    for (i in pixels.indices) {
        val c = Color(pixels[i], true)
        pixels[i] = Color((c.red*b).toInt().coerceIn(0,255), (c.green*b).toInt().coerceIn(0,255), (c.blue*b).toInt().coerceIn(0,255), c.alpha).rgb
    }
    out.setRGB(0, 0, source.width, source.height, pixels, 0, source.width)
    layers.filter { it.visible && it.text.isNotBlank() }.forEach { layer ->
        val font = Font(layer.font, Font.PLAIN, max(1, (layer.size * source.width / 1200f).toInt()))
        g.font = font
        val fm = g.fontMetrics
        val lines = layer.text.split("\n")
        val lineH = fm.height * 1.15f
        val x = (layer.x * source.width).toInt()
        val y = (layer.y * source.height).toInt()
        val startY = y - ((lines.size - 1) * lineH / 2f).toInt()
        val fg = colorOf(layer.color)
        lines.forEachIndexed { index, line ->
            val yy = startY + (index * lineH).toInt()
            val xx = x - fm.stringWidth(line) / 2
            when (layer.effect) {
                "Glow" -> { g.color = Color(fg.red, fg.green, fg.blue, 110); g.font = font.deriveFont(font.size2D * 1.12f); repeat(3) { g.drawString(line, xx, yy) }; g.font = font }
                "Neon" -> { g.color = Color(fg.red, fg.green, fg.blue, 120); g.stroke = BasicStroke(7f); g.drawString(line, xx, yy); g.color = Color.WHITE }
                "3D" -> { g.color = Color(35, 15, 70); g.drawString(line, xx+5, yy+5) }
                "Shadow" -> { g.color = Color(0,0,0,180); g.drawString(line, xx+4, yy+5) }
                "Outline" -> { g.color = Color.BLACK; g.drawString(line, xx-2, yy); g.drawString(line, xx+2, yy); g.drawString(line, xx, yy-2); g.drawString(line, xx, yy+2) }
            }
            g.color = fg
            g.drawString(line, xx, yy)
        }
    }
    g.dispose()
    return out
}
private fun installFont(file: File): String? = runCatching {
    val font = Font.createFont(Font.TRUETYPE_FONT, file)
    GraphicsEnvironment.getLocalGraphicsEnvironment().registerFont(font)
    font.family
}.getOrNull()

private fun loadBundledFonts() {
    listOf("alexandria.ttf", "beiruti.ttf", "kufam.ttf").forEach { file ->
        runCatching {
            val stream = object {}.javaClass.getResourceAsStream("/fonts/$file") ?: return@runCatching
            stream.use { GraphicsEnvironment.getLocalGraphicsEnvironment().registerFont(Font.createFont(Font.TRUETYPE_FONT, it)) }
        }
    }
}

fun main() {
    loadBundledFonts()
    application {
    Window(onCloseRequest = ::exitApplication, title = "EDIT Studio", state = rememberWindowState(width = 1440.dp, height = 900.dp)) {
        MaterialTheme(colorScheme = darkColorScheme(background = bg, surface = panel, primary = purple)) {
            Studio()
        }
    }
    }
}

@Composable
private fun Studio() {
    var imageFile by remember { mutableStateOf<File?>(null) }
    var source by remember { mutableStateOf<BufferedImage?>(null) }
    val layers = remember { mutableStateListOf<TextLayer>() }
    var selected by remember { mutableStateOf<Long?>(null) }
    var brightness by remember { mutableFloatStateOf(1f) }
    var status by remember { mutableStateOf("جاهز — افتح صورة للبدء") }
    var previewTick by remember { mutableIntStateOf(0) }
    val active = layers.firstOrNull { it.id == selected }

    fun refresh() { previewTick++ }
    fun openImage() {
        val f = chooseFile("png", "jpg", "jpeg", "bmp")
        if (f != null) runCatching { ImageIO.read(f) }.onSuccess {
            imageFile = f; source = it; layers.clear(); selected = null; brightness = 1f
            status = "Opened: ${f.name}"; refresh()
        }.onFailure { status = "Could not open image: ${it.message}" }
    }
    fun export() {
        val s = source ?: run { status = "Import an image first"; return }
        val f = JFileChooser().apply { selectedFile = File("EDIT-Export.png"); fileFilter = FileNameExtensionFilter("PNG image", "png") }
        if (f.showSaveDialog(null) == JFileChooser.APPROVE_OPTION) runCatching {
            val target = if (f.selectedFile.extension.equals("png", true)) f.selectedFile else File(f.selectedFile.parentFile, f.selectedFile.name + ".png")
            ImageIO.write(render(s, layers.toList(), brightness), "png", target)
            status = "Exported: ${target.absolutePath}"
        }.onFailure { status = "Export failed: ${it.message}" }
    }
    fun saveProject() {
        val img = imageFile ?: run { status = "Import an image before saving a project"; return }
        val f = JFileChooser().apply { selectedFile = File("My-EDIT-Project.editproject") }
        if (f.showSaveDialog(null) == JFileChooser.APPROVE_OPTION) runCatching {
            val data = EditProject(imagePath = img.absolutePath, layers = layers.toList(), brightness = brightness)
            f.selectedFile.writeText(GsonBuilder().setPrettyPrinting().create().toJson(data))
            status = "Project saved"
        }.onFailure { status = "Project save failed: ${it.message}" }
    }
    fun openProject() {
        val f = chooseFile("editproject", "json") ?: return
        runCatching {
            val p = GsonBuilder().create().fromJson(f.readText(), EditProject::class.java)
            val img = File(p.imagePath)
            require(img.exists()) { "Original photo is missing: ${img.path}" }
            source = ImageIO.read(img); imageFile = img; layers.clear(); layers.addAll(p.layers ?: emptyList())
            selected = layers.firstOrNull()?.id; brightness = p.brightness
            status = "Project loaded: ${f.name}"; refresh()
        }.onFailure { status = "Could not load project: ${it.message}" }
    }

    Row(Modifier.fillMaxSize().background(bg)) {
        Column(Modifier.width(250.dp).fillMaxHeight().background(panel).padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text("EDIT", fontSize = 30.sp, fontWeight = FontWeight.Black, letterSpacing = 5.sp)
            Text("استوديو الصور والخطوط", color = purple, fontSize = 10.sp)
            Divider(color = UiColor(0xFF34364B))
            SideAction("＋  فتح صورة", ::openImage)
            SideAction("▧  فتح مشروع", ::openProject)
            SideAction("＋  إضافة طبقة نص") {
                val id = System.nanoTime()
                layers.add(TextLayer(id, "Text ${layers.size+1}", "Your design starts here"))
                selected = id; refresh()
            }
            Spacer(Modifier.weight(1f))
            SideAction("حفظ المشروع", ::saveProject)
            Button(onClick = ::export, modifier = Modifier.fillMaxWidth().height(48.dp), colors = ButtonDefaults.buttonColors(containerColor = purple), shape = RoundedCornerShape(12.dp)) { Text("تصدير PNG", color = UiColor.Black, fontWeight = FontWeight.Bold) }
            Text("محرر EDIT المستقل", color = UiColor.Gray, fontSize = 10.sp)
        }

        Column(Modifier.weight(1f).fillMaxHeight().padding(22.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Column { Text("مساحة العمل", fontSize = 24.sp, fontWeight = FontWeight.Bold); Text(imageFile?.name ?: "لم يتم اختيار صورة", color = UiColor.LightGray, fontSize = 12.sp) }
                Text("نسخة الكمبيوتر", color = pink, fontSize = 11.sp, fontWeight = FontWeight.Bold)
            }
            Box(Modifier.weight(1f).fillMaxWidth().background(UiColor(0xFF10111B), RoundedCornerShape(18.dp)).padding(16.dp)
                .pointerInput(active?.id, source) {
                    detectDragGestures { change, drag ->
                        change.consume()
                        active?.let {
                            it.x = (it.x + drag.x / size.width.coerceAtLeast(1)).coerceIn(0f, 1f)
                            it.y = (it.y + drag.y / size.height.coerceAtLeast(1)).coerceIn(0f, 1f)
                            refresh()
                        }
                    }
                }, contentAlignment = Alignment.Center) {
                val img = source
                if (img == null) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text("✦", color = purple, fontSize = 56.sp)
                        Text("ابدأ تصميمك الإبداعي", color = UiColor.White, fontSize = 20.sp, fontWeight = FontWeight.SemiBold)
                        Text("افتح صورة وأضف طبقات النص واختر الخط والتأثير ثم صدّر التصميم", color = UiColor.LightGray, fontSize = 13.sp)
                    }
                } else {
                    key(previewTick, img) {
                        val rendered = remember(img, previewTick) { render(img, layers.toList(), brightness) }
                        Image(rendered.toComposeImageBitmap(), null, Modifier.fillMaxSize(), contentScale = androidx.compose.ui.layout.ContentScale.Fit)
                    }
                }
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("السطوع", color = UiColor.LightGray, fontSize = 12.sp)
                Slider(value = brightness, onValueChange = { brightness = it; refresh() }, valueRange = .5f..1.5f, modifier = Modifier.width(240.dp))
                Text("${(brightness*100).toInt()}%", color = purple, fontSize = 12.sp)
                Spacer(Modifier.weight(1f))
                Text(status, color = UiColor.Gray, fontSize = 11.sp)
            }
        }

        Column(Modifier.width(330.dp).fillMaxHeight().background(panel).padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text("الطبقات", fontSize = 21.sp, fontWeight = FontWeight.Bold)
            Text("اسحب النص داخل الصورة لتحريكه", color = UiColor.Gray, fontSize = 11.sp)
            LazyColumn(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                itemsIndexed(layers) { _, layer ->
                    Surface(color = if (selected == layer.id) UiColor(0xFF342345) else UiColor(0xFF222437), shape = RoundedCornerShape(10.dp), onClick = { selected = layer.id }) {
                        Row(Modifier.fillMaxWidth().padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
                            Checkbox(layer.visible, { layer.visible = it; refresh() })
                            Column(Modifier.weight(1f)) { Text(layer.name, fontSize = 12.sp); Text(layer.text.take(24), color = UiColor.LightGray, fontSize = 10.sp) }
                            TextButton(onClick = {
                                val i = layers.indexOfFirst { it.id == layer.id }
                                if (i > 0) { val item = layers.removeAt(i); layers.add(i - 1, item); refresh() }
                            }) { Text("↑", color = purple) }
                            TextButton(onClick = {
                                val i = layers.indexOfFirst { it.id == layer.id }
                                if (i in 0 until layers.lastIndex) { val item = layers.removeAt(i); layers.add(i + 1, item); refresh() }
                            }) { Text("↓", color = purple) }
                            TextButton(onClick = {
                                val i = layers.indexOfFirst { it.id == layer.id }
                                val copy = layer.copy(id = System.nanoTime(), name = "${layer.name} copy")
                                layers.add((i + 1).coerceAtLeast(0), copy); selected = copy.id; refresh()
                            }) { Text("⧉", color = purple) }
                            TextButton(onClick = { layers.remove(layer); if (selected == layer.id) selected = null; refresh() }) { Text("×", color = pink) }
                        }
                    }
                }
            }
            Divider(color = UiColor(0xFF34364B))
            if (active == null) Text("اختر طبقة نص للتحكم بها", color = UiColor.Gray, fontSize = 12.sp)
            else {
                Text("خصائص الطبقة", color = purple, fontWeight = FontWeight.Bold)
                OutlinedTextField(active.name, { active.name = it; refresh() }, label = { Text("اسم الطبقة") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(active.text, { active.text = it; refresh() }, label = { Text("النص") }, modifier = Modifier.fillMaxWidth(), minLines = 2)
                Text("اختيار الخط الجاهز", color = UiColor.LightGray, fontSize = 11.sp)
                var fontMenu by remember { mutableStateOf(false) }
                Box {
                    OutlinedButton(onClick = { fontMenu = true }) { Text(active.font) }
                    DropdownMenu(fontMenu, { fontMenu = false }) {
                        listOf("Alexandria", "Beiruti", "Kufam", "Arial", "Serif", "SansSerif", "Dialog", "Monospaced").forEach { name ->
                            DropdownMenuItem(text = { Text(name) }, onClick = { active.font = name; fontMenu = false; refresh() })
                        }
                    }
                }
                Text("حجم النص: ${active.size.toInt()} px", color = UiColor.LightGray, fontSize = 11.sp)
                Slider(active.size, { active.size = it; refresh() }, valueRange = 18f..180f)
                OutlinedTextField(active.color, { active.color = it; refresh() }, label = { Text("اللون HEX") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Text("الموضع الأفقي", color = UiColor.LightGray, fontSize = 11.sp)
                Slider(active.x, { active.x = it; refresh() }, valueRange = 0f..1f)
                Text("الموضع الرأسي", color = UiColor.LightGray, fontSize = 11.sp)
                Slider(active.y, { active.y = it; refresh() }, valueRange = 0f..1f)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    OutlinedButton(onClick = { active.x = .5f; active.y = .5f; refresh() }) { Text("توسيط") }
                    OutlinedButton(onClick = { active.visible = !active.visible; refresh() }) { Text(if (active.visible) "إخفاء" else "إظهار") }
                    OutlinedButton(onClick = {
                        val target = if (active.text.any { it.code in 0x0600..0x06FF }) "en" else "ar"
                        status = "جارٍ ترجمة النص..."
                        Thread {
                            val result = translateText(active.text, target)
                            SwingUtilities.invokeLater {
                                if (result != null) { active.text = result; refresh(); status = "تمت الترجمة تلقائياً" }
                                else status = "تعذرت الترجمة — تحقق من اتصال الإنترنت"
                            }
                        }.start()
                    }) { Text("ترجمة تلقائية") }
                }
                Text("تأثير النص", color = UiColor.LightGray, fontSize = 11.sp)
                var effectMenu by remember { mutableStateOf(false) }
                Box {
                    OutlinedButton(onClick = { effectMenu = true }) { Text(active.effect) }
                    DropdownMenu(effectMenu, { effectMenu = false }) {
                        listOf("None", "Glow", "Neon", "3D", "Shadow", "Outline").forEach { e ->
                            DropdownMenuItem(text = { Text(e) }, onClick = { active.effect = e; effectMenu = false; refresh() })
                        }
                    }
                }
            }
        }
    }
}


private fun translateText(value: String, target: String): String? = runCatching {
    val query = URLEncoder.encode(value, StandardCharsets.UTF_8.name())
    val url = URL("https://translate.googleapis.com/translate_a/single?client=gtx&sl=auto&tl=" + target + "&dt=t&q=" + query)
    val connection = url.openConnection() as HttpURLConnection
    connection.connectTimeout = 8000
    connection.readTimeout = 12000
    connection.setRequestProperty("User-Agent", "EDIT-Studio/1.0")
    try {
        val body = connection.inputStream.bufferedReader().use { it.readText() }
        val segments = JsonParser.parseString(body).asJsonArray.get(0).asJsonArray
        segments.joinToString("") { segment ->
            val parts = segment.asJsonArray
            if (parts.size() > 0 && !parts.get(0).isJsonNull) parts.get(0).asString else ""
        }.takeIf { it.isNotBlank() }
    } finally { connection.disconnect() }
}.getOrNull()

@Composable
private fun SideAction(label: String, action: () -> Unit) {
    OutlinedButton(onClick = action, modifier = Modifier.fillMaxWidth().height(44.dp), shape = RoundedCornerShape(11.dp)) {
        Text(label, fontSize = 12.sp, color = UiColor.White)
    }
}
