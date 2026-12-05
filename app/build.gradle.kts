import java.net.URL
import java.net.URLConnection

plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
}
android {
    namespace = "com.alphaxk.studio"
    compileSdk = 35
    defaultConfig {
        applicationId = "com.alphaxk.studio"
        minSdk = 24
        targetSdk = 35
        versionCode = 1
        versionName = "0.1.0"
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlinOptions {
        jvmTarget = "17"
    }
    buildFeatures { compose = true }
}
dependencies {
    implementation(platform("androidx.compose:compose-bom:2024.12.01"))
    implementation("androidx.activity:activity-compose:1.10.0")
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.ui:ui-graphics")
    implementation("androidx.compose.ui:ui-tooling-preview")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.compose.material:material-icons-extended")
    implementation("androidx.lifecycle:lifecycle-runtime-ktx:2.8.7")
    implementation("com.google.code.gson:gson:2.11.0")
    debugImplementation("androidx.compose.ui:ui-tooling")
}

// Fetch openly licensed font families and retain their OFL notices in the app assets.
val downloadEditFontAssets by tasks.registering {
    doLast {
        val fontSources = mapOf(
            "alexandria.ttf" to "https://raw.githubusercontent.com/google/fonts/main/ofl/alexandria/Alexandria%5Bwght%5D.ttf",
            "beiruti.ttf" to "https://raw.githubusercontent.com/google/fonts/main/ofl/beiruti/Beiruti%5Bwght%5D.ttf",
            "kufam.ttf" to "https://raw.githubusercontent.com/google/fonts/main/ofl/kufam/Kufam%5Bwght%5D.ttf"
        )
        val licenseSources = mapOf(
            "Alexandria-OFL.txt" to "https://raw.githubusercontent.com/google/fonts/main/ofl/alexandria/OFL.txt",
            "Beiruti-OFL.txt" to "https://raw.githubusercontent.com/google/fonts/main/ofl/beiruti/OFL.txt",
            "Kufam-OFL.txt" to "https://raw.githubusercontent.com/google/fonts/main/ofl/kufam/OFL.txt"
        )
        fun download(url: String, target: File) {
            if (target.exists() && target.length() > 0L) return
            target.parentFile.mkdirs()
            val connection: URLConnection = URL(url).openConnection()
            connection.setConnectTimeout(20_000)
            connection.setReadTimeout(60_000)
            connection.setRequestProperty("User-Agent", "EDIT-Android-Build")
            connection.getInputStream().use { input ->
                target.outputStream().use { output -> input.copyTo(output) }
            }
            check(target.exists() && target.length() > 0L) { "Downloaded file is empty: $target" }
        }
        fontSources.forEach { (name, url) ->
            download(url, file("src/main/res/font/$name"))
            download(url, file("src/main/assets/fonts/$name"))
        }
        licenseSources.forEach { (name, url) ->
            download(url, file("src/main/assets/licenses/$name"))
        }
    }
}
tasks.named("preBuild").configure { dependsOn(downloadEditFontAssets) }
