import java.net.URL

plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
}

val releaseStorePath = System.getenv("MPC_KEYSTORE_PATH")
val releaseStorePassword = System.getenv("MPC_KEYSTORE_PASSWORD")
val releaseKeyAlias = System.getenv("MPC_KEY_ALIAS")
val releaseKeyPassword = System.getenv("MPC_KEY_PASSWORD")
val hasReleaseSigning = !releaseStorePath.isNullOrBlank() &&
    !releaseStorePassword.isNullOrBlank() &&
    !releaseKeyAlias.isNullOrBlank() &&
    !releaseKeyPassword.isNullOrBlank()

android {
    namespace = "pk.maahra.muslimpressclub"
    compileSdk = 35
    defaultConfig {
        applicationId = "pk.maahra.muslimpressclub"
        minSdk = 24
        targetSdk = 35
        versionCode = 3
        versionName = "1.2.0"
    }
    signingConfigs {
        create("release") {
            if (hasReleaseSigning) {
                storeFile = file(releaseStorePath!!)
                storePassword = releaseStorePassword
                keyAlias = releaseKeyAlias
                keyPassword = releaseKeyPassword
            }
        }
    }
    buildTypes {
        getByName("release") {
            isMinifyEnabled = false
            if (hasReleaseSigning) {
                signingConfig = signingConfigs.getByName("release")
            }
        }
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
    implementation("androidx.compose.foundation:foundation")
    implementation("com.journeyapps:zxing-android-embedded:4.3.0")
    debugImplementation("androidx.compose.ui:ui-tooling")
    testImplementation("junit:junit:4.13.2")
}


// Bundle Noto Nastaliq Urdu into the APK at build time so the app works offline.
val nastaliqFont = file("src/main/res/font/noto_nastaliq_urdu.ttf")
tasks.register("downloadNastaliqFont") {
    outputs.file(nastaliqFont)
    doLast {
        if (!nastaliqFont.exists()) {
            nastaliqFont.parentFile.mkdirs()
            val fontUrl = URL("https://raw.githubusercontent.com/google/fonts/main/ofl/notonastaliqurdu/NotoNastaliqUrdu%5Bwght%5D.ttf")
            fontUrl.openStream().use { input -> nastaliqFont.outputStream().use { output -> input.copyTo(output) } }
            check(nastaliqFont.length() > 100_000L) { "Downloaded Urdu font file is incomplete." }
        }
    }
}
tasks.named("preBuild").configure { dependsOn("downloadNastaliqFont") }
