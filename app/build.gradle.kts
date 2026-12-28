import org.jetbrains.kotlin.gradle.dsl.JvmTarget
import org.jetbrains.kotlin.gradle.tasks.KotlinCompile
import java.util.Properties

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.ksp)
    alias(libs.plugins.hilt)
}

// Release signing: the key and its passwords live outside git, in keystore.properties (ignored) or in
// OPENTONE_KEYSTORE_* environment variables. Without either, the release APK is built unsigned.
val signing = Properties().apply {
    rootProject.file("keystore.properties").takeIf { it.isFile }?.inputStream()?.use { load(it) }
}
fun secret(key: String, env: String): String? = signing.getProperty(key) ?: System.getenv(env)
val releaseStore = secret("storeFile", "OPENTONE_KEYSTORE_FILE")

// A release build installed beside the phone's own: -Popentone.applicationIdSuffix=.rc. Testing one
// then needs no uninstall, which would wipe the listener's data.
val sideBySide = providers.gradleProperty("opentone.applicationIdSuffix").orNull

android {
    namespace = "com.aerouslabs.opentone"
    compileSdk = 37
    defaultConfig {
        applicationId = "com.aerouslabs.opentone"
        minSdk = 29
        targetSdk = 36
        // major * 1,000,000 + minor * 1,000 + patch, bumped +1 on every update.
        versionCode = 5_001_013
        versionName = "7.1.1"
        buildConfigField("String", "RELEASE_CHANNEL", "\"Stable\"")
        buildConfigField("String", "RELEASE_DATE", "\"December 28, 2026\"")
        buildConfigField("String", "META_APP_ID", "\"1497217462591046\"")
        // The TV's receiver: OpenTone's own (site/cast/, once registered with Google Cast and its id
        // given here as -Popentone.castReceiverId=XXXXXXXX or in gradle.properties), or Google's standard
        // one, which plays the music on its own plain screen. docs/cast.md says how.
        resValue("string", "opentone_cast_receiver", providers.gradleProperty("opentone.castReceiverId").orNull ?: "CC1AD845")
    }
    signingConfigs {
        getByName("debug") {
            enableV1Signing = true
            enableV2Signing = true
            enableV3Signing = true
        }
        if (releaseStore != null) {
            create("release") {
                storeFile = file(releaseStore)
                storePassword = secret("storePassword", "OPENTONE_KEYSTORE_PASSWORD")
                keyAlias = secret("keyAlias", "OPENTONE_KEY_ALIAS")
                keyPassword = secret("keyPassword", "OPENTONE_KEY_PASSWORD")
                enableV1Signing = true
                enableV2Signing = true
                enableV3Signing = true
            }
        }
    }
    buildTypes {
        debug {
            // Same package id (com.aerouslabs.opentone) and same release signing key when configured,
            // so debug and release can install over each other without losing listener data.
            signingConfig = signingConfigs.findByName("release") ?: signingConfigs.getByName("debug")
            // Not debuggable by default, as in PODIUM: ART compiles it, so shaders and scrolling run
            // as they will for listeners. For a debugger: -Popentone.debuggable=true
            isDebuggable = providers.gradleProperty("opentone.debuggable").orNull == "true"
        }
        release {
            // Not shrunk: what's released is the same code that's tested on the phone every day, and
            // nothing can go missing that only reflection asks for. The libraries' baseline profiles
            // are still installed (profileinstaller), so the first run is already compiled.
            sideBySide?.let { applicationIdSuffix = it }
            isMinifyEnabled = false
            isShrinkResources = false
            signingConfig = signingConfigs.findByName("release")
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    buildFeatures {
        compose = true
        resValues = true
        buildConfig = true
    }
    packaging {
        jniLibs {
            // ONNX Runtime (Automix's beat and voice models) is 35 MB for each x86 type, which only
            // emulators and a few Chromebooks are: there, Automix measures without its models (its
            // own beat and voice estimates), and every phone keeps the models.
            excludes += setOf(
                "lib/x86/libonnxruntime.so",
                "lib/x86/libonnxruntime4j_jni.so",
                "lib/x86_64/libonnxruntime.so",
                "lib/x86_64/libonnxruntime4j_jni.so",
            )
        }
    }
}

tasks.withType<KotlinCompile>().configureEach {
    compilerOptions { jvmTarget.set(JvmTarget.JVM_17) }
}

dependencies {
    implementation(project(":shared"))
    implementation(project(":core:designsystem"))
    implementation(project(":core:data"))
    implementation(project(":core:lyrics"))
    implementation(project(":core:transfer"))
    implementation(project(":player"))
    implementation(project(":sources:youtube"))
    implementation(project(":sources:local"))
    implementation(project(":sources:addon"))
    implementation(project(":sources:apple"))
    implementation(project(":sources:canvas"))

    implementation(platform(libs.compose.bom))
    implementation(libs.compose.ui)
    implementation(libs.compose.foundation)
    implementation(libs.compose.animation)
    implementation(libs.compose.material3)
    implementation(libs.compose.material.icons)
    implementation(libs.androidx.navigation.compose)
    implementation(libs.androidx.palette)
    implementation(libs.zxing.core)
    implementation(libs.hilt.android)
    implementation(libs.androidx.hilt.navigation.compose)
    ksp(libs.hilt.compiler)
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.androidx.core.ktx)
    implementation(libs.coil.compose)
    // The welcome's water: a short looping clip played muted into a TextureView.
    implementation(libs.media3.exoplayer)
    // An artist's short film: HLS, video only, kept in a cache of its own.
    implementation(libs.media3.exoplayer.hls)
    implementation(libs.media3.datasource)
    implementation(libs.media3.database)
    implementation(libs.coil.network.okhttp)
    implementation(libs.okhttp)
    implementation(libs.kotlinx.coroutines.android)
    // The releases GitHub lists, for OpenTone's own updates.
    implementation(libs.kotlinx.serialization.json)
    implementation(libs.androidx.profileinstaller)

    // Verse's line model and the offline albums (./gradlew :app:testDebugUnitTest).
    testImplementation(libs.junit)
    testImplementation(libs.kotlin.test)
    testImplementation(libs.kotlinx.coroutines.test)
    testImplementation(libs.turbine)
}

abstract class VerifyOpenToneVersionTask : org.gradle.api.DefaultTask() {
    @get:org.gradle.api.tasks.InputFile
    abstract val manifestFile: org.gradle.api.file.RegularFileProperty

    @get:org.gradle.api.tasks.Input
    abstract val expectedApplicationId: org.gradle.api.provider.Property<String>

    @get:org.gradle.api.tasks.Input
    abstract val expectedVersionCode: org.gradle.api.provider.Property<Int>

    @get:org.gradle.api.tasks.Input
    abstract val expectedVersionName: org.gradle.api.provider.Property<String>

    @get:org.gradle.api.tasks.Input
    abstract val expectedReleaseChannel: org.gradle.api.provider.Property<String>

    @org.gradle.api.tasks.TaskAction
    fun verify() {
        val manifest = manifestFile.get().asFile
        check(manifest.exists()) { "Merged manifest missing at ${manifest.absolutePath}." }
        val text = manifest.readText()
        val expectedPkg = "package=\"${expectedApplicationId.get()}\""
        val expectedCode = "android:versionCode=\"${expectedVersionCode.get()}\""
        val verName = expectedVersionName.get()
        val expectedName = "android:versionName=\"$verName\""
        val channel = expectedReleaseChannel.get()
        val semverPattern = Regex("""^\d+\.\d+(?:\.\d+)?(?:[-+].+)?$""")
        check(semverPattern.matches(verName)) { "versionName must match major.minor or major.minor.patch, got '$verName'" }
        val generation = verName.substringBefore('.').takeWhile { it.isDigit() }
        check(generation.isNotEmpty()) { "Unable to derive numeric major generation from versionName='$verName'" }
        check(channel == "Stable") { "Release channel must be Stable, got '$channel'" }
        val expectedBasePkg = expectedApplicationId.get()
        check("package=\"$expectedBasePkg\"" in text && expectedCode in text && expectedName in text) {
            "Version/package mismatch in ${manifest.name}: expected $expectedPkg $expectedCode $expectedName"
        }
        logger.lifecycle("Verified $expectedPkg $expectedCode $expectedName generation=$generation channel=$channel")
    }
}

tasks.register<VerifyOpenToneVersionTask>("verifyOpenToneVersion") {
    group = "verification"
    description = "Verifies Gradle defaultConfig and merged debug manifest share bumped versionCode, valid 7.0+ semver, derived major generation, and Stable channel."
    dependsOn("processDebugManifestForPackage")
    manifestFile.set(layout.buildDirectory.file("intermediates/packaged_manifests/debug/processDebugManifestForPackage/AndroidManifest.xml"))
    expectedApplicationId.set(android.defaultConfig.applicationId)
    expectedVersionCode.set(android.defaultConfig.versionCode)
    expectedVersionName.set(android.defaultConfig.versionName)
    expectedReleaseChannel.set("Stable")
}
