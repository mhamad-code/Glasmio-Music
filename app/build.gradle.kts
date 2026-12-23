plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.plugin.compose")
    id("com.google.devtools.ksp")
}

android {
    namespace = "com.glasmio.music"
    compileSdk { version = release(37) { minorApiLevel = 1 } }

    defaultConfig {
        applicationId = "com.glasmio.music"
        minSdk = 31
        targetSdk = 37
        versionCode = (providers.gradleProperty("glasmioVersionCode").orNull)?.toIntOrNull() ?: 6
        versionName = providers.gradleProperty("glasmioVersionName").orNull ?: "1.1.0"
    }

    buildFeatures {
        compose = true
        buildConfig = true
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_21
        targetCompatibility = JavaVersion.VERSION_21
    }

    signingConfigs {
        create("release") {
            val envStoreFile = System.getenv("GLASMIO_KEYSTORE_FILE")?.takeIf { it.isNotBlank() }
            if (envStoreFile != null) {
                // CI signing: the key is injected from GitHub Secrets at build time only.
                storeFile = file(envStoreFile)
                storePassword = System.getenv("GLASMIO_STORE_PASSWORD")
                keyAlias = System.getenv("GLASMIO_KEY_ALIAS")
                keyPassword = System.getenv("GLASMIO_KEY_PASSWORD")
            } else {
                // Local builds keep using the original project signing key.
                storeFile = File(System.getProperty("user.home"), ".android/debug.keystore")
                storePassword = "android"
                keyAlias = "androiddebugkey"
                keyPassword = "android"
            }
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            signingConfig = signingConfigs.getByName("release")
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
        }
    }

    lint {
        // Lint is run separately; skip the memory-heavy vital lint task in release builds.
        checkReleaseBuilds = false
        abortOnError = false
    }

    packaging {
        resources.excludes += setOf(
            "/META-INF/{AL2.0,LGPL2.1}",
            "/META-INF/DEPENDENCIES",
        )
    }
}

ksp {
    arg("room.schemaLocation", "$projectDir/schemas")
    arg("room.generateKotlin", "true")
}

dependencies {
    val glasmio = "0.1.7"
    implementation("io.github.neoruaa.glasmio:glasmio-scaffold:$glasmio")
    implementation("io.github.neoruaa.glasmio:glasmio-preference:$glasmio")
    implementation("io.github.neoruaa.glasmio:glasmio-icons:$glasmio")

    implementation(platform("androidx.compose:compose-bom:2026.12.00"))
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.foundation:foundation")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.activity:activity-compose:1.13.1")
    implementation("androidx.core:core-ktx:1.20.0")
    implementation("androidx.lifecycle:lifecycle-runtime-compose:2.11.0")
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-android:1.11.0")

    implementation("androidx.media3:media3-exoplayer:1.11.1")
    implementation("androidx.media3:media3-session:1.11.1")
    implementation("androidx.media3:media3-common:1.11.1")

    implementation("androidx.room:room-runtime:2.8.5")
    implementation("androidx.room:room-ktx:2.8.5")
    ksp("androidx.room:room-compiler:2.8.5")

    implementation("androidx.palette:palette-ktx:1.1.0")
    implementation("androidx.datastore:datastore-preferences:1.3.0")
    implementation("androidx.work:work-runtime-ktx:2.10.0")

    testImplementation("junit:junit:4.13.2")
    testImplementation("org.json:json:20240303")
}
