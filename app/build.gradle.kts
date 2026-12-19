plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
}

val vName = (project.findProperty("versionName") as String?) ?: "1.2"
val vCode = (project.findProperty("versionCode") as String?)?.toIntOrNull() ?: 3

val rustDir = rootProject.file("rust")
val rustJniDir = layout.buildDirectory.dir("rustJniLibs")

android {
    namespace = "com.udyneos.airftp"
    compileSdk = 35

    defaultConfig {
        applicationId = "com.udyneos.airftp"
        minSdk = 30
        targetSdk = 35
        versionCode = vCode
        versionName = vName
        ndk { abiFilters += listOf("arm64-v8a", "armeabi-v7a") }
    }

    signingConfigs {
        create("release") {
            val path = System.getenv("KEYSTORE_PATH")
            if (path != null && file(path).exists()) {
                storeFile = file(path)
                storePassword = System.getenv("KEYSTORE_PASSWORD")
                keyAlias = System.getenv("KEY_ALIAS")
                keyPassword = System.getenv("KEY_PASSWORD")
            }
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = false

            signingConfig = if (System.getenv("KEYSTORE_PATH") != null)
                signingConfigs.getByName("release") else signingConfigs.getByName("debug")
        }
    }

    sourceSets["main"].jniLibs.srcDir(rustJniDir)

    buildFeatures { aidl = true; buildConfig = true; compose = true }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlinOptions { jvmTarget = "17" }
    lint { checkReleaseBuilds = false; abortOnError = false }
}

// Lapisan native (UI, i18n, QR) ditulis dalam Rust dan dibangun dengan cargo-ndk.
val cargoBuild = tasks.register<Exec>("cargoBuild") {
    group = "build"
    description = "Compile the Rust native library for Android ABIs"
    workingDir = rustDir
    val outDir = rustJniDir.get().asFile
    inputs.files(fileTree(rustDir) {
        include("**/*.rs", "**/Cargo.toml", "Cargo.lock")
        exclude("target/**")
    })
    inputs.property("abiList", "arm64-v8a,armeabi-v7a")
    outputs.dir(outDir)
    doFirst { outDir.deleteRecursively() }
    commandLine(
        listOf(
            "cargo", "ndk",
            "--platform", "30",
            "-t", "arm64-v8a",
            "-t", "armeabi-v7a",
            "-o", outDir.absolutePath,
            "build", "--release", "--locked", "-p", "airftp-native"
        )
    )
}

tasks.named("preBuild") { dependsOn(cargoBuild) }

dependencies {
    implementation("dev.rikka.shizuku:api:13.1.5")
    implementation("dev.rikka.shizuku:provider:13.1.5")

    implementation("com.journeyapps:zxing-android-embedded:4.3.0")

    val composeBom = platform("androidx.compose:compose-bom:2024.10.01")
    implementation(composeBom)
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.ui:ui-tooling-preview")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.activity:activity-compose:1.9.3")
    implementation("androidx.navigation:navigation-compose:2.8.3")
    implementation("androidx.compose.material:material-icons-core")
    debugImplementation("androidx.compose.ui:ui-tooling")
}
