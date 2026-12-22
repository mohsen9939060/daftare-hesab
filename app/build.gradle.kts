plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.android)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.ksp)
}

// ---- Version: MAJOR.MINOR.PATCH from gradle.properties -> versionCode = M*10000 + m*100 + p
val appVersionName: String = providers.gradleProperty("APP_VERSION_NAME").get()
val versionParts: List<Int> = appVersionName.split(".").map { it.toInt() }
require(versionParts.size == 3) { "APP_VERSION_NAME must look like 1.2.3" }
val appVersionCode: Int = versionParts[0] * 10_000 + versionParts[1] * 100 + versionParts[2]

// ---- License public key (NOT a secret): comes from the CI variable DAFTAR_LICENSE_PUBLIC_KEY, never from a file in the repo.
// Blank = this build cannot check license keys and behaves as the free version.
val licensePublicKey: String = (System.getenv("DAFTAR_LICENSE_PUBLIC_KEY") ?: providers.gradleProperty("DAFTAR_LICENSE_PUBLIC_KEY").orNull ?: "")
    .filter { !it.isWhitespace() }
require(Regex("[A-Za-z0-9+/=]*").matches(licensePublicKey)) { "DAFTAR_LICENSE_PUBLIC_KEY must be the Base64 text printed by dh_license.py" }

// ---- Release signing: only configured when the CI provides the keystore via environment variables.
val keystorePath: String? = System.getenv("DAFTAR_KEYSTORE_PATH")
val hasReleaseKey: Boolean = !keystorePath.isNullOrBlank() && file(keystorePath).exists()

android {
    namespace = "ir.daftarehesab.app"
    compileSdk = 35

    defaultConfig {
        applicationId = "ir.daftarehesab.app"
        minSdk = 26
        targetSdk = 35
        versionCode = appVersionCode
        versionName = appVersionName
        buildConfigField("String", "LICENSE_PUBLIC_KEY", "\"$licensePublicKey\"")
    }

    signingConfigs {
        if (hasReleaseKey) {
            create("release") {
                storeFile = file(keystorePath!!)
                storePassword = System.getenv("DAFTAR_KEYSTORE_PASSWORD")
                keyAlias = System.getenv("DAFTAR_KEY_ALIAS")
                keyPassword = System.getenv("DAFTAR_KEY_PASSWORD")
            }
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
            signingConfig = if (hasReleaseKey) {
                signingConfigs.getByName("release")
            } else {
                // Fallback so the APK is still installable; NOT suitable for publishing updates.
                signingConfigs.getByName("debug")
            }
        }
        debug {
            applicationIdSuffix = ".debug"
            versionNameSuffix = "-debug"
        }
    }

    // One APK per ABI plus a universal APK. This app has no native code (yet), so the
    // universal APK is the one to install; per-ABI files are kept for future native libs.
    splits {
        abi {
            isEnable = true
            reset()
            include("arm64-v8a", "armeabi-v7a", "x86_64")
            isUniversalApk = true
        }
    }

    buildFeatures {
        compose = true
        buildConfig = true
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlinOptions {
        jvmTarget = "17"
    }

    packaging {
        resources {
            excludes += "/META-INF/{AL2.0,LGPL2.1}"
        }
    }
}

dependencies {
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.appcompat)
    implementation(libs.androidx.biometric)
    implementation(libs.androidx.activity.compose)

    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.foundation)
    implementation(libs.androidx.compose.material3)

    implementation(libs.androidx.room.runtime)
    implementation(libs.androidx.room.ktx)
    ksp(libs.androidx.room.compiler)

    implementation(libs.androidx.work.runtime.ktx)

    testImplementation(libs.junit)
}
