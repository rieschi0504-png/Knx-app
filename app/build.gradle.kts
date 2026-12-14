plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.android)
    alias(libs.plugins.kotlin.compose)
}

android {
    namespace = "de.sraufzug.knx"
    compileSdk = 35

    defaultConfig {
        applicationId = "de.sraufzug.knx"
        minSdk = 26
        targetSdk = 35
        // Jeder GitHub-Build bekommt eine höhere Versionsnummer, damit Updates sauber drüber installieren
        versionCode = (System.getenv("GITHUB_RUN_NUMBER") ?: "1").toInt()
        versionName = "1.0.${System.getenv("GITHUB_RUN_NUMBER") ?: "0"}"
    }

    signingConfigs {
        // Fester Schlüssel, damit Updates ohne Deinstallation funktionieren (nur für private Nutzung)
        create("app") {
            storeFile = file("signing/knx-app.jks")
            storePassword = "knxzuhause"
            keyAlias = "knx"
            keyPassword = "knxzuhause"
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = false
            signingConfig = signingConfigs.getByName("app")
        }
        debug {
            signingConfig = signingConfigs.getByName("app")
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
    }
}

dependencies {
    implementation(platform(libs.compose.bom))
    implementation(libs.compose.ui)
    implementation(libs.compose.material3)
    implementation(libs.compose.icons.extended)
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.kotlinx.coroutines.android)
    implementation(libs.androidx.glance.appwidget)
    implementation(libs.androidx.datastore.preferences.core)

    testImplementation(libs.junit)
}
