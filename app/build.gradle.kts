import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
}

// La versione arriva dal tag della release (v1.2.3 → -PreleaseVersion=1.2.3).
val releaseVersion = providers.gradleProperty("releaseVersion").getOrElse("0.1.0")
val versionParts = Regex("""(\d+)\.(\d{1,2})\.(\d{1,2})""").matchEntire(releaseVersion)
    ?.destructured?.toList()?.map(String::toInt)
    ?: error("Versione non valida: $releaseVersion (atteso X.Y.Z, con Y e Z fino a 99)")

// Presente solo dove si firma la release. La chiave non sta mai nel repo.
val signingKeystore = providers.environmentVariable("SIGNING_KEYSTORE").orNull

android {
    namespace = "dev.detoxz.app"
    compileSdk = 36
    buildToolsVersion = "36.0.0"

    defaultConfig {
        applicationId = "dev.detoxz.app"
        minSdk = 26
        targetSdk = 36
        versionCode = versionParts[0] * 10_000 + versionParts[1] * 100 + versionParts[2]
        versionName = releaseVersion
    }

    signingConfigs {
        if (signingKeystore != null) {
            create("release") {
                storeFile = file(signingKeystore)
                storePassword = providers.environmentVariable("SIGNING_PASSWORD").get()
                keyAlias = "release"
                keyPassword = storePassword
            }
        }
    }

    buildTypes {
        debug {
            applicationIdSuffix = ".debug"
        }
        release {
            // Senza chiave la release resta non firmata, quindi non installabile.
            signingConfig = signingConfigs.findByName("release")
        }
    }

    // Elenco delle lingue per la scelta "Lingua app" di Android 13 e successivi.
    androidResources {
        generateLocaleConfig = true
    }

    buildFeatures {
        compose = true
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
}

kotlin {
    compilerOptions {
        jvmTarget.set(JvmTarget.JVM_17)
    }
}

dependencies {
    implementation(platform("androidx.compose:compose-bom:2025.09.00"))
    implementation("androidx.compose.material3:material3")
    implementation("androidx.activity:activity-compose:1.11.0")
    testImplementation("junit:junit:4.13.2")
}
