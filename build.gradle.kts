import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
    id("com.android.application") version "8.13.0"
    id("org.jetbrains.kotlin.android") version "2.2.21"
    id("org.jetbrains.kotlin.plugin.compose") version "2.2.21"
}

// Fonts are cut down to the letters the app needs, see tools/assets.py.
val packed = layout.buildDirectory.dir("aset")
val packAssets = tasks.register<Exec>("packAssets") {
    inputs.dir("assets")
    inputs.files("tools/assets.py", "UFL.txt")
    outputs.dir(packed)
    commandLine("python3", "tools/assets.py", packed.get().asFile.path)
}
tasks.named("preBuild") { dependsOn(packAssets) }

android {
    // The version is in AndroidManifest.xml, where tools/check_release.py reads it too.
    namespace = "id.nggr.gratisin"
    compileSdk = 36
    defaultConfig {
        minSdk = 23
        targetSdk = 36
    }
    sourceSets.getByName("main") {
        manifest.srcFile("AndroidManifest.xml")
        java.setSrcDirs(listOf("src"))
        res.setSrcDirs(listOf("res"))
        assets.setSrcDirs(listOf(packed.get().asFile))
    }
    buildTypes.getByName("release") {
        isMinifyEnabled = true
        isShrinkResources = true
        proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"))
    }
    buildFeatures.compose = true
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    androidResources.localeFilters += "en"
    dependenciesInfo.includeInApk = false
    lint.checkReleaseBuilds = false
    packaging.resources.excludes += listOf("META-INF/*.version", "META-INF/**/LICENSE*", "kotlin/**", "DebugProbesKt.bin", "kotlin-tooling-metadata.json")
}
kotlin.compilerOptions.jvmTarget.set(JvmTarget.JVM_17)

// Only Foundation, no Material: the app draws its own controls and the APK stays small.
dependencies {
    implementation(platform("androidx.compose:compose-bom:2025.10.01"))
    implementation("androidx.compose.foundation:foundation")
    implementation("androidx.activity:activity-compose:1.11.0")
}
