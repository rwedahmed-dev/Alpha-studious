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
