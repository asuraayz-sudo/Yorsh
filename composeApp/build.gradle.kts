import org.jetbrains.compose.desktop.application.dsl.TargetFormat
import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
    kotlin("multiplatform")
    id("com.android.application")
    id("org.jetbrains.compose")
    id("org.jetbrains.kotlin.plugin.compose")
    kotlin("plugin.serialization")
}

val yorshVersionName = "0.0.1"
val yorshVersionCode = 1

kotlin {
    jvmToolchain(17)

    androidTarget {
        compilerOptions {
            jvmTarget.set(JvmTarget.JVM_17)
        }
    }

    jvm("desktop") {
        compilerOptions {
            jvmTarget.set(JvmTarget.JVM_17)
        }
    }

    sourceSets {
        val commonMain by getting {
            dependencies {
                implementation(compose.runtime)
                implementation(compose.foundation)
                implementation(compose.ui)
                implementation(compose.components.resources)
                implementation("org.jetbrains.kotlinx:kotlinx-coroutines-core:1.9.0")
                implementation("org.jetbrains.kotlinx:kotlinx-serialization-json:1.7.3")
            }
        }

        val jvmMain by creating {
            dependsOn(commonMain)
            dependencies {
                implementation(compose.runtime)
                implementation(compose.foundation)
                implementation(compose.material3)
                implementation(compose.materialIconsExtended)
                implementation(compose.ui)
                implementation(compose.components.resources)
                implementation("org.jetbrains.kotlinx:kotlinx-coroutines-core:1.9.0")
                implementation("org.jetbrains.kotlinx:kotlinx-serialization-json:1.7.3")
                implementation("io.ktor:ktor-server-core:3.0.3")
                implementation("io.ktor:ktor-server-cio:3.0.3")
                implementation("io.ktor:ktor-client-core:3.0.3")
                implementation("io.ktor:ktor-client-cio:3.0.3")
                implementation("net.jthink:jaudiotagger:3.0.1")
                implementation("dev.chrisbanes.haze:haze:1.5.4")
            }
        }

        val androidMain by getting {
            dependsOn(jvmMain)
            dependencies {
                implementation("androidx.activity:activity-compose:1.9.3")
                implementation("androidx.core:core-ktx:1.15.0")
                implementation("androidx.exifinterface:exifinterface:1.3.7")
                implementation("androidx.media3:media3-exoplayer:1.5.1")
                implementation("androidx.media3:media3-common:1.5.1")
                implementation("androidx.credentials:credentials:1.3.0")
                implementation("androidx.credentials:credentials-play-services-auth:1.3.0")
                implementation("com.google.android.libraries.identity.googleid:googleid:1.1.1")
                implementation("org.jetbrains.kotlinx:kotlinx-coroutines-android:1.9.0")
            }
        }

        val desktopMain by getting {
            dependsOn(jvmMain)
            dependencies {
                implementation(compose.desktop.currentOs)
                implementation("org.jetbrains.kotlinx:kotlinx-coroutines-swing:1.9.0")
                implementation("com.googlecode.soundlibs:mp3spi:1.9.5.4")
            }
        }
    }
}

android {
    namespace = "app.yorsh"
    compileSdk = 35

    defaultConfig {
        applicationId = "app.yorsh"
        minSdk = 26
        targetSdk = 34
        versionCode = yorshVersionCode
        versionName = yorshVersionName
    }

    val ksFile = rootProject.file("keystore/yorsh.p12")
    val ksPassword = System.getenv("KEYSTORE_PASSWORD") ?: "yorsh2026"
    signingConfigs {
        if (ksFile.exists()) {
            create("yorsh") {
                storeFile = ksFile
                storeType = "PKCS12"
                storePassword = ksPassword
                keyAlias = "yorsh"
                keyPassword = ksPassword
            }
        }
    }

    buildTypes {
        getByName("debug") {
            if (ksFile.exists()) signingConfig = signingConfigs.getByName("yorsh")
        }
        getByName("release") {
            isMinifyEnabled = false
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
            signingConfig = if (ksFile.exists()) signingConfigs.getByName("yorsh") else signingConfigs.getByName("debug")
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    buildFeatures {
        buildConfig = true
    }

    packaging {
        resources.excludes += "/META-INF/{AL2.0,LGPL2.1}"
        resources.excludes += "META-INF/versions/9/OSGI-INF/MANIFEST.MF"
        resources.excludes += "META-INF/DEPENDENCIES"
    }

    sourceSets["main"].manifest.srcFile("src/androidMain/AndroidManifest.xml")
    sourceSets["main"].res.srcDirs("src/androidMain/res")
}

compose.resources {
    publicResClass = true
    packageOfResClass = "app.yorsh.resources"
}

compose.desktop {
    application {
        mainClass = "app.yorsh.MainKt"

        nativeDistributions {
            targetFormats(TargetFormat.Msi)
            packageName = "Yorsh"
            packageVersion = yorshVersionName
            description = "Yorsh — uploader de musicas local e player"
            vendor = "Yorsh"
            copyright = "Yorsh"

            windows {
                menuGroup = "Yorsh"
                dirChooser = true
                shortcut = true
                upgradeUuid = "6f1c4f8e-2b7a-4c2f-9f2e-0d7b8a1c5e31"
            }
        }
    }
}
