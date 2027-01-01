plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
}

val testUpdateVersionCode = (project.findProperty("videograbberTestUpdateVersionCode") as String?)
    ?.trim()
    ?.toIntOrNull()
if (testUpdateVersionCode != null) {
    require(testUpdateVersionCode > 0) {
        "videograbberTestUpdateVersionCode must be positive"
    }
}

android {
    namespace = "com.videograbber.app"
    compileSdk = 35

    defaultConfig {
        applicationId = "com.videograbber.app"
        minSdk = 24
        targetSdk = 35
        versionCode = 13
        versionName = "2.3.1"

        vectorDrawables {
            useSupportLibrary = true
        }
    }

    splits {
        abi {
            isEnable = true
            reset()
            include("arm64-v8a", "armeabi-v7a")
            isUniversalApk = false
        }
    }

    bundle {
        language {
            enableSplit = false
        }
    }

    signingConfigs {
        create("release") {
            val ks = System.getenv("KEYSTORE_FILE")
            if (ks != null) {
                storeFile = file(ks)
                storePassword = System.getenv("KEYSTORE_PASSWORD")
                keyAlias = "videograbber"
                keyPassword = System.getenv("KEYSTORE_PASSWORD")
            }
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = false
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
            signingConfig = signingConfigs.getByName("release")
            buildConfigField("String", "UPDATE_TEST_SOURCE_URL", "\"\"")
        }
        debug {
            isDebuggable = true
            applicationIdSuffix = ".debug"
            val testSourceUrl = (project.findProperty("videograbberUpdateTestSourceUrl") as String?)
                ?.trim()
                .orEmpty()
            require(testSourceUrl.isBlank() || testSourceUrl.startsWith("https://")) {
                "videograbberUpdateTestSourceUrl must be an HTTPS URL"
            }
            buildConfigField(
                "String",
                "UPDATE_TEST_SOURCE_URL",
                buildConfigString(testSourceUrl)
            )
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlinOptions {
        jvmTarget = "17"
    }
    buildFeatures {
        compose = true
        buildConfig = true
    }
    packaging {
        jniLibs {
            // Required for youtubedl-android so bundled Python/FFmpeg executables are extracted to nativeLibraryDir
            useLegacyPackaging = true
        }
        resources {
            excludes += "/META-INF/{AL2.0,LGPL2.1}"
        }
    }
    testOptions {
        unitTests {
            isIncludeAndroidResources = true
        }
    }
}

androidComponents {
    onVariants(selector().withBuildType("debug")) { variant ->
        if (testUpdateVersionCode != null) {
            variant.outputs.forEach { output ->
                output.versionCode.set(testUpdateVersionCode)
            }
        }
    }
}

fun buildConfigString(value: String): String =
    "\"" + value
        .replace("\\", "\\\\")
        .replace("\"", "\\\"") + "\""

dependencies {
    val composeBom = platform("androidx.compose:compose-bom:2024.12.01")
    implementation(composeBom)

    implementation("androidx.core:core-ktx:1.15.0")
    implementation("androidx.lifecycle:lifecycle-runtime-ktx:2.8.7")
    implementation("androidx.lifecycle:lifecycle-viewmodel-compose:2.8.7")
    implementation("androidx.activity:activity-compose:1.9.3")

    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.ui:ui-graphics")
    implementation("androidx.compose.ui:ui-tooling-preview")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.compose.material:material-icons-extended")

    // Background blur for the floating bottom navigation. 1.1.0 is the release
    // built against Kotlin 2.0.21 / Compose 1.7.x; newer Haze requires a
    // newer Kotlin/Compose toolchain.
    implementation("dev.chrisbanes.haze:haze:1.1.0")

    implementation("com.squareup.okhttp3:okhttp:4.12.0")
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-android:1.9.0")

    // Mainstream platform extractor & media muxing engine (yt-dlp + Python + QuickJS + FFmpeg, GPL-3.0)
    // Used strictly for publicly accessible, non-DRM media streams.
    val youtubeDlVersion = "0.18.1"
    implementation("io.github.junkfood02.youtubedl-android:library:$youtubeDlVersion")
    implementation("io.github.junkfood02.youtubedl-android:ffmpeg:$youtubeDlVersion")

    testImplementation("junit:junit:4.13.2")
    testImplementation("androidx.test:core:1.6.1")
    testImplementation("org.robolectric:robolectric:4.14.1")
}
