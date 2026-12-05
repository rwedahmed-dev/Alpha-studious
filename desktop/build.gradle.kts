import java.net.URL

plugins {
    id("org.jetbrains.kotlin.jvm")
    id("org.jetbrains.kotlin.plugin.compose")
    id("org.jetbrains.compose")
    application
}

kotlin { jvmToolchain(17) }

dependencies {
    implementation(compose.desktop.currentOs)
    implementation("org.jetbrains.compose.material3:material3:1.7.3")
    implementation("com.google.code.gson:gson:2.11.0")
}

application { mainClass.set("com.alphaxk.editdesktop.MainKt") }

compose.desktop {
    application {
        mainClass = "com.alphaxk.editdesktop.MainKt"
        nativeDistributions {
            targetFormats(org.jetbrains.compose.desktop.application.dsl.TargetFormat.Msi, org.jetbrains.compose.desktop.application.dsl.TargetFormat.Exe)
            packageName = "EDIT Studio"
            packageVersion = "1.0.0"
            description = "Independent photo and typography editor"
            vendor = "EDIT Studio"
            windows {
                menuGroup = "EDIT Studio"
                shortcut = true
                upgradeUuid = "5c3bb3a8-2c71-4f34-9c19-8d7a45b5e901"
            }
        }
    }
}

val fetchOpenFonts by tasks.registering {
    val fontDir = layout.projectDirectory.dir("src/main/resources/fonts")
    outputs.dir(fontDir)
    doLast {
        val fonts = mapOf(
            "alexandria.ttf" to "https://raw.githubusercontent.com/google/fonts/main/ofl/alexandria/Alexandria%5Bwght%5D.ttf",
            "beiruti.ttf" to "https://raw.githubusercontent.com/google/fonts/main/ofl/beiruti/Beiruti%5Bwght%5D.ttf",
            "kufam.ttf" to "https://raw.githubusercontent.com/google/fonts/main/ofl/kufam/Kufam%5Bwght%5D.ttf"
        )
        val licenses = mapOf(
            "Alexandria-OFL.txt" to "https://raw.githubusercontent.com/google/fonts/main/ofl/alexandria/OFL.txt",
            "Beiruti-OFL.txt" to "https://raw.githubusercontent.com/google/fonts/main/ofl/beiruti/OFL.txt",
            "Kufam-OFL.txt" to "https://raw.githubusercontent.com/google/fonts/main/ofl/kufam/OFL.txt"
        )
        val root = fontDir.asFile
        root.mkdirs()
        (fonts + licenses).forEach { (name, url) ->
            val target = if (name.endsWith(".ttf")) File(root, name) else File(root.parentFile, "licenses/$name")
            if (!target.exists() || target.length() == 0L) {
                target.parentFile.mkdirs()
                URL(url).openStream().use { input -> target.outputStream().use { input.copyTo(it) } }
            }
            check(target.length() > 0L) { "Empty font asset: $name" }
        }
    }
}
tasks.named("processResources").configure { dependsOn(fetchOpenFonts) }
