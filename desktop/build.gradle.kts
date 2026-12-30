import org.jetbrains.compose.desktop.application.dsl.TargetFormat
import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
    alias(libs.plugins.kotlin.jvm)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.kotlin.serialization)
    alias(desktopLibs.plugins.compose.multiplatform)
}

val desktopAppName = providers.gradleProperty("opentone.desktop.name").get()
val desktopVersion = providers.gradleProperty("opentone.desktop.version").get()
val desktopGeneration = providers.gradleProperty("opentone.desktop.generation").get().toInt()
val desktopShortVersion = providers.gradleProperty("opentone.desktop.shortVersion").get()
val desktopChannel = providers.gradleProperty("opentone.desktop.channel").get()

group = "com.aerouslabs.opentone.desktop"
version = desktopVersion

java {
    sourceCompatibility = JavaVersion.VERSION_17
    targetCompatibility = JavaVersion.VERSION_17
}

kotlin {
    compilerOptions { jvmTarget.set(JvmTarget.JVM_17) }
}

val generateDesktopBuildInfo by tasks.registering {
    val outDir = layout.buildDirectory.dir("generated/desktop/kotlin")
    inputs.property("appName", desktopAppName)
    inputs.property("version", desktopVersion)
    inputs.property("generation", desktopGeneration)
    inputs.property("shortVersion", desktopShortVersion)
    inputs.property("channel", desktopChannel)
    outputs.dir(outDir)
    doLast {
        val pkgDir = outDir.get().asFile.resolve("com/aerouslabs/opentone/desktop")
        pkgDir.mkdirs()
        pkgDir.resolve("DesktopBuildInfo.kt").writeText(
            """
            package com.aerouslabs.opentone.desktop

            /** Single source of truth generated from desktop/gradle.properties. */
            object DesktopBuildInfo {
                const val APP_NAME: String = "$desktopAppName"
                const val VERSION_NAME: String = "$desktopVersion"
                const val GENERATION: Int = $desktopGeneration
                const val SHORT_VERSION: String = "$desktopShortVersion"
                const val CHANNEL: String = "$desktopChannel"
                const val MAINTAINER: String = "Maintained & made by Aerous Labs"
                const val DEVELOPER: String = "Developed by Ahnaf Islam Rafi"
            }
            """.trimIndent() + "\n"
        )
    }
}

sourceSets.main {
    kotlin.srcDir(generateDesktopBuildInfo.map { it.outputs.files.singleFile })
}

dependencies {
    implementation(project(":core:model"))
    implementation(project(":core:lyrics"))
    implementation(project(":shared"))
    implementation(project(":ytmusic"))
    implementation(project(":sources:youtube"))

    implementation(compose.desktop.currentOs)
    implementation(compose.material3)
    implementation(compose.materialIconsExtended)
    implementation(compose.animation)

    implementation(libs.kotlinx.coroutines.core)
    implementation(libs.kotlinx.serialization.json)
    implementation(desktopLibs.kotlinx.coroutines.swing)
    implementation(libs.okhttp)
    implementation(desktopLibs.jna)
    implementation(desktopLibs.coil.compose)
    implementation(desktopLibs.coil.network.okhttp)

    testImplementation(libs.junit)
    testImplementation(libs.kotlin.test)
    testImplementation(libs.kotlinx.coroutines.test)
}

compose.desktop {
    application {
        mainClass = "com.aerouslabs.opentone.desktop.MainKt"

        nativeDistributions {
            targetFormats(TargetFormat.Msi, TargetFormat.Exe, TargetFormat.Deb)
            packageName = "OpenTone Desktop"
            packageVersion = desktopVersion
            description = "OpenTone Desktop — An Open Audio Experience by Aerous Labs"
            vendor = "Aerous Labs"
            licenseFile.set(file("../LICENSE"))
            windows {
                iconFile.set(project.file("src/main/resources/app-icon.ico"))
                menuGroup = "OpenTone"
                shortcut = true
                perUserInstall = true
                upgradeUuid = "9a4c6e20-6f7a-4b11-9e1e-8d0a1f021001"
            }
            linux {
                iconFile.set(project.file("src/main/resources/app-icon.png"))
                packageName = "opentone-desktop"
                menuGroup = "AudioVideo"
            }
        }
    }
}
