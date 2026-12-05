import java.net.URL

plugins {
    id("org.jetbrains.kotlin.jvm")
    id("org.jetbrains.kotlin.plugin.compose")
    id("org.jetbrains.compose")
}

kotlin { jvmToolchain(17) }

dependencies {
    implementation(compose.desktop.currentOs)
    implementation(compose.material3)
    implementation(compose.materialIconsExtended)
    implementation("org.json:json:20240303")
}

val downloadStudioFonts by tasks.registering {
    doLast {
        val fonts = mapOf(
            "Alexandria.ttf" to "https://raw.githubusercontent.com/google/fonts/main/ofl/alexandria/Alexandria%5Bwght%5D.ttf",
            "Beiruti.ttf" to "https://raw.githubusercontent.com/google/fonts/main/ofl/beiruti/Beiruti%5Bwght%5D.ttf",
            "Kufam.ttf" to "https://raw.githubusercontent.com/google/fonts/main/ofl/kufam/Kufam%5Bwght%5D.ttf"
        )
        val licenses = mapOf(
            "Alexandria-OFL.txt" to "https://raw.githubusercontent.com/google/fonts/main/ofl/alexandria/OFL.txt",
            "Beiruti-OFL.txt" to "https://raw.githubusercontent.com/google/fonts/main/ofl/beiruti/OFL.txt",
            "Kufam-OFL.txt" to "https://raw.githubusercontent.com/google/fonts/main/ofl/kufam/OFL.txt"
        )
        (fonts + licenses).forEach { (name, url) ->
            val target = if (name.endsWith(".txt")) file("src/main/resources/licenses/$name") else file("src/main/resources/fonts/$name")
            if (!target.exists()) {
                target.parentFile.mkdirs()
                URL(url).openStream().use { input -> target.outputStream().use(input::copyTo) }
            }
        }
    }
}
tasks.named("processResources").configure { dependsOn(downloadStudioFonts) }

compose.desktop {
    application {
        mainClass = "com.alphaxk.studio.MainKt"
        nativeDistributions {
            targetFormats(org.jetbrains.compose.desktop.application.dsl.TargetFormat.Msi)
            packageName = "EDIT Studio"
            packageVersion = "1.0.0"
            description = "EDIT Studio photo and text editor"
            vendor = "EDIT Studio"
            windows {
                menuGroup = "EDIT Studio"
                upgradeUuid = "86B4DEB2-52F7-43D7-BE4E-3A1AE3C81E9C"
            }
        }
    }
}
